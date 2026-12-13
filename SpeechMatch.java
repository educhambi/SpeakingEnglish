import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Decides how much of what the microphone heard "looks like" the sentence the student had to say.
 *
 * The recognizer is free dictation (it can write ANY English word), so it is not forced to pick one of the
 * lesson sentences. Instead of asking for an identical text, this class gives a similarity from 0 to 1:
 *  - word by word: the same word, a word spelled almost the same, or a word that SOUNDS the same
 *    (to / two, write / right, a pull / apple ...) counts as a hit; a missing or extra word costs a little;
 *  - letter by letter: "some thing" and "something" are the same;
 *  - contractions are equal to their long form (I'm = I am) and digits are read as words.
 * LessonScreen accepts the pronunciation when the score reaches MIN_MATCH.
 */
final class SpeechMatch {
    private SpeechMatch() {}

    /** The best score found and the heard text that produced it. */
    static final class Result {
        final double score;
        final String text;      // what the microphone heard
        final String target;    // the accepted answer it matched best
        Result(double score, String text, String target) { this.score = score; this.text = text; this.target = target; }
    }

    /** Best score over the heard text and its alternatives, against every accepted answer. */
    static Result best(String heard, List<String> alternates, List<String> targets) {
        List<String> hs = new ArrayList<>();
        if (heard != null) hs.add(heard);
        if (alternates != null) hs.addAll(alternates);
        double bestScore = 0;
        String bestText = heard == null ? "" : heard;
        String bestTarget = targets.isEmpty() ? "" : targets.get(0);
        for (String h : hs)
            for (String t : targets) {
                double s = score(h, t);
                if (s > bestScore) { bestScore = s; bestText = h; bestTarget = t; }
            }
        return new Result(bestScore, bestText, bestTarget);
    }

    /** 0 = nothing in common, 1 = the same text. */
    static double score(String heard, String target) {
        List<String> hw = words(heard), tw = words(target);
        if (hw.isEmpty() || tw.isEmpty()) return 0;
        double byWords = align(hw, tw);
        String hj = String.join("", hw), tj = String.join("", tw);
        double byLetters = Math.max(ratio(hj, tj), 0.9 * ratio(code(hj), code(tj)));
        return Math.max(byWords, byLetters);
    }

    // ---------- words ----------
    private static List<String> words(String s) {
        List<String> out = new ArrayList<>();
        String n = Content.norm(s);
        if (n.isEmpty()) return out;
        for (String w : n.split(" ")) {
            if (w.matches("[0-9]+")) { for (String x : spell(w).split(" ")) out.add(x); }
            else out.add(w);
        }
        return out;
    }

    private static final String[] ONES = {"zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
            "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"};
    private static final String[] TENS = {"", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"};

    /** "7" -> "seven", "42" -> "forty two", longer numbers digit by digit. */
    private static String spell(String digits) {
        if (digits.length() <= 2) {
            int n = Integer.parseInt(digits);
            if (n < 20) return ONES[n];
            return TENS[n / 10] + (n % 10 == 0 ? "" : " " + ONES[n % 10]);
        }
        StringBuilder sb = new StringBuilder();
        for (char c : digits.toCharArray()) sb.append(sb.length() == 0 ? "" : " ").append(ONES[c - '0']);
        return sb.toString();
    }

    private static final double EXTRA_WORD = 0.3;   // the recognizer added a word that was not asked for

    /** Word-by-word alignment (like edit distance, but a word that is similar costs less than a wrong one). */
    private static double align(List<String> heard, List<String> target) {
        int n = target.size(), m = heard.size();
        double[][] d = new double[n + 1][m + 1];
        for (int i = 1; i <= n; i++) d[i][0] = i;
        for (int j = 1; j <= m; j++) d[0][j] = j * EXTRA_WORD;
        for (int i = 1; i <= n; i++)
            for (int j = 1; j <= m; j++) {
                double sim = wordSim(heard.get(j - 1), target.get(i - 1));
                double sub = sim >= 0.5 ? 1 - sim : 1;
                d[i][j] = Math.min(d[i - 1][j - 1] + sub, Math.min(d[i - 1][j] + 1, d[i][j - 1] + EXTRA_WORD));
            }
        return Math.max(0, 1 - d[n][m] / n);
    }

    static double wordSim(String a, String b) {
        if (a.equals(b)) return 1;
        return Math.max(ratio(a, b), 0.9 * ratio(code(a), code(b)));
    }

    // ---------- letters ----------
    /** 1 - (edit distance / longer length). */
    static double ratio(String a, String b) {
        if (a.isEmpty() && b.isEmpty()) return 1;
        int max = Math.max(a.length(), b.length());
        return 1 - levenshtein(a, b) / (double) max;
    }

    private static int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1], cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++)
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
            int[] t = prev; prev = cur; cur = t;
        }
        return prev[b.length()];
    }

    /**
     * A rough "how it sounds" code: silent letters and spelling variants are unified, similar consonants
     * (b/p, d/t, g/k, f/v, s/z, sh/ch/j, m/n) share a letter and vowels inside the word are ignored.
     * Words with the same code are treated as sounding alike (apple = a pull, write = right, no = know).
     */
    static String code(String s) {
        String w = s.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        if (w.isEmpty()) return "";
        w = w.replaceAll("^kn", "n").replaceAll("^wr", "r").replaceAll("^ps", "s").replaceAll("^wh", "w")
                .replace("ght", "t").replace("gh", "").replace("ph", "f").replace("ck", "k").replace("qu", "kw")
                .replace("tch", "J").replace("sh", "J").replace("ch", "J").replace("dg", "J").replace("th", "t")
                .replaceAll("c(?=[eiy])", "s").replace("x", "ks");
        StringBuilder o = new StringBuilder();
        char last = 0;
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i), m;
            switch (c) {
                case 'b': case 'p': m = 'B'; break;
                case 'd': case 't': m = 'D'; break;
                case 'g': case 'k': case 'c': case 'q': m = 'K'; break;
                case 'f': case 'v': m = 'F'; break;
                case 's': case 'z': m = 'S'; break;
                case 'J': case 'j': m = 'J'; break;
                case 'm': case 'n': m = 'N'; break;
                case 'l': m = 'L'; break;
                case 'r': m = 'R'; break;
                case 'a': case 'e': case 'i': case 'o': case 'u':
                    if (o.length() > 0) continue;       // a vowel inside the word is ignored; one at the start is kept
                    m = 'V'; break;
                default: continue;                      // h, w, y
            }
            if (m != last) { o.append(m); last = m; }
        }
        return o.toString();
    }
}
