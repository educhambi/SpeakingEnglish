import javax.sound.midi.MidiChannel;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Synthesizer;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.swing.SwingUtilities;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Plays the lines of a song, in this order of preference:
 *  1. the singer's recording (WAV file in the audio folder + the start/end seconds of the line),
 *  2. the melody written in the song file, played with an instrument,
 *  3. the computer voice (reads the line).
 */
public final class SongPlayer {
    private SongPlayer() {}

    private static volatile int gen;       // every stop() invalidates what was playing
    private static Clip clip;
    private static File clipFile;
    private static javax.swing.Timer timer;
    private static String problem = "";

    /** Last problem found with an audio file (empty if none). */
    public static String problem() { return problem; }

    public static synchronized void stop() {
        gen++;
        if (timer != null) { timer.stop(); timer = null; }
        if (clip != null && clip.isRunning()) clip.stop();
        Melody.silence();
    }

    // ---------- one line ----------
    public static synchronized void playLine(Song s, Song.Line l, Runnable done) {
        stop();
        playLineRaw(s, l, gen, done == null ? () -> {} : done);
    }

    private static void playLineRaw(Song s, Song.Line l, int g, Runnable done) {
        File f = s.audioFile();
        if (f != null && l.start >= 0) {
            Clip c = load(f);
            if (c != null) { playSegment(c, l.start, s.endOf(s.lines.indexOf(l)), g, done); return; }
        }
        if (!l.notes.isEmpty() && Melody.play(l.notes, s.tempo, g, done)) return;
        Speaker.speak(l.text, () -> { if (g == gen) done.run(); });
    }

    // ---------- the whole song ----------
    public static void playSong(Song s, IntConsumer onLine, Runnable done) { playRange(s, 0, s.lines.size() - 1, onLine, done); }

    /** Plays lines from..to (a stanza) straight through; onLine gets the index of the line being sung. */
    public static synchronized void playRange(Song s, int from, int to, IntConsumer onLine, Runnable done) {
        stop();
        final int g = gen;
        File f = s.audioFile();
        if (f != null && !s.lines.isEmpty() && s.lines.get(from).start >= 0) {
            Clip c = load(f);
            if (c != null) { playTimed(s, c, g, from, to, onLine, done); return; }
        }
        playSequential(s, from, to, g, onLine, done);
    }

    private static void playSequential(Song s, int i, int to, int g, IntConsumer onLine, Runnable done) {
        if (g != gen) return;
        if (i > to) { done.run(); return; }
        onLine.accept(i);
        playLineRaw(s, s.lines.get(i), g, () -> playSequential(s, i + 1, to, g, onLine, done));
    }

    private static void playTimed(Song s, Clip c, int g, int from, int to, IntConsumer onLine, Runnable done) {
        double start = s.lines.get(from).start;
        double clipLen = c.getMicrosecondLength() / 1e6;
        double e0 = s.endOf(to);
        double end = (e0 > start && e0 <= clipLen) ? e0 : clipLen;
        final double endF = end;
        c.stop();
        c.setMicrosecondPosition((long) (start * 1e6));
        c.start();
        final int[] cur = {-1};
        timer = new javax.swing.Timer(80, e -> {
            javax.swing.Timer me = (javax.swing.Timer) e.getSource();
            if (g != gen) { me.stop(); return; }
            double pos = c.getMicrosecondPosition() / 1e6;
            int idx = from;
            for (int i = from; i <= to; i++) if (s.lines.get(i).start >= 0 && pos >= s.lines.get(i).start - 0.05) idx = i;
            if (idx != cur[0]) { cur[0] = idx; onLine.accept(idx); }
            if (pos >= endF || !c.isRunning()) { me.stop(); c.stop(); done.run(); }
        });
        timer.start();
    }

    // ---------- helpers for the SYNC tool ----------
    /** Plays a recording from a second until the user stops it. */
    public static synchronized boolean playFrom(File f, double start) {
        stop();
        Clip c = load(f);
        if (c == null) return false;
        c.stop();
        c.setMicrosecondPosition((long) (start * 1e6));
        c.start();
        return true;
    }
    /** Seconds played of the loaded recording (-1 if none). */
    public static synchronized double position() { return clip == null ? -1 : clip.getMicrosecondPosition() / 1e6; }
    public static synchronized boolean isPlaying() { return clip != null && clip.isRunning(); }
    public static synchronized double length() { return clip == null ? 0 : clip.getMicrosecondLength() / 1e6; }
    /** Plays one piece of a recording (to check the SYNC result). */
    public static synchronized void preview(File f, double start, double end) {
        stop();
        Clip c = load(f);
        if (c != null) playSegment(c, start, end, gen, () -> {});
    }
    /** Loads a recording in the background so the first line does not wait. */
    public static void preload(File f) { if (f != null) new Thread(() -> { synchronized (SongPlayer.class) { load(f); } }, "preload").start(); }

    // ---------- audio file ----------
    private static Clip load(File f) {
        if (clip != null && f.equals(clipFile)) return clip;
        try {
            if (clip != null) { clip.close(); clip = null; }
            AudioInputStream in = AudioSystem.getAudioInputStream(f);
            AudioFormat base = in.getFormat();
            if (!(base.getEncoding() == AudioFormat.Encoding.PCM_SIGNED && base.getSampleSizeInBits() == 16)) {
                AudioFormat pcm = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, base.getSampleRate(), 16,
                        base.getChannels(), base.getChannels() * 2, base.getSampleRate(), false);
                in = AudioSystem.getAudioInputStream(pcm, in);
            }
            Clip c = AudioSystem.getClip();
            c.open(in);
            clip = c; clipFile = f; problem = "";
            return c;
        } catch (Exception e) {
            problem = "Could not play " + f.getName() + ". Use a WAV file. (" + e.getMessage() + ")";
            System.err.println(problem);
            clip = null; clipFile = null;
            return null;
        }
    }

    private static void playSegment(Clip c, double start, double end, int g, Runnable done) {
        double clipLen = c.getMicrosecondLength() / 1e6;
        if (end <= start || end > clipLen) end = clipLen;
        c.stop();
        c.setMicrosecondPosition((long) (start * 1e6));
        c.start();
        int ms = (int) Math.max(100, (end - start) * 1000);
        timer = new javax.swing.Timer(ms, e -> {
            if (g != gen) return;
            c.stop();
            done.run();
        });
        timer.setRepeats(false);
        timer.start();
    }

    // ================= melody with the built-in Java synthesizer =================
    static final class Melody {
        private static Synthesizer synth;
        private static MidiChannel ch;
        private static boolean failed;

        private static synchronized boolean ready() {
            if (failed) return false;
            try {
                if (synth == null || !synth.isOpen()) {
                    synth = MidiSystem.getSynthesizer();
                    synth.open();
                    ch = synth.getChannels()[0];
                    ch.programChange(10);          // music box
                    ch.controlChange(7, 120);      // volume
                }
                return ch != null;
            } catch (Exception e) { failed = true; return false; }
        }

        static void silence() { MidiChannel c = ch; if (c != null) try { c.allNotesOff(); } catch (Exception ignored) {} }

        /** "C4:1 D4:2 R:1" -> {midi note or -1 for a rest, beats*1000} */
        static List<int[]> parse(String notes) {
            List<int[]> seq = new ArrayList<>();
            for (String tok : notes.trim().split("\\s+")) {
                if (tok.isEmpty()) continue;
                String[] p = tok.split(":");
                double beats = 1;
                try { if (p.length > 1) beats = Double.parseDouble(p[1]); } catch (NumberFormatException ignored) {}
                String n = p[0].toUpperCase();
                if (n.startsWith("R")) { seq.add(new int[]{-1, (int) (beats * 1000)}); continue; }
                int semi;
                switch (n.charAt(0)) {
                    case 'C': semi = 0; break; case 'D': semi = 2; break; case 'E': semi = 4; break;
                    case 'F': semi = 5; break; case 'G': semi = 7; break; case 'A': semi = 9; break;
                    case 'B': semi = 11; break; default: continue;
                }
                int i = 1;
                if (n.length() > i && n.charAt(i) == '#') { semi++; i++; }
                else if (n.length() > i && n.charAt(i) == 'B') { semi--; i++; }
                int oct = 4;
                try { if (n.length() > i) oct = Integer.parseInt(n.substring(i)); } catch (NumberFormatException ignored) {}
                seq.add(new int[]{12 * (oct + 1) + semi, (int) (beats * 1000)});
            }
            return seq;
        }

        static boolean play(String notes, double bpm, int g, Runnable done) {
            List<int[]> seq = parse(notes);
            if (seq.isEmpty() || !ready()) return false;
            final double perBeat = 60000.0 / (bpm <= 0 ? 100 : bpm);
            Thread t = new Thread(() -> {
                try {
                    for (int[] n : seq) {
                        if (g != gen) return;
                        long ms = (long) (n[1] / 1000.0 * perBeat);
                        if (n[0] >= 0) ch.noteOn(n[0], 90);
                        Thread.sleep((long) (ms * 0.9));
                        if (n[0] >= 0) ch.noteOff(n[0]);
                        Thread.sleep((long) (ms * 0.1));
                    }
                } catch (InterruptedException ignored) {
                    return;
                } finally {
                    silence();
                }
                if (g == gen) SwingUtilities.invokeLater(() -> { if (g == gen) done.run(); });
            }, "melody");
            t.setDaemon(true);
            t.start();
            return true;
        }
    }
}
