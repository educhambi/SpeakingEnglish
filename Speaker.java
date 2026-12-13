import javax.swing.*;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Says an English word out loud.
 *
 * WINDOWS: one PowerShell voice process is started when the app opens and stays alive in the background.
 * Before, a brand new PowerShell was launched on every click (it loaded the speech engine each time and
 * said the word twice), which could take almost a minute. Now the word is spoken right away.
 * MAC: "say".  LINUX: "espeak" (sudo apt install espeak).
 */
public final class Speaker {
    private Speaker() {}

    private static final boolean WIN = System.getProperty("os.name").toLowerCase().contains("win");
    private static final boolean MAC = System.getProperty("os.name").toLowerCase().contains("mac");

    private static final String SCRIPT = """
        $ErrorActionPreference = 'Stop'
        Add-Type -AssemblyName System.Speech
        $s = New-Object System.Speech.Synthesis.SpeechSynthesizer
        try {
            $s.SelectVoiceByHints([System.Speech.Synthesis.VoiceGender]::NotSet, [System.Speech.Synthesis.VoiceAge]::NotSet, 0, [System.Globalization.CultureInfo]::GetCultureInfo('en-US'))
        } catch {}
        $s.Rate = -2
        $s.SetOutputToDefaultAudioDevice()
        [Console]::Out.WriteLine('READY'); [Console]::Out.Flush()
        while ($true) {
            $line = [Console]::In.ReadLine()
            if ($line -eq $null) { break }
            $p = $line.Split('|')
            if ($p[0] -eq 'SPEAK') {
                try { $s.Speak($p[2]) } catch {}
                [Console]::Out.WriteLine('DONE|' + $p[1]); [Console]::Out.Flush()
            }
        }
        """;

    private static PsProcess ps;
    private static boolean failed;
    private static final Map<Integer, Runnable> pending = new ConcurrentHashMap<>();
    private static final Map<Integer, javax.swing.Timer> timeouts = new ConcurrentHashMap<>();
    private static final AtomicInteger ids = new AtomicInteger();
    private static Process current; // Mac / Linux

    /** Starts the voice in the background so the first click is already fast. Call it when the app opens. */
    public static void warmUp() { if (WIN) ensureStarted(); }

    private static synchronized PsProcess ensureStarted() {
        if (!WIN || failed) return null;
        if (ps != null && ps.alive()) return ps;
        try {
            ps = PsProcess.start("tts.ps1", SCRIPT, List.of(), Speaker::onLine);
            return ps;
        } catch (IOException e) {
            failed = true;
            return null;
        }
    }

    private static void onLine(String l) {
        if (l.startsWith("DONE|")) {
            try { finish(Integer.parseInt(l.substring(5))); } catch (NumberFormatException ignored) {}
        } else if (l.equals("EOF")) {      // the voice process ended: nobody should wait for it
            failed = true;
            for (Integer id : new ArrayList<>(pending.keySet())) finish(id);
        }
    }

    private static void finish(int id) {
        javax.swing.Timer t = timeouts.remove(id);
        if (t != null) t.stop();
        Runnable r = pending.remove(id);
        if (r != null) SwingUtilities.invokeLater(r);
    }

    /** Says the word. onDone (may be null) runs on the Swing thread when the word has finished (or if there is no voice). */
    public static void speak(String text, Runnable onDone) {
        final String clean = text.replaceAll("[^A-Za-z0-9 ',.?!-]", " ").replaceAll("\\s+", " ").trim();
        final Runnable done = onDone == null ? () -> {} : onDone;
        if (clean.isEmpty()) { SwingUtilities.invokeLater(done); return; }

        if (WIN) {
            PsProcess p = ensureStarted();
            if (p == null) { SwingUtilities.invokeLater(done); return; }
            int id = ids.incrementAndGet();
            pending.put(id, done);
            // safety net: if the voice never answers, do not leave the screen waiting forever
            javax.swing.Timer t = new javax.swing.Timer(60000, e -> finish(id));
            t.setRepeats(false); t.start();
            timeouts.put(id, t);
            if (!p.send("SPEAK|" + id + "|" + clean)) finish(id);
            return;
        }

        new Thread(() -> {
            try {
                synchronized (Speaker.class) { if (current != null && current.isAlive()) current.destroy(); }
                ProcessBuilder pb = MAC
                        ? new ProcessBuilder("say", "-v", "Samantha", "-r", "120", clean)
                        : new ProcessBuilder("espeak", "-v", "en-us", "-s", "120", clean);
                pb.redirectErrorStream(true);
                Process p = pb.start();
                synchronized (Speaker.class) { current = p; }
                p.getInputStream().transferTo(java.io.OutputStream.nullOutputStream());
                p.waitFor(20, TimeUnit.SECONDS);
            } catch (Exception ignored) {
                // no voice installed: the word is simply not spoken
            }
            SwingUtilities.invokeLater(done);
        }, "speaker").start();
    }

    public static void shutdown() {
        PsProcess p = ps;
        if (p != null) p.destroy();
    }
}
