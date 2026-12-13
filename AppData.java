import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Where the accounts, the progress and the logs live: a folder of the USER (outside the project), so changing
 * the code or opening a new zip of the project never loses them.
 *
 *   Windows  %APPDATA%\SpeakingEnglish
 *   Mac      ~/Library/Application Support/SpeakingEnglish
 *   Linux    ~/.local/share/SpeakingEnglish
 *
 * To use another folder: run Java with  -Dspeakingenglish.data=C:\some\folder  or set SPEAKING_ENGLISH_DATA.
 * If the folder cannot be created, the old place (the data/ folder of the project) is used.
 */
final class AppData {
    private AppData() {}

    private static Path dir;

    static synchronized Path dir() {
        if (dir != null) return dir;
        Path p;
        String custom = System.getProperty("speakingenglish.data");
        if (custom == null || custom.isBlank()) custom = System.getenv("SPEAKING_ENGLISH_DATA");
        if (custom != null && !custom.isBlank()) {
            p = Paths.get(custom.trim());
        } else {
            String os = System.getProperty("os.name", "").toLowerCase();
            String home = System.getProperty("user.home", ".");
            if (os.contains("win")) {
                String appData = System.getenv("APPDATA");
                p = (appData != null && !appData.isBlank() ? Paths.get(appData) : Paths.get(home, "AppData", "Roaming")).resolve("SpeakingEnglish");
            } else if (os.contains("mac")) {
                p = Paths.get(home, "Library", "Application Support", "SpeakingEnglish");
            } else {
                String xdg = System.getenv("XDG_DATA_HOME");
                p = (xdg != null && !xdg.isBlank() ? Paths.get(xdg) : Paths.get(home, ".local", "share")).resolve("SpeakingEnglish");
            }
        }
        try {
            Files.createDirectories(p);
            if (!Files.isWritable(p)) throw new IOException("not writable: " + p);
        } catch (Exception e) {
            System.err.println("Could not use " + p + " (" + e.getMessage() + "); using the project's data folder instead.");
            p = Theme.root().resolve("data");
            try { Files.createDirectories(p); } catch (IOException ignored) {}
        }
        return dir = p;
    }

    static Path file(String name) { return dir().resolve(name); }
}
