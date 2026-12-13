import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/**
 * A song: title, level and its lines grouped in stanzas. Song files (*.txt) are read from the folders
 * song/ and content/songs/ (and the built-in public-domain songs). File format:
 *
 *   title: ...   artist: ...   level: basic|medium|advanced   audio: file.wav (optional)
 *   one lyric line per row; a BLANK line separates stanzas.
 *   Rows can also be  start|end|lyric line|melody  (seconds in the recording) - the SYNC tool writes them.
 */
public final class Song {
    public static final class Line {
        public final String raw, text, notes;   // raw = as written, text = without (backing vocals)
        public final double start, end;         // -1 = not set
        public int stanza;
        Line(String raw, double start, double end, String notes) {
            this.raw = raw; this.text = clean(raw); this.start = start; this.end = end; this.notes = notes;
        }
    }

    /** Stanzas longer than this are split in groups of CHUNK lines (songs written without blank lines). */
    private static final int MAX_STANZA = 8, CHUNK = 4;

    public final String id, title, artist, audio;
    public final int level;
    public final double tempo;
    public final List<Line> lines = new ArrayList<>();
    public Path path;                       // the file it was read from (null = built-in)
    private File audioCache; private boolean audioLooked;

    private Song(String id, String title, String artist, int level, String audio, double tempo) {
        this.id = id; this.title = title; this.artist = artist; this.level = level; this.audio = audio; this.tempo = tempo;
    }

    public boolean playable() { return !lines.isEmpty(); }
    public boolean hasMelody() { for (Line l : lines) if (!l.notes.isEmpty()) return true; return false; }
    /** Every line knows where it starts in the recording. */
    public boolean timed() { for (Line l : lines) if (l.start < 0) return false; return !lines.isEmpty(); }

    /** End of a line: its own end, or the start of the next line. -1 = unknown. */
    public double endOf(int i) {
        Line l = lines.get(i);
        if (l.end > l.start && l.start >= 0) return l.end;
        if (i + 1 < lines.size() && lines.get(i + 1).start > l.start) return lines.get(i + 1).start;
        return -1;
    }

    /** {firstLine, lastLine} of every stanza. */
    public List<int[]> stanzas() {
        List<int[]> r = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (r.isEmpty() || lines.get(i).stanza != lines.get(i - 1).stanza) r.add(new int[]{i, i});
            else r.get(r.size() - 1)[1] = i;
        }
        return r;
    }

    // ---------- recording ----------
    private static String squash(String s) { return s.toLowerCase().replaceAll("[^a-z0-9]", ""); }

    /** Words that identify the recording of a song when "audio:" is empty. */
    private static final Map<String, String[]> ALIASES = new HashMap<>();
    static { ALIASES.put("the little chicks", new String[]{"pollitos", "chicks"}); }

    /** The WAV recording of this song: the "audio:" file, or a file in audio/ whose name contains the song name. */
    public synchronized File audioFile() {
        if (audioLooked) return audioCache;
        audioLooked = true;
        File dir = Theme.root().resolve("audio").toFile();
        if (audio != null && !audio.isEmpty()) {
            File f = new File(dir, audio);
            if (f.exists()) { audioCache = f; return f; }
        }
        File[] files = dir.listFiles((d, n) -> n.toLowerCase().endsWith(".wav"));
        if (files == null) return null;
        List<String> keys = new ArrayList<>();
        keys.add(squash(id)); keys.add(squash(title));
        for (String a : ALIASES.getOrDefault(id.toLowerCase(), new String[0])) keys.add(a);
        Arrays.sort(files);
        for (File f : files) {
            String n = squash(f.getName());
            for (String k : keys) if (k.length() >= 4 && n.contains(k)) { audioCache = f; return f; }
        }
        return null;
    }

    public String sourceLabel() {
        if (!playable()) return "Lyrics needed";
        if (audioFile() != null) return timed() ? "Singer recording" : "Recording: needs SYNC";
        if (hasMelody()) return "Melody";
        return "Computer voice";
    }

    // ---------- loading ----------
    private static List<Song> CACHE;
    public static synchronized void reload() { CACHE = null; }

    public static synchronized List<Song> all() {
        if (CACHE != null) return CACHE;
        Path root = Theme.root();
        Path[] dirs = {root.resolve("song"), root.resolve("content").resolve("songs")};
        Map<String, String> texts = new LinkedHashMap<>();
        Map<String, Path> paths = new HashMap<>();
        for (Map.Entry<String, String> e : DefaultSongs.ALL.entrySet()) texts.put(e.getKey(), e.getValue());
        for (Path dir : dirs) {
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> s = Files.list(dir)) {
                List<Path> fs = new ArrayList<>();
                s.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".txt")).sorted().forEach(fs::add);
                for (Path p : fs) {
                    String id = p.getFileName().toString().replaceAll("(?i)\\.txt$", "");
                    if (paths.containsKey(id)) continue;           // the first folder wins
                    try { texts.put(id, new String(Files.readAllBytes(p), StandardCharsets.UTF_8)); paths.put(id, p); }
                    catch (Exception ignored) {}
                }
            } catch (Exception ignored) {}
        }
        List<Song> list = new ArrayList<>();
        for (Map.Entry<String, String> e : texts.entrySet()) {
            Song s = parse(e.getKey(), e.getValue());
            if (s == null) continue;
            s.path = paths.get(e.getKey());
            list.add(s);
        }
        list.sort(Comparator.comparingInt(s -> s.level));   // stable: keeps the order inside a level
        CACHE = list;
        return list;
    }

    /** Cover picture of the song: images/song-<id>.jpg (or .png), for example song-twinkle.jpg. Empty when there is none. */
    public String cover() {
        String base = "song-" + id.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        for (String ext : new String[]{".jpg", ".jpeg", ".png"})
            if (java.nio.file.Files.exists(Theme.root().resolve("images").resolve(base + ext))) return base + ext;
        return "";
    }

    public static List<Song> ofLevel(int level) {
        List<Song> l = new ArrayList<>();
        for (Song s : all()) if (s.level == level) l.add(s);
        return l;
    }

    private static final java.util.regex.Pattern HEADER = java.util.regex.Pattern.compile("^(title|artist|level|audio|tempo)\\s*:(.*)$", java.util.regex.Pattern.CASE_INSENSITIVE);

    /** Removes the (backing vocals) and extra spaces: this is what the student sings. */
    static String clean(String s) { return s.replaceAll("\\([^)]*\\)", " ").replaceAll("\\s+", " ").trim(); }

    static Song parse(String id, String text) {
        String title = id, artist = "", audio = ""; int level = 0; double tempo = 100;
        // pass 1: header + classify every row
        List<String[]> rows = new ArrayList<>();      // {kind, ...}   kind: PIPE | PLAIN | BLANK
        boolean started = false;
        for (String raw : text.split("\\r?\\n")) {
            String line = raw.replace("\uFEFF", "").trim();
            if (line.startsWith("#")) continue;
            if (line.isEmpty()) { if (started) rows.add(new String[]{"BLANK"}); continue; }
            java.util.regex.Matcher m = HEADER.matcher(line);
            if (!started && m.matches()) {
                String k = m.group(1).toLowerCase(), v = m.group(2).trim();
                switch (k) {
                    case "title": if (!v.isEmpty()) title = v; break;
                    case "artist": artist = v.equalsIgnoreCase("none") ? "" : v; break;
                    case "audio": audio = v; break;
                    case "tempo": try { tempo = Double.parseDouble(v); } catch (NumberFormatException ignored) {} break;
                    default: {
                        String lv = v.toLowerCase();
                        level = lv.startsWith("m") || lv.equals("1") ? 1 : lv.startsWith("a") || lv.equals("2") ? 2 : 0;
                    }
                }
                continue;
            }
            started = true;
            if (line.indexOf('|') >= 0) {
                String[] p = line.split("\\|", -1);
                if (p.length >= 3 && !p[2].trim().isEmpty())
                    rows.add(new String[]{"PIPE", p[0], p[1], p[2].trim(), p.length > 3 ? p[3].trim() : ""});
            } else rows.add(new String[]{"PLAIN", line});
        }
        boolean hasPlain = false;
        for (String[] r : rows) if (r[0].equals("PLAIN")) hasPlain = true;

        Song s = new Song(id, title, artist, level, audio, tempo);
        int stanza = 0; boolean pendingBreak = false;
        for (String[] r : rows) {
            Line l;
            if (r[0].equals("BLANK")) { pendingBreak = true; continue; }
            if (r[0].equals("PLAIN")) l = new Line(r[1], -1, -1, "");
            else {
                double st = time(r[1]), en = time(r[2]);
                // melody-only sample rows are ignored when the file also has plain lyrics
                if (hasPlain && st < 0) continue;
                l = new Line(r[3], st, en, r[4]);
            }
            if (l.text.isEmpty()) continue;
            if (pendingBreak && !s.lines.isEmpty()) stanza++;
            pendingBreak = false;
            l.stanza = stanza;
            s.lines.add(l);
        }
        s.splitLongStanzas();
        return s;
    }

    private void splitLongStanzas() {
        int next = 0, i = 0;
        while (i < lines.size()) {
            int j = i;
            while (j + 1 < lines.size() && lines.get(j + 1).stanza == lines.get(i).stanza) j++;
            int len = j - i + 1;
            if (len <= MAX_STANZA) { for (int k = i; k <= j; k++) lines.get(k).stanza = next; next++; }
            else {
                for (int k = i; k <= j; k++) {
                    int rel = k - i, groups = len / CHUNK;           // the last group takes the remainder
                    lines.get(k).stanza = next + Math.min(rel / CHUNK, groups - 1);
                }
                next += len / CHUNK;
            }
            i = j + 1;
        }
    }

    /** "12.5" or "1:12.5" -> seconds; empty -> -1 */
    static double time(String t) {
        t = t.trim();
        if (t.isEmpty()) return -1;
        try {
            int c = t.indexOf(':');
            if (c > 0) return Integer.parseInt(t.substring(0, c).trim()) * 60 + Double.parseDouble(t.substring(c + 1).trim());
            return Double.parseDouble(t);
        } catch (NumberFormatException e) { return -1; }
    }

    // ---------- saving the timing made with SYNC ----------
    public void saveTiming(double[] starts, double[] ends, String audioName) throws java.io.IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("title: ").append(title).append('\n');
        sb.append("artist: ").append(artist).append('\n');
        sb.append("level: ").append(level == 0 ? "basic" : level == 1 ? "medium" : "advanced").append('\n');
        sb.append("audio: ").append(audioName).append('\n');
        if (tempo != 100) sb.append("tempo: ").append(tempo).append('\n');
        sb.append("# start|end|lyric line|melody   (seconds in the recording; a blank line separates stanzas)\n");
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0 && lines.get(i).stanza != lines.get(i - 1).stanza) sb.append('\n');
            sb.append(String.format(Locale.ROOT, "%.2f|%.2f|", starts[i], ends[i])).append(lines.get(i).raw).append('|').append(lines.get(i).notes).append('\n');
        }
        Path target = path != null ? path : Theme.root().resolve("song").resolve(id + ".txt");
        Files.createDirectories(target.getParent());
        Files.write(target, sb.toString().getBytes(StandardCharsets.UTF_8));
        reload();
    }
}
