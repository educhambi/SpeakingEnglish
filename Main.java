import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.event.KeyEvent;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Speaking English - app to learn English. Run this class. */
public class Main extends JFrame implements App {
    private final UserStore store = new UserStore();
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final LoginScreen login;
    private final HomeScreen home;
    private final OptionScreen option;
    private final LessonScreen lesson;
    private final ResultScreen result;
    private UserStore.User current;
    private boolean fullscreen;

    public Main() {
        super("Speaking English");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImage(Theme.logo(64));
        setMinimumSize(new Dimension(1000, 640));

        login = new LoginScreen(this);
        home = new HomeScreen(this);
        option = new OptionScreen(this);
        lesson = new LessonScreen(this);
        result = new ResultScreen(this);
        root.add(login, "login");
        root.add(home, "home");
        root.add(option, "option");
        root.add(lesson, "lesson");
        root.add(result, "result");
        setContentPane(root);

        // F11 = pantalla completa real (sin bordes). Esc = salir de ella.
        JRootPane rp = getRootPane();
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0), "full");
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "exitfull");
        rp.getActionMap().put("full", new AbstractAction() { public void actionPerformed(java.awt.event.ActionEvent e) { setFull(!fullscreen); } });
        rp.getActionMap().put("exitfull", new AbstractAction() { public void actionPerformed(java.awt.event.ActionEvent e) { if (fullscreen) setFull(false); } });

        setExtendedState(JFrame.MAXIMIZED_BOTH);

        // Inicio automático si ya había una sesión guardada
        UserStore.User saved = store.autoLogin();
        if (saved != null) { current = saved; home.setUser(saved); cards.show(root, "home"); }
        else cards.show(root, "login");
    }

    private void setFull(boolean on) {
        GraphicsDevice gd = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        fullscreen = on;
        if (on) {
            dispose(); setUndecorated(true); setVisible(true);
            gd.setFullScreenWindow(this);
        } else {
            gd.setFullScreenWindow(null);
            dispose(); setUndecorated(false); setVisible(true);
            setExtendedState(JFrame.MAXIMIZED_BOTH);
        }
    }

    // ---- App ----
    @Override public UserStore store() { return store; }

    @Override public void onLogin(UserStore.User user, boolean remember) {
        current = user;
        if (remember) store.saveSession(user.email); else store.clearSession();
        home.setUser(user);
        cards.show(root, "home");
    }

    @Override public void logout() {
        store.clearSession();
        current = null;
        login.reset();
        cards.show(root, "login");
    }

    @Override public void goHome() { home.setUser(current); cards.show(root, "home"); }

    @Override public void openOption(Content.Option o, Content.Mode preferred) {
        option.show(current, o, preferred);
        cards.show(root, "option");
    }

    @Override public void startLesson(Content.Option o, Content.Mode m, int level, Song song) {
        lesson.start(o, m, level, song);
        cards.show(root, "lesson");
    }

    @Override public void finishLesson(Content.Option o, Content.Mode m, int level, int stars, int xpGain, int mistakes, Song song) {
        if (song != null) store.completeLesson(current, "songs.say." + song.id, stars, xpGain);
        else store.completeLesson(current, o, m, level, stars, xpGain);
        result.show(current, o, m, level, stars, xpGain, mistakes, song);
        cards.show(root, "result");
    }

    public static void main(String[] args) {
        System.setProperty("sun.java2d.uiScale.enabled", "true");
        Theme.init();
        Speaker.warmUp();   // starts the English voice in the background so the first click is fast
        Runtime.getRuntime().addShutdownHook(new Thread(() -> { Speaker.shutdown(); Recognizer.shutdown(); }));
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }
}
