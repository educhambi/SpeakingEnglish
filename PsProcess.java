import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;

/** A PowerShell script that stays running in the background and talks to Java line by line (Windows only). */
final class PsProcess {
    private final Process proc;
    private final BufferedWriter out;

    private PsProcess(Process p) {
        proc = p;
        out = new BufferedWriter(new OutputStreamWriter(p.getOutputStream(), StandardCharsets.UTF_8));
    }

    /** Writes the (ASCII only) script to scripts/<name> inside the user's data folder (AppData) and starts it. Each output line goes to onLine; "EOF" when it ends. */
    static PsProcess start(String name, String script, List<String> args, Consumer<String> onLine) throws IOException {
        Path dir = AppData.file("scripts");
        Files.createDirectories(dir);
        Path f = dir.resolve(name);
        Files.write(f, script.getBytes(StandardCharsets.UTF_8));
        List<String> cmd = new ArrayList<>(List.of("powershell", "-NoProfile", "-NonInteractive",
                "-ExecutionPolicy", "Bypass", "-File", f.toString()));
        cmd.addAll(args);
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        Process p = pb.start();
        PsProcess ps = new PsProcess(p);
        Thread t = new Thread(() -> {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String l;
                while ((l = r.readLine()) != null) onLine.accept(l.trim());
            } catch (IOException ignored) {}
            onLine.accept("EOF");
        }, name + "-reader");
        t.setDaemon(true);
        t.start();
        return ps;
    }

    synchronized boolean send(String line) {
        try { out.write(line); out.write("\n"); out.flush(); return true; }
        catch (IOException e) { return false; }
    }

    boolean alive() { return proc.isAlive(); }
    void destroy() { proc.destroy(); }
}
