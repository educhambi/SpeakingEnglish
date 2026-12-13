import javax.swing.*;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Listens to the microphone and writes down what the student said.
 * Uses the speech recognition that comes with Windows (System.Speech, offline, no extra libraries).
 * One PowerShell process stays alive in the background; each listen() waits up to ~6 seconds for the student to start.
 *
 * It uses FREE DICTATION (any English word can be recognized) plus a small grammar with the sentence of the current
 * exercise. Before, the grammar held every sentence of the lesson and the recognizer was forced to choose one of them,
 * so it often rejected what you said or matched another sentence. Now it writes what it heard and SpeechMatch decides
 * whether that is close enough to the target.
 */
public final class Recognizer {
    private Recognizer() {}

    public interface Listener {
        /** The microphone is really open now. */
        default void onListening() {}
        /** The recognizer understood something (confidence 0..1). alternates = other possible readings (may be empty). */
        void onResult(String heard, double confidence, List<String> alternates);
        /** Nobody spoke during this listening window. */
        void onSilence();
        /** Speech recognition cannot be used on this computer. */
        void onUnavailable(String why);
    }

    private static final boolean WIN = System.getProperty("os.name").toLowerCase().contains("win");
    private static final String NO_MIC = "The microphone could not be started. Check that it is connected, allowed in "
            + "Windows Settings > Privacy > Microphone, and that the English (US) speech pack is installed.";

    // The script must stay ASCII only (it is saved to a file that PowerShell reads).
    private static final String SCRIPT = """
        $ErrorActionPreference = 'Stop'
        function Out-Line($t) { [Console]::Out.WriteLine($t); [Console]::Out.Flush() }
        $inv = [System.Globalization.CultureInfo]::InvariantCulture
        $phraseGrammar = $null
        $dictOk = $false
        try {
            Add-Type -AssemblyName System.Speech
            $culture = [System.Globalization.CultureInfo]::GetCultureInfo('en-US')
            $rec = New-Object System.Speech.Recognition.SpeechRecognitionEngine($culture)
            $rec.SetInputToDefaultAudioDevice()
            try { $rec.MaxAlternates = 5 } catch {}
            try { $rec.EndSilenceTimeout = [TimeSpan]::FromMilliseconds(700) } catch {}
            try { $rec.EndSilenceTimeoutAmbiguous = [TimeSpan]::FromMilliseconds(1300) } catch {}
            try {
                $rec.LoadGrammar((New-Object System.Speech.Recognition.DictationGrammar))
                $dictOk = $true
            } catch { Out-Line ('LOG|free dictation not available: ' + $_.Exception.Message) }
            Out-Line 'READY'
        } catch {
            Out-Line ('ERROR|' + $_.Exception.Message)
            exit 1
        }
        while ($true) {
            $line = [Console]::In.ReadLine()
            if ($line -eq $null) { break }
            if ($line.StartsWith('GRAMMAR|')) {
                try {
                    if ($phraseGrammar -ne $null) { $rec.UnloadGrammar($phraseGrammar); $phraseGrammar = $null }
                    $choices = New-Object System.Speech.Recognition.Choices
                    $count = 0
                    foreach ($ph in $line.Substring(8).Split(';')) {
                        if ($ph.Trim().Length -gt 0) { $choices.Add($ph.Trim()); $count++ }
                    }
                    if ($count -gt 0) {
                        $gb = New-Object System.Speech.Recognition.GrammarBuilder
                        $gb.Culture = $culture
                        $gb.Append($choices)
                        $phraseGrammar = New-Object System.Speech.Recognition.Grammar($gb)
                        $rec.LoadGrammar($phraseGrammar)
                    }
                } catch {
                    $phraseGrammar = $null
                    Out-Line ('LOG|grammar: ' + $_.Exception.Message)
                }
            }
            elseif ($line.StartsWith('LISTEN|')) {
                $id = $line.Split('|')[1]
                if (($phraseGrammar -eq $null) -and (-not $dictOk)) { Out-Line ('NONE|' + $id); continue }
                try {
                    Out-Line ('LISTENING|' + $id)
                    $r = $rec.Recognize([TimeSpan]::FromSeconds(6))
                    if ($r -eq $null) { Out-Line ('NONE|' + $id) }
                    else {
                        $c = [math]::Round($r.Confidence, 2).ToString($inv)
                        $alts = @()
                        try {
                            foreach ($a in $r.Alternates) {
                                $alts += ($a.Text + '~' + [math]::Round($a.Confidence, 2).ToString($inv))
                            }
                        } catch {}
                        Out-Line ('HEARD|' + $id + '|' + $r.Text + '|' + $c + '|' + ($alts -join '^'))
                    }
                } catch {
                    Out-Line ('ERROR|' + $_.Exception.Message)
                    exit 1
                }
            }
        }
        """;

    private static PsProcess ps;
    private static volatile boolean ready, dead;
    private static volatile String details = "";
    private static String lastVocabulary;          // what the recognizer already has loaded (null = nothing yet)
    private static String wantedVocabulary;        // what it should have (sent again if the recognizer is restarted)
    /** Last technical message from the recognizer (empty if none). Also saved in speech-log.txt (see AppData). */
    public static String details() { return details; }

    private static final long MAX_LOG_BYTES = 200_000;
    private static boolean logChecked;

    private static synchronized void log(String line) {
        try {
            java.nio.file.Path f = AppData.file("speech-log.txt");
            if (!logChecked) {            // keep the log small: a new file when the old one is too big
                logChecked = true;
                if (java.nio.file.Files.exists(f) && java.nio.file.Files.size(f) > MAX_LOG_BYTES)
                    java.nio.file.Files.move(f, AppData.file("speech-log.old.txt"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            java.nio.file.Files.writeString(f, line + System.lineSeparator(), java.nio.charset.StandardCharsets.UTF_8,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (Exception ignored) {}
    }

    private static String unavailableMessage() {
        String d = details;
        if (d.length() > 170) d = d.substring(0, 170) + "...";
        return d.isEmpty() ? NO_MIC : NO_MIC + " (Details: " + d + ")";
    }

    private static final Map<Integer, Listener> waiting = new ConcurrentHashMap<>();
    private static final AtomicInteger ids = new AtomicInteger();

    public static boolean isSupported() { return WIN; }
    public static boolean isReady() { return ready; }

    /** Starts the recognizer in the background (it needs a few seconds the first time). */
    public static void warmUp() { if (WIN) start(); }

    private static synchronized PsProcess start() {
        if (!WIN || dead) return null;
        if (ps != null && ps.alive()) return ps;
        try {
            ready = false;
            lastVocabulary = null;
            ps = PsProcess.start("asr.ps1", SCRIPT, List.of(), Recognizer::onLine);
            if (wantedVocabulary != null && ps.send("GRAMMAR|" + wantedVocabulary)) lastVocabulary = wantedVocabulary;
            return ps;
        } catch (IOException e) {
            dead = true;
            return null;
        }
    }

    private static void onLine(String l) {
        log(l);
        String[] p = l.split("\\|", -1);
        switch (p[0]) {
            case "READY": ready = true; break;
            case "LOG": break;
            case "LISTENING": {
                Listener ls = waiting.get(num(p, 1));
                if (ls != null) SwingUtilities.invokeLater(ls::onListening);
                break;
            }
            case "NONE": {
                Listener ls = waiting.remove(num(p, 1));
                if (ls != null) SwingUtilities.invokeLater(ls::onSilence);
                break;
            }
            case "HEARD": {
                Listener ls = waiting.remove(num(p, 1));
                if (ls == null) break;
                if (p.length < 4 || p[2].trim().isEmpty()) { SwingUtilities.invokeLater(ls::onSilence); break; }
                final String heard = p[2];
                double c = 0;
                try { c = Double.parseDouble(p[3]); } catch (NumberFormatException ignored) {}
                final double conf = c;
                final List<String> alts = new ArrayList<>();
                if (p.length >= 5 && !p[4].isEmpty())
                    for (String a : p[4].split("\\^")) {
                        int t = a.lastIndexOf('~');
                        String txt = (t > 0 ? a.substring(0, t) : a).trim();
                        if (!txt.isEmpty()) alts.add(txt);
                    }
                SwingUtilities.invokeLater(() -> ls.onResult(heard, conf, alts));
                break;
            }
            case "ERROR":
                details = l.length() > 6 ? l.substring(6) : l;
                System.err.println("Speech recognition error: " + l);
                fail();
                break;
            case "EOF":
                fail();
                break;
            default:
                if (!l.isEmpty()) details = l;   // e.g. a PowerShell error text
                break;
        }
    }

    private static int num(String[] p, int i) {
        try { return Integer.parseInt(p[i]); } catch (Exception e) { return -1; }
    }

    private static void fail() {
        dead = true; ready = false;
        for (Integer id : new ArrayList<>(waiting.keySet())) {
            Listener ls = waiting.remove(id);
            if (ls != null) SwingUtilities.invokeLater(() -> ls.onUnavailable(unavailableMessage()));
        }
    }

    /**
     * Tells the recognizer which sentence(s) it should expect now (the accepted answers of the CURRENT exercise).
     * Anything else the student says is still written down by the free dictation. Call it before listen().
     */
    public static void setVocabulary(Collection<String> phrases) {
        if (!WIN) return;
        Set<String> clean = new LinkedHashSet<>();
        for (String ph : phrases) { String n = Content.plain(ph); if (!n.isEmpty()) clean.add(n); }
        String joined = String.join(";", clean);
        synchronized (Recognizer.class) {
            wantedVocabulary = joined;
            PsProcess p = start();
            if (p == null || joined.equals(lastVocabulary)) return;
            if (p.send("GRAMMAR|" + joined)) lastVocabulary = joined;
        }
    }

    /** Listens once (about 6 seconds). The listener is told what happened on the Swing thread. */
    public static void listen(Listener l) {
        if (!WIN) {
            SwingUtilities.invokeLater(() -> l.onUnavailable("Speaking practice needs Windows (speech recognition is not available on this system)."));
            return;
        }
        if (dead && (ps == null || !ps.alive())) { dead = false; details = ""; }   // try again from scratch
        PsProcess p = start();
        if (p == null) { SwingUtilities.invokeLater(() -> l.onUnavailable(unavailableMessage())); return; }
        int id = ids.incrementAndGet();
        waiting.put(id, l);
        if (!p.send("LISTEN|" + id)) fail();
    }

    /** Forget the listening that is in progress: its result will be ignored. */
    public static void cancel() { waiting.clear(); }

    public static void shutdown() {
        PsProcess p = ps;
        if (p != null) p.destroy();
    }
}
