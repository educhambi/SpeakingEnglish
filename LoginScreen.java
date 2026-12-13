import javax.swing.*;
import java.awt.*;

/** Pantalla 1: iniciar sesión / crear cuenta / recuperar contraseña. */
public class LoginScreen extends Theme.Gradient {
    private final App app;
    private final CardLayout cl = new CardLayout();
    private final JPanel forms = new JPanel(cl);

    private Theme.Field lEmail, rName, rEmail, cEmail, cSecret, rSecret;
    private Theme.Pass lPass, rPass, rPass2, cPass;
    private JCheckBox remember;
    private JLabel lMsg, rMsg, cMsg;

    public LoginScreen(App app) {
        super(Theme.VIOLET, Theme.BLUE, true);
        this.app = app;
        setLayout(new GridBagLayout());

        GridBagConstraints g = new GridBagConstraints();
        g.gridy = 0; g.fill = GridBagConstraints.BOTH; g.weighty = 1;
        g.gridx = 0; g.weightx = 0.55; add(brandPanel(), g);
        g.gridx = 1; g.weightx = 0.45; add(rightPanel(), g);
    }

    // ---------- Lado izquierdo: marca + collage ----------
    private JPanel brandPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        JPanel head = new JPanel(new FlowLayout(FlowLayout.CENTER, Theme.px(14), 0));
        head.setOpaque(false);
        head.add(Theme.logoComponent(Theme.px(90)));
        JLabel title = Theme.label("Speaking English", 54, true, Color.WHITE);
        head.add(title);
        head.setAlignmentX(0.5f);

        JLabel tag = Theme.label("Learn English, one word at a time", 22, false, new Color(255, 255, 255, 230));
        tag.setAlignmentX(0.5f);

        JPanel collage = new JPanel(new GridLayout(1, 4, Theme.px(18), 0));
        collage.setOpaque(false);
        java.util.List<String> pics = Theme.randomPictures(8);
        String[] files = {pics.get(0), pics.get(1), pics.get(2), pics.get(3)};
        Color[] rings = {Theme.GREEN, Theme.YELLOW, Theme.PINK, Theme.ORANGE};
        for (int i = 0; i < files.length; i++)
            collage.add(new Theme.CircleImg(Theme.image(files[i]), Theme.px(150), rings[i], false));
        collage.setAlignmentX(0.5f);
        JPanel collage2 = new JPanel(new GridLayout(1, 4, Theme.px(18), 0));
        collage2.setOpaque(false);
        String[] files2 = {pics.get(4), pics.get(5), pics.get(6), pics.get(7)};
        Color[] rings2 = {Theme.BLUE_L, Theme.GREEN_L, Theme.PURPLE, Theme.RED_L};
        for (int i = 0; i < files2.length; i++)
            collage2.add(new Theme.CircleImg(Theme.image(files2[i]), Theme.px(150), rings2[i], false));
        collage2.setAlignmentX(0.5f);

        JLabel hint = Theme.label("Look at the picture, type the word and say it out loud!", 18, true, new Color(255, 255, 255, 220));
        hint.setAlignmentX(0.5f);

        box.add(head);
        box.add(Box.createVerticalStrut(Theme.px(8)));
        box.add(tag);
        box.add(Box.createVerticalStrut(Theme.px(34)));
        box.add(collage);
        box.add(Box.createVerticalStrut(Theme.px(10)));
        box.add(collage2);
        box.add(Box.createVerticalStrut(Theme.px(26)));
        box.add(hint);
        p.add(box);
        return p;
    }

    // ---------- Lado derecho: formularios ----------
    private JPanel rightPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        Theme.Card card = new Theme.Card(Theme.px(34));
        card.setLayout(new BorderLayout());
        forms.setOpaque(false);
        forms.add(loginForm(), "login");
        forms.add(registerForm(), "register");
        forms.add(recoverForm(), "recover");
        card.add(forms, BorderLayout.CENTER);
        p.add(card);
        return p;
    }

    private static class Form extends JPanel {
        Form() { setOpaque(false); setLayout(new BoxLayout(this, BoxLayout.Y_AXIS)); }
        @Override public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            d.width = Theme.px(410);
            return d;
        }
    }

    private <T extends JComponent> T put(JPanel p, T c, int gap) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (gap > 0) p.add(Box.createVerticalStrut(Theme.px(gap)));
        p.add(c);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return c;
    }

    private JButton link(String text, Runnable r) {
        JButton b = new JButton(text);
        b.setBorderPainted(false); b.setContentAreaFilled(false); b.setFocusPainted(false);
        b.setForeground(Theme.BLUE_D); b.setFont(Theme.font(16, true));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setMargin(new Insets(0, 0, 0, 0));
        b.addActionListener(e -> r.run());
        return b;
    }

    private JLabel msgLabel() {
        JLabel l = Theme.label(" ", 15, true, Theme.RED_D);
        return l;
    }
    private void msg(JLabel l, String text, boolean ok) {
        l.setForeground(ok ? Theme.GREEN_T : Theme.RED_D);
        l.setText("<html>" + text + "</html>");
    }
    private void clearMsgs() { lMsg.setText(" "); rMsg.setText(" "); cMsg.setText(" "); }
    private void show(String name) { clearMsgs(); cl.show(forms, name); }

    private Theme.Btn primary(String text, Runnable r) {
        Theme.Btn b = new Theme.Btn(text, Theme.GREEN, Theme.GREEN_D, Color.WHITE);
        b.setFont(Theme.font(19, true));
        b.addActionListener(e -> r.run());
        return b;
    }

    private JPanel loginForm() {
        Form f = new Form();
        put(f, Theme.label("Welcome back!", 30, true, Theme.INK), 0);
        put(f, Theme.label("Log in to keep learning", 16, false, Theme.GRAY), 4);
        lEmail = put(f, new Theme.Field("Email"), 22);
        lPass = put(f, new Theme.Pass("Password"), 12);
        remember = new JCheckBox("Keep me logged in");
        remember.setOpaque(false); remember.setSelected(true); remember.setFont(Theme.font(15, false)); remember.setForeground(Theme.INK);
        remember.setFocusPainted(false);
        put(f, remember, 8);
        lMsg = put(f, msgLabel(), 6);
        Runnable go = () -> {
            UserStore.User u = app.store().login(lEmail.getText(), new String(lPass.getPassword()));
            if (u == null) { msg(lMsg, "Wrong email or password.", false); return; }
            lPass.setText("");
            app.onLogin(u, remember.isSelected());
        };
        put(f, primary("LOG IN", go), 8);
        lEmail.addActionListener(e -> lPass.requestFocusInWindow());
        lPass.addActionListener(e -> go.run());
        put(f, link("Forgot your password?", () -> show("recover")), 16);
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        row.setOpaque(false);
        row.add(Theme.label("Don't have an account?  ", 16, false, Theme.GRAY));
        row.add(link("Create account", () -> show("register")));
        put(f, row, 8);
        return f;
    }

    private JPanel registerForm() {
        Form f = new Form();
        put(f, Theme.label("Create your account", 30, true, Theme.INK), 0);
        put(f, Theme.label("It's free and takes one minute", 16, false, Theme.GRAY), 4);
        rName = put(f, new Theme.Field("Your name"), 18);
        rEmail = put(f, new Theme.Field("Email"), 10);
        rPass = put(f, new Theme.Pass("Password (at least 6 characters)"), 10);
        rPass2 = put(f, new Theme.Pass("Repeat the password"), 10);
        rSecret = put(f, new Theme.Field("Secret word (to recover your password)"), 10);
        rMsg = put(f, msgLabel(), 6);
        Runnable go = () -> {
            String pass = new String(rPass.getPassword());
            if (!pass.equals(new String(rPass2.getPassword()))) { msg(rMsg, "The passwords don't match.", false); return; }
            String err = app.store().register(rName.getText(), rEmail.getText(), pass, rSecret.getText());
            if (err != null) { msg(rMsg, err, false); return; }
            UserStore.User u = app.store().login(rEmail.getText(), pass);
            rPass.setText(""); rPass2.setText("");
            app.onLogin(u, true);
        };
        put(f, primary("CREATE ACCOUNT", go), 8);
        rSecret.addActionListener(e -> go.run());
        put(f, link("\u2190 I already have an account, log in", () -> show("login")), 14);
        return f;
    }

    private JPanel recoverForm() {
        Form f = new Form();
        put(f, Theme.label("Reset password", 30, true, Theme.INK), 0);
        put(f, Theme.label("Enter your email and your secret word", 16, false, Theme.GRAY), 4);
        cEmail = put(f, new Theme.Field("Email"), 20);
        cSecret = put(f, new Theme.Field("Secret word"), 10);
        cPass = put(f, new Theme.Pass("New password"), 10);
        cMsg = put(f, msgLabel(), 6);
        Runnable go = () -> {
            String err = app.store().recover(cEmail.getText(), cSecret.getText(), new String(cPass.getPassword()));
            if (err != null) { msg(cMsg, err, false); return; }
            lEmail.setText(cEmail.getText());
            cSecret.setText(""); cPass.setText("");
            show("login");
            msg(lMsg, "Password updated! You can log in now.", true);
        };
        put(f, primary("CHANGE PASSWORD", go), 8);
        cPass.addActionListener(e -> go.run());
        put(f, link("\u2190 Back to log in", () -> show("login")), 14);
        return f;
    }

    /** Se llama al volver a esta pantalla (cerrar sesión). */
    public void reset() {
        lPass.setText(""); clearMsgs(); cl.show(forms, "login");
    }
}
