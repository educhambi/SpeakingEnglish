import javax.swing.SwingUtilities;
import java.io.IOException;
import java.io.Reader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Friends Ranking: who has more XP.
 *
 * ONLINE: every friend's app writes its own XP to a small shared database and reads everybody's. The database is a
 * Firebase Realtime Database (free); the app only needs its web address, which is written in leaderboard.properties
 * (inside the data folder, see AppData). Nothing else is installed: it uses plain HTTPS (java.net.http).
 * The e-mail is never uploaded: the player is identified by a hash of it.
 *
 * OFFLINE / NOT CONFIGURED: the ranking shows the accounts that exist on this computer, so it always works.
 */
final class Leaderboard {
    private Leaderboard() {}

    static final class Entry {
        final String name; final int xp, stars; final boolean me;
        Entry(String name, int xp, int stars, boolean me) { this.name = name; this.xp = xp; this.stars = stars; this.me = me; }
    }

    static final class Board {
        final List<Entry> entries; final boolean online; final String note;
        Board(List<Entry> entries, boolean online, String note) { this.entries = entries; this.online = online; this.note = note; }
    }

    interface Callback { void done(Board board); }

    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "leaderboard"); t.setDaemon(true); return t;
    });

    /** Updates my score and loads the ranking in the background; the callback runs on the Swing thread. */
    static void refresh(UserStore store, UserStore.User me, Callback cb) {
        EXEC.execute(() -> {
            Board b = load(store, me);
            SwingUtilities.invokeLater(() -> cb.done(b));
        });
    }

    /** Removes my line from the online ranking (best effort, in the background). Used when an account is deleted. */
    static void remove(String email) {
        EXEC.execute(() -> {
            try {
                Config c = config();
                if (c.url.isEmpty()) return;
                HttpRequest req = HttpRequest.newBuilder(URI.create(base(c) + "/" + playerKey(email) + ".json"))
                        .timeout(Duration.ofSeconds(8)).DELETE().build();
                http().send(req, HttpResponse.BodyHandlers.discarding());
            } catch (Exception ignored) {}
        });
    }

    // ---------- configuration ----------
    private static final String TEMPLATE = String.join(System.lineSeparator(),
            "# FRIENDS RANKING - ranking en linea con tus amigos (compiten por XP)",
            "#",
            "# Mientras 'url' este vacia, el ranking solo muestra las cuentas de ESTA computadora.",
            "# Para competir con tus amigos por internet:",
            "#  1. Entra a https://console.firebase.google.com con una cuenta de Google y crea un proyecto (gratis).",
            "#  2. Build > Realtime Database > Create database (elige 'modo de prueba / test mode').",
            "#  3. En la pestana 'Rules' escribe esto y pulsa Publish:   { \"rules\": { \".read\": true, \".write\": true } }",
            "#  4. Copia la direccion de la base de datos (algo como https://mi-proyecto-default-rtdb.firebaseio.com)",
            "#     y pegala abajo, despues de 'url='.",
            "#  5. TODOS tus amigos deben poner la MISMA url y el MISMO group. Reinicia la app.",
            "# (Cualquiera que tenga la url puede leer y escribir el ranking: usala solo con tus amigos.)",
            "",
            "url=",
            "group=friends",
            "");

    static final class Config {
        final String url, group;
        Config(String url, String group) { this.url = url; this.group = group; }
    }

    static Config config() {
        Path f = AppData.file("leaderboard.properties");
        try {
            if (!Files.exists(f)) Files.writeString(f, TEMPLATE, StandardCharsets.UTF_8);
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) { p.load(r); }
            String url = p.getProperty("url", "").trim();
            while (url.endsWith("/")) url = url.substring(0, url.length() - 1);
            String group = p.getProperty("group", "friends").trim().replaceAll("[^A-Za-z0-9_-]", "");
            if (group.isEmpty()) group = "friends";
            return new Config(url, group);
        } catch (Exception e) {
            return new Config("", "friends");
        }
    }

    // ---------- loading ----------
    /** Blocking version (used by refresh and by the tests). Never throws. */
    static Board load(UserStore store, UserStore.User me) {
        // Solo local: el ranking se arma con las cuentas guardadas en esta computadora (users.properties).
        return local(store, me, "Ranking local: cuentas de esta computadora.");
    }

    /** Solo estas personas aparecen en el ranking (se compara por el INICIO del nombre, sin importar mayusculas). */
    private static final String[] PERMITIDOS = {"carlos", "edwin", "diego", "romaneth", "yesenia"};

    private static boolean permitido(String nombre) {
        String n = nombre == null ? "" : nombre.trim().toLowerCase();
        for (String p : PERMITIDOS) if (n.startsWith(p)) return true;
        return false;
    }

    private static Board local(UserStore store, UserStore.User me, String note) {
        List<Entry> l = new ArrayList<>();
        for (UserStore.User u : store.allUsers()) {
            boolean soyYo = me != null && u.email.equals(me.email);
            if (permitido(u.name) || soyYo) l.add(new Entry(u.name, u.xp, u.totalStars(), soyYo));
        }
        sort(l);
        return new Board(l, false, note);
    }

    private static void sort(List<Entry> l) {
        l.sort(Comparator.<Entry>comparingInt(e -> -e.xp).thenComparingInt(e -> -e.stars).thenComparing(e -> e.name.toLowerCase()));
    }

    private static String shortMsg(Exception e) {
        String m = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        return m.length() > 80 ? m.substring(0, 80) + "..." : m;
    }

    // ---------- online ----------
    private static HttpClient client;
    private static synchronized HttpClient http() {
        if (client == null) client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
        return client;
    }

    /** Anonymous id of a player: a hash of the e-mail (the e-mail itself is never sent). */
    static String playerKey(String email) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(("speaking-english:" + email.trim().toLowerCase()).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 16; i++) sb.append(String.format("%02x", h[i]));
            return sb.toString();
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    private static String base(Config c) { return c.url + "/groups/" + c.group + "/players"; }

    private static void publish(Config c, UserStore.User me) throws IOException, InterruptedException {
        if (me == null) return;
        String name = me.name == null || me.name.isBlank() ? "Player" : me.name.trim();
        if (name.length() > 30) name = name.substring(0, 30);
        String json = "{\"name\":" + Json.quote(name) + ",\"xp\":" + me.xp + ",\"stars\":" + me.totalStars()
                + ",\"updated\":" + System.currentTimeMillis() + "}";
        HttpRequest req = HttpRequest.newBuilder(URI.create(base(c) + "/" + playerKey(me.email) + ".json"))
                .timeout(Duration.ofSeconds(8)).header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8)).build();
        HttpResponse<String> r = http().send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (r.statusCode() / 100 != 2) throw new IOException("HTTP " + r.statusCode() + (r.statusCode() == 401 ? " - check the Rules of the database" : ""));
    }

    @SuppressWarnings("unchecked")
    private static List<Entry> fetch(Config c, UserStore.User me) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder(URI.create(base(c) + ".json")).timeout(Duration.ofSeconds(8)).GET().build();
        HttpResponse<String> r = http().send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (r.statusCode() / 100 != 2) throw new IOException("HTTP " + r.statusCode() + (r.statusCode() == 401 ? " - check the Rules of the database" : ""));
        Object root;
        try { root = Json.parse(r.body()); } catch (RuntimeException e) { throw new IOException("unexpected answer"); }
        List<Entry> out = new ArrayList<>();
        String mine = me == null ? "" : playerKey(me.email);
        if (root instanceof Map) {
            for (Map.Entry<String, Object> e : ((Map<String, Object>) root).entrySet()) {
                if (!(e.getValue() instanceof Map)) continue;
                Map<String, Object> v = (Map<String, Object>) e.getValue();
                Object n = v.get("name");
                out.add(new Entry(n instanceof String ? (String) n : "Player", asInt(v.get("xp")), asInt(v.get("stars")), e.getKey().equals(mine)));
            }
        }
        sort(out);
        return out;
    }

    private static int asInt(Object o) { return o instanceof Number ? ((Number) o).intValue() : 0; }

    // ---------- a very small JSON reader/writer (objects, strings, numbers, null) ----------
    static final class Json {
        private final String s; private int i;
        private Json(String s) { this.s = s; }

        static Object parse(String text) {
            Json j = new Json(text == null ? "null" : text);
            Object v = j.value();
            j.ws();
            if (j.i != j.s.length()) throw new IllegalArgumentException("trailing text");
            return v;
        }

        static String quote(String t) {
            StringBuilder sb = new StringBuilder("\"");
            for (char ch : t.toCharArray()) {
                switch (ch) {
                    case '"': sb.append("\\\""); break;
                    case '\\': sb.append("\\\\"); break;
                    case '\n': sb.append("\\n"); break;
                    case '\r': sb.append("\\r"); break;
                    case '\t': sb.append("\\t"); break;
                    default:
                        if (ch < 0x20) sb.append(String.format("\\u%04x", (int) ch)); else sb.append(ch);
                }
            }
            return sb.append('"').toString();
        }

        private void ws() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }

        private Object value() {
            ws();
            if (i >= s.length()) throw new IllegalArgumentException("empty");
            char c = s.charAt(i);
            if (c == '{') return obj();
            if (c == '[') return arr();
            if (c == '"') return str();
            if (s.startsWith("null", i)) { i += 4; return null; }
            if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
            if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
            return num();
        }

        private Map<String, Object> obj() {
            Map<String, Object> m = new LinkedHashMap<>();
            i++; ws();
            if (i < s.length() && s.charAt(i) == '}') { i++; return m; }
            while (true) {
                ws(); String k = str(); ws();
                if (i >= s.length() || s.charAt(i) != ':') throw new IllegalArgumentException("':' expected");
                i++;
                m.put(k, value()); ws();
                if (i >= s.length()) throw new IllegalArgumentException("unterminated object");
                char c = s.charAt(i++);
                if (c == '}') return m;
                if (c != ',') throw new IllegalArgumentException("',' expected");
            }
        }

        private List<Object> arr() {
            List<Object> l = new ArrayList<>();
            i++; ws();
            if (i < s.length() && s.charAt(i) == ']') { i++; return l; }
            while (true) {
                l.add(value()); ws();
                if (i >= s.length()) throw new IllegalArgumentException("unterminated array");
                char c = s.charAt(i++);
                if (c == ']') return l;
                if (c != ',') throw new IllegalArgumentException("',' expected");
            }
        }

        private String str() {
            if (i >= s.length() || s.charAt(i) != '"') throw new IllegalArgumentException("string expected");
            i++;
            StringBuilder sb = new StringBuilder();
            while (i < s.length()) {
                char c = s.charAt(i++);
                if (c == '"') return sb.toString();
                if (c != '\\') { sb.append(c); continue; }
                if (i >= s.length()) break;
                char e = s.charAt(i++);
                switch (e) {
                    case 'n': sb.append('\n'); break;
                    case 'r': sb.append('\r'); break;
                    case 't': sb.append('\t'); break;
                    case 'b': sb.append('\b'); break;
                    case 'f': sb.append('\f'); break;
                    case 'u':
                        if (i + 4 > s.length()) throw new IllegalArgumentException("bad escape");
                        sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; break;
                    default: sb.append(e);
                }
            }
            throw new IllegalArgumentException("unterminated string");
        }

        private Number num() {
            int st = i;
            while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
            if (st == i) throw new IllegalArgumentException("unexpected character");
            return Double.valueOf(s.substring(st, i));
        }
    }
}
