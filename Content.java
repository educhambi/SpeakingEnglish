import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The course: 5 main options, each with practices (modes) and 3 levels. Exercises are read from the content/ folder. */
public final class Content {
    private Content() {}

    public static final String[] LEVELS = {"Basic", "Medium", "Advanced"};
    /** Most exercises used in one lesson (if a level has more, a random selection is used). */
    public static final int MAX_PER_LESSON = 20;

    public enum Mode {
        PICK("pick", "Recognize", "Look and pick the right word"),
        SAY("say", "Pronunciation", "Listen and say it out loud"),
        LISTEN("listen", "Listening", "Listen and type what you hear"),
        WRITE("write", "Writing", "Type the answer");
        public final String id, title, desc;
        Mode(String id, String title, String desc) { this.id = id; this.title = title; this.desc = desc; }
    }

    public enum Option {
        FLASH("flashcards", "Flashcards", "apple.jpg", "Objects and verbs with pictures",
                new Mode[]{Mode.PICK, Mode.SAY, Mode.LISTEN, Mode.WRITE}),
        SENTENCES("sentences", "Sentences", "write.jpg", "Build and master speaking full sentences",
                new Mode[]{Mode.SAY, Mode.LISTEN, Mode.WRITE}),
        QA("questions", "Questions & Answers", "ask.jpg", "Answer questions and learn to ask them",
                new Mode[]{Mode.SAY, Mode.LISTEN, Mode.WRITE}),
        PHRASES("phrases", "Frequent Phrases", "talk.jpg", "Expressions and phrases for use every day",
                new Mode[]{Mode.SAY, Mode.LISTEN, Mode.WRITE}),
        SONGS("songs", "Songs", "sing.jpg", "Sing along and pronounce the lines",
                new Mode[]{Mode.SAY});

        public final String id, title, pic, sub;
        public final Mode[] modes;
        Option(String id, String title, String pic, String sub, Mode[] modes) {
            this.id = id; this.title = title; this.pic = pic; this.sub = sub; this.modes = modes;
        }
        /** Songs are practiced line by line, in order. */
        public boolean ordered() { return this == SONGS; }
        /** What a level is about (shown on the level card); empty when there is nothing special to say. */
        public String topic(int level) {
            if (this == FLASH) return level == 0 ? "Objects" : level == 1 ? "Verbs" : "Word clues";
            return "";
        }
    }

    /** One exercise. */
    public static final class Item {
        public final String cue, image;
        public final List<String> answers;
        /** Songs: the line of the song (null otherwise) and whether this is the final "sing the whole song" step. */
        public Song.Line line;
        public boolean finale;
        /** Songs: a "sing the whole stanza" step covers lines from..to; stanza = number of the stanza of a line. */
        public boolean stanzaStep;
        public int stanza, from, to;
        /** Questions & Answers: true when the student must ASK the question (the line starts with [ask]); the answers are then the question to say. */
        public final boolean asking;
        Item(String cue, List<String> answers, String image) {
            boolean ask = cue.regionMatches(true, 0, "[ask]", 0, 5);
            this.asking = ask;
            this.cue = ask ? cue.substring(5).trim() : cue;
            this.answers = answers; this.image = image;
        }
        public String answer() { return answers.get(0); }
        /** The cue without the guidance ("Question :: guidance"). */
        public String question() { int i = cue.indexOf("::"); return (i < 0 ? cue : cue.substring(0, i)).trim(); }
        /** The hint under the question ("say that you are fine"), always starting with a capital letter. */
        public String guidance() {
            int i = cue.indexOf("::");
            String g = i < 0 ? "" : cue.substring(i + 2).trim();
            return g.isEmpty() ? g : Character.toUpperCase(g.charAt(0)) + g.substring(1);
        }
    }

    // ---------- loading ----------
    private static final Map<String, List<List<Item>>> CACHE = new HashMap<>();

    private static synchronized List<List<Item>> load(Option o) {
        List<List<Item>> hit = CACHE.get(o.id);
        if (hit != null) return hit;
        List<List<Item>> lv = new ArrayList<>();
        for (int i = 0; i < 3; i++) lv.add(new ArrayList<>());
        // 1) content/<option>.txt next to the images folder (or in the current folder); 2) built-in copy
        String text = null;
        for (Path base : new Path[]{Theme.root(), java.nio.file.Paths.get("").toAbsolutePath()}) {
            Path f = base.resolve("content").resolve(o.id + ".txt");
            if (Files.exists(f)) {
                try { text = new String(Files.readAllBytes(f), StandardCharsets.UTF_8); break; }
                catch (Exception e) { e.printStackTrace(); }
            }
        }
        if (text == null || text.trim().isEmpty()) text = DefaultContent.get(o.id);
        for (String line : text.split("\\r?\\n")) {
            line = line.replace("\uFEFF", "").trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] p = line.split("\\|", -1);
            if (p.length < 3) continue;
            int level = levelOf(p[0].trim());
            if (level < 0) continue;
            List<String> answers = new ArrayList<>();
            for (String a : p[2].split("/")) if (!a.trim().isEmpty()) answers.add(a.trim());
            if (answers.isEmpty()) continue;
            lv.get(level).add(new Item(p[1].trim(), answers, p.length > 3 ? p[3].trim() : ""));
        }
        CACHE.put(o.id, lv);
        return lv;
    }

    private static int levelOf(String s) {
        s = s.toLowerCase();
        if (s.equals("basic") || s.equals("0")) return 0;
        if (s.equals("medium") || s.equals("1")) return 1;
        if (s.equals("advanced") || s.equals("2")) return 2;
        return -1;
    }

    public static List<Item> items(Option o, int level) { return load(o).get(level); }
    public static int count(Option o, int level) { return items(o, level).size(); }

    /** The exercises of one lesson: shuffled (songs keep their order) and limited to MAX_PER_LESSON. */
    public static List<Item> lessonItems(Option o, int level) {
        List<Item> l = new ArrayList<>(items(o, level));
        if (!o.ordered()) {
            Collections.shuffle(l);
            if (l.size() > MAX_PER_LESSON) l = new ArrayList<>(l.subList(0, MAX_PER_LESSON));
        }
        return l;
    }

    public static int totalLessons() { int n = 0; for (Option o : Option.values()) n += o == Option.SONGS ? Song.all().size() : o.modes.length * 3; return n; }
    public static int maxStars(Option o) { return o == Option.SONGS ? Song.all().size() * 3 : o.modes.length * 9; }
    public static int maxStars() { return totalLessons() * 3; }

    // ---------- text helpers ----------
    /** Lower case, straight apostrophes, no other punctuation, single spaces. Used for the speech grammar. */
    public static String plain(String s) {
        if (s == null) return "";
        s = s.toLowerCase(Locale.ROOT).replace('\u2019', '\'').replace('\u2018', '\'').replace('\u00b4', '\'').replace('`', '\'');
        s = s.replaceAll("[^a-z0-9' ]", " ");
        return s.replaceAll("\\s+", " ").trim();
    }

    /** Contractions written WITHOUT the apostrophe (what students usually type) and their long form. */
    private static final Map<String, String> NO_APOSTROPHE = new HashMap<>();
    static {
        String[] p = {"im", "i am", "ive", "i have", "id", "i would", "ill", "i will", "youre", "you are", "youve", "you have", "youll", "you will",
                "hes", "he is", "shes", "she is", "its", "it is", "itll", "it will", "thats", "that is", "whats", "what is",
                "theres", "there is", "heres", "here is", "wheres", "where is", "whos", "who is", "hows", "how is",
                "lets", "let us", "theyre", "they are", "theyve", "they have", "theyll", "they will", "weve", "we have",
                "dont", "do not", "doesnt", "does not", "didnt", "did not", "isnt", "is not", "arent", "are not",
                "wasnt", "was not", "werent", "were not", "hasnt", "has not", "havent", "have not", "hadnt", "had not",
                "couldnt", "could not", "wouldnt", "would not", "shouldnt", "should not", "mustnt", "must not",
                "wont", "will not", "cant", "can not", "cannot", "can not", "shant", "shall not", "aint", "is not"};
        for (int i = 0; i < p.length; i += 2) NO_APOSTROPHE.put(p[i], p[i + 1]);
    }
    private static final java.util.Set<String> IS_STEMS = new java.util.HashSet<>(java.util.Arrays.asList(
            "it", "he", "she", "that", "what", "there", "here", "where", "who", "how", "when", "why", "this", "everyone", "everything", "someone", "nobody"));
    private static final Map<String, String> IRREGULAR = new HashMap<>();
    static {
        String[] p = {"won't", "will not", "can't", "can not", "shan't", "shall not", "ain't", "is not", "let's", "let us"};
        for (int i = 0; i < p.length; i += 2) IRREGULAR.put(p[i], p[i + 1]);
    }

    /** One word: contractions (with or without apostrophe) become their long form, so "I'm", "Im" and "I am" are the same. */
    private static String expand(String w) {
        w = w.replaceAll("^'+|'+$", "");
        if (w.isEmpty()) return "";
        String r = IRREGULAR.get(w);
        if (r != null) return r;
        r = NO_APOSTROPHE.get(w);
        if (r != null) return r;
        if (w.endsWith("n't") && w.length() > 3) return w.substring(0, w.length() - 3) + " not";
        if (w.endsWith("'m") && w.length() > 2) return w.substring(0, w.length() - 2) + " am";
        if (w.endsWith("'re") && w.length() > 3) return w.substring(0, w.length() - 3) + " are";
        if (w.endsWith("'ve") && w.length() > 3) return w.substring(0, w.length() - 3) + " have";
        if (w.endsWith("'ll") && w.length() > 3) return w.substring(0, w.length() - 3) + " will";
        if (w.endsWith("'d") && w.length() > 2) return w.substring(0, w.length() - 2) + " would";
        if (w.endsWith("'s") && w.length() > 2) {
            String stem = w.substring(0, w.length() - 2);
            // "it's / what's / she's ..." = "it is ...";  any other 's is a possessive ("Ana's book" = "Anas book")
            if (IS_STEMS.contains(stem)) return stem + " is";
        }
        return w.replace("'", "");
    }

    /**
     * What is compared when the student types or says something: lower case, no punctuation, no apostrophes,
     * contractions expanded. "I'm fine!", "im fine" and "I am fine" are all the same text.
     */
    public static String norm(String s) {
        String p = plain(s);
        if (p.isEmpty()) return "";
        StringBuilder out = new StringBuilder();
        for (String w : p.split(" ")) {
            String e = expand(w);
            if (!e.isEmpty()) out.append(e).append(' ');
        }
        return out.toString().trim();
    }
    public static boolean same(String a, String b) { return norm(a).equals(norm(b)); }

    /** For showing what the microphone heard: first letter in capitals and a capital "I". */
    public static String pretty(String s) {
        if (s == null) return "";
        s = s.trim().replaceAll("\\s+", " ");
        if (s.isEmpty()) return s;
        s = s.replaceAll("\\bi\\b", "I");
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Words that sound alike: never offered together as options. */
    public static boolean similar(String a, String b) {
        a = a.toLowerCase(); b = b.toLowerCase();
        return (a.equals("talk") && b.equals("speak")) || (a.equals("speak") && b.equals("talk"));
    }
}
