import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Properties;

/**
 * Guarda usuarios, sesión y progreso en un archivo: data/users.properties
 * Las contraseñas se guardan con hash (SHA-256 + sal), nunca en texto plano.
 */
public class UserStore {

    public static class User {
        public String email, name;
        public int xp, streak;
        public String lastDay = "";
        /** Stars (1-3) of every finished lesson. Key: option.mode.level, for example flashcards.write.0 */
        public final java.util.Map<String, Integer> progress = new java.util.HashMap<>();

        public static String key(Content.Option o, Content.Mode m, int level) { return o.id + "." + m.id + "." + level; }
        public int stars(Content.Option o, Content.Mode m, int level) { return progress.getOrDefault(key(o, m, level), 0); }
        public int totalStars() { int t = 0; for (int s : progress.values()) t += s; return t; }
        public int lessonsDone() { int t = 0; for (int s : progress.values()) if (s > 0) t++; return t; }
        public int optionStars(Content.Option o) {
            int t = 0;
            if (o == Content.Option.SONGS) { for (java.util.Map.Entry<String, Integer> e : progress.entrySet()) if (e.getKey().startsWith("songs.")) t += e.getValue(); return t; }
            for (Content.Mode m : o.modes) for (int l = 0; l < 3; l++) t += stars(o, m, l);
            return t;
        }

        /** Racha vigente: si pasó más de un día sin practicar, vuelve a 0. */
        public int currentStreak() {
            if (lastDay == null || lastDay.isEmpty()) return 0;
            LocalDate last = LocalDate.parse(lastDay), today = LocalDate.now();
            return (last.equals(today) || last.equals(today.minusDays(1))) ? streak : 0;
        }
    }

    private final Path file, backup;
    private final Properties p = new Properties();
    private final SecureRandom rnd = new SecureRandom();

    /**
     * The accounts live in the user's own folder (see AppData), NOT in the project, so a new version of the code
     * (or a new zip) keeps every account and all the progress. The previous place, data/users.properties inside
     * the project, is imported automatically (only what is missing or better is taken).
     */
    public UserStore() { this(AppData.file("users.properties")); }

    UserStore(Path file) {
        this.file = file;
        this.backup = file.resolveSibling(file.getFileName() + ".bak");
        try { Files.createDirectories(file.toAbsolutePath().getParent()); } catch (IOException ignored) {}
        if (!loadInto(p, file)) {                                       // the main file is missing or damaged: use the last good copy
            p.clear();
            if (loadInto(p, backup)) {
                try { Files.copy(backup, file, StandardCopyOption.REPLACE_EXISTING); } catch (IOException ignored) {}
            }
        }
        importLegacy();
    }

    private static boolean loadInto(Properties target, Path f) {
        if (!Files.isRegularFile(f)) return false;
        try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) { target.load(r); return true; }
        catch (Exception e) { return false; }
    }

    /** Writes to a temporary file first and then replaces the real one, so a crash can never leave it half written. */
    private synchronized void flush() {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) { p.store(w, "Speaking English - user data"); }
            if (Files.isRegularFile(file)) Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);   // last good copy
            try { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING); }
        } catch (IOException e) { e.printStackTrace(); }
    }

    // ---- accounts of the old place (project/data/users.properties) ----
    private static final String[] FIELDS = {"name", "salt", "pass", "secret", "xp", "streak", "lastDay", "progress"};

    private void importLegacy() {
        boolean changed = false;
        java.util.Set<Path> seen = new java.util.LinkedHashSet<>();
        seen.add(file.toAbsolutePath().normalize());
        for (Path base : new Path[]{Theme.root(), Paths.get("").toAbsolutePath()}) {
            Path f = base.resolve("data").resolve("users.properties").toAbsolutePath().normalize();
            if (!seen.add(f) || !Files.isRegularFile(f)) continue;
            Properties old = new Properties();
            if (!loadInto(old, f)) continue;
            String marker = "import." + Integer.toHexString(f.toString().hashCode());
            String stamp = "0";
            try { stamp = String.valueOf(Files.getLastModifiedTime(f).toMillis()); } catch (IOException ignored) {}
            if (stamp.equals(p.getProperty(marker))) continue;          // already imported, nothing new in it
            mergeLegacy(old);
            p.setProperty(marker, stamp);
            changed = true;
        }
        if (changed) flush();
    }

    private void mergeLegacy(Properties old) {
        for (String key : old.stringPropertyNames()) {
            if (!key.startsWith("user.") || !key.endsWith(".name")) continue;
            String email = key.substring(5, key.length() - 5);
            if (p.containsKey("deleted." + email)) continue;     // the user deleted this account on purpose
            if (!exists(email)) {
                for (String f : FIELDS) { String v = old.getProperty(k(email, f)); if (v != null) p.setProperty(k(email, f), v); }
            } else {
                // the same account is in both places: keep the best of each
                int xp = Math.max(num(p.getProperty(k(email, "xp"))), num(old.getProperty(k(email, "xp"))));
                p.setProperty(k(email, "xp"), String.valueOf(xp));
                java.util.Map<String, Integer> best = new java.util.HashMap<>(parseProgress(p.getProperty(k(email, "progress"), "")));
                parseProgress(old.getProperty(k(email, "progress"), "")).forEach((s, v) -> best.merge(s, v, Math::max));
                p.setProperty(k(email, "progress"), joinProgress(best));
                String a = p.getProperty(k(email, "lastDay"), ""), b = old.getProperty(k(email, "lastDay"), "");
                if (b.compareTo(a) > 0) {
                    p.setProperty(k(email, "lastDay"), b);
                    p.setProperty(k(email, "streak"), old.getProperty(k(email, "streak"), "0"));
                }
            }
        }
        if (p.getProperty("session.email") == null && old.getProperty("session.email") != null)
            p.setProperty("session.email", old.getProperty("session.email"));
    }

    private static int num(String s) { try { return Integer.parseInt(s == null ? "0" : s.trim()); } catch (NumberFormatException e) { return 0; } }

    private static java.util.Map<String, Integer> parseProgress(String s) {
        java.util.Map<String, Integer> m = new java.util.HashMap<>();
        for (String part : s.split(",")) {
            int eq = part.indexOf('=');
            if (eq < 1) continue;
            try { m.put(part.substring(0, eq).trim(), Integer.parseInt(part.substring(eq + 1).trim())); }
            catch (NumberFormatException ignored) {}
        }
        return m;
    }

    private static String joinProgress(java.util.Map<String, Integer> m) {
        StringBuilder sb = new StringBuilder();
        for (java.util.Map.Entry<String, Integer> e : m.entrySet())
            sb.append(sb.length() > 0 ? "," : "").append(e.getKey()).append('=').append(e.getValue());
        return sb.toString();
    }

    private static String norm(String email) { return email == null ? "" : email.trim().toLowerCase(); }
    private String k(String email, String f) { return "user." + email + "." + f; }
    private boolean exists(String email) { return p.containsKey(k(email, "name")); }

    private static String hash(String salt, String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(md.digest((salt + ":" + text).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    private String newSalt() { byte[] b = new byte[16]; rnd.nextBytes(b); return Base64.getEncoder().encodeToString(b); }

    /** @return mensaje de error, o null si todo salió bien. */
    public String register(String name, String email, String pass, String secret) {
        email = norm(email); name = name.trim(); secret = secret.trim().toLowerCase();
        if (name.isEmpty()) return "Enter your name.";
        if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) return "Enter a valid email.";
        if (pass.length() < 6) return "The password must have at least 6 characters.";
        if (secret.length() < 3) return "Enter a secret word (at least 3 letters) to recover your password.";
        if (exists(email)) return "That email already has an account. Please log in.";
        p.remove("deleted." + email);
        String salt = newSalt();
        p.setProperty(k(email, "name"), name);
        p.setProperty(k(email, "salt"), salt);
        p.setProperty(k(email, "pass"), hash(salt, pass));
        p.setProperty(k(email, "secret"), hash(salt, secret));
        p.setProperty(k(email, "xp"), "0");
        p.setProperty(k(email, "streak"), "0");
        p.setProperty(k(email, "lastDay"), "");
        p.setProperty(k(email, "progress"), "");
        flush();
        return null;
    }

    public User login(String email, String pass) {
        email = norm(email);
        if (!exists(email)) return null;
        String salt = p.getProperty(k(email, "salt"));
        if (!hash(salt, pass).equals(p.getProperty(k(email, "pass")))) return null;
        return load(email);
    }

    /**
     * Deletes an account (name, password, XP, stars, streak) from this computer. It needs the password.
     * It leaves a mark so the account is not brought back from an old data/users.properties, and it also
     * cleans the backup copy (.bak).
     * @return an error message, or null if the account was deleted.
     */
    public String deleteAccount(String email, String pass) {
        email = norm(email);
        if (login(email, pass == null ? "" : pass) == null) return "The password is not correct.";
        for (String f : FIELDS) p.remove(k(email, f));
        p.setProperty("deleted." + email, "1");
        if (email.equals(p.getProperty("session.email"))) p.remove("session.email");
        flush();
        try { Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING); } catch (IOException ignored) {}   // no old copy keeps the account
        return null;
    }

    /** @return mensaje de error, o null si la contraseña se cambió. */
    public String recover(String email, String secret, String newPass) {
        email = norm(email);
        if (!exists(email)) return "We could not find an account with that email.";
        String salt = p.getProperty(k(email, "salt"));
        if (!hash(salt, secret.trim().toLowerCase()).equals(p.getProperty(k(email, "secret"))))
            return "The secret word is not correct.";
        if (newPass.length() < 6) return "The new password must have at least 6 characters.";
        p.setProperty(k(email, "pass"), hash(salt, newPass));
        flush();
        return null;
    }

    // ---- sesión (inicio automático) ----
    public void saveSession(String email) { p.setProperty("session.email", norm(email)); flush(); }
    public void clearSession() { p.remove("session.email"); flush(); }
    public User autoLogin() {
        String e = p.getProperty("session.email");
        return (e == null || e.isEmpty() || !exists(e)) ? null : load(e);
    }

    /** Every account saved on this computer (used by the local Friends Ranking). */
    public java.util.List<User> allUsers() {
        java.util.List<User> l = new java.util.ArrayList<>();
        for (String key : new java.util.TreeSet<>(p.stringPropertyNames()))
            if (key.startsWith("user.") && key.endsWith(".name")) l.add(load(key.substring(5, key.length() - 5)));
        return l;
    }

    // ---- progreso ----
    public User load(String email) {
        User u = new User();
        u.email = email;
        u.name = p.getProperty(k(email, "name"), "");
        u.xp = Integer.parseInt(p.getProperty(k(email, "xp"), "0"));
        u.streak = Integer.parseInt(p.getProperty(k(email, "streak"), "0"));
        u.lastDay = p.getProperty(k(email, "lastDay"), "");
        u.progress.putAll(parseProgress(p.getProperty(k(email, "progress"), "")));
        return u;
    }

    public void save(User u) {
        p.setProperty(k(u.email, "xp"), String.valueOf(u.xp));
        p.setProperty(k(u.email, "streak"), String.valueOf(u.streak));
        p.setProperty(k(u.email, "lastDay"), u.lastDay);
        p.setProperty(k(u.email, "progress"), joinProgress(u.progress));
        flush();
    }

    public void completeLesson(User u, Content.Option o, Content.Mode m, int level, int stars, int xpGain) {
        completeLesson(u, User.key(o, m, level), stars, xpGain);
    }

    /** Saves the stars of a finished lesson under any key (songs use "songs.say.<song id>"). */
    public void completeLesson(User u, String key, int stars, int xpGain) {
        u.progress.put(key, Math.max(u.progress.getOrDefault(key, 0), stars));
        u.xp += xpGain;
        LocalDate today = LocalDate.now();
        if (u.lastDay == null || u.lastDay.isEmpty()) u.streak = 1;
        else {
            LocalDate last = LocalDate.parse(u.lastDay);
            if (last.equals(today)) { /* ya practicó hoy */ }
            else if (last.equals(today.minusDays(1))) u.streak++;
            else u.streak = 1;
        }
        u.lastDay = today.toString();
        save(u);
    }
}
