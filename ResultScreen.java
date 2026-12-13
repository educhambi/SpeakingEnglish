import javax.swing.*;
import java.awt.*;
import java.util.*;
import java.util.List;

/** Screen shown when a lesson ends: stars, XP and confetti. */
public class ResultScreen extends Theme.Gradient {
    private final App app;
    private Content.Option opt;
    private Content.Mode mode;
    private int level;
    private Song song;
    private final JPanel holder = new JPanel(new GridBagLayout());
    private final List<double[]> confetti = new ArrayList<>();
    private final Color[] cols = {Theme.YELLOW, Theme.GREEN, Theme.BLUE, Theme.PINK, Theme.ORANGE, Color.WHITE};
    private final Random rnd = new Random();

    public ResultScreen(App app) {
        super(Theme.VIOLET, Theme.BLUE, true);
        this.app = app;
        setLayout(new BorderLayout());
        holder.setOpaque(false);
        add(holder, BorderLayout.CENTER);
        new javax.swing.Timer(30, e -> {
            if (!isShowing()) return;
            for (double[] c : confetti) { c[1] += c[3]; c[0] += Math.sin(c[1] / 40.0 + c[5]) * 1.2; c[4] += 0.08; if (c[1] > getHeight() + 20) { c[1] = -20; c[0] = rnd.nextInt(Math.max(1, getWidth())); } }
            repaint();
        }).start();
    }

    public void show(UserStore.User u, Content.Option opt, Content.Mode mode, int level, int stars, int xp, int mistakes, Song song) {
        this.opt = opt; this.mode = mode; this.level = level; this.song = song;
        confetti.clear();
        for (int i = 0; i < 110; i++)
            confetti.add(new double[]{rnd.nextInt(Math.max(1200, getWidth())), -rnd.nextInt(900), 6 + rnd.nextInt(8), 2 + rnd.nextInt(4), rnd.nextDouble() * 6, rnd.nextDouble() * 6, rnd.nextInt(cols.length)});
        holder.removeAll();
        Theme.Card card = new Theme.Card(Theme.px(40));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        Theme.CircleImg pic = new Theme.CircleImg(Theme.image(song != null && !song.cover().isEmpty() ? song.cover() : Theme.randomPictures(1).get(0)), Theme.px(110), stars == 3 ? Theme.YELLOW : Theme.GREEN, false);
        pic.setAlignmentX(0.5f); card.add(pic);
        card.add(Box.createVerticalStrut(Theme.px(8)));
        JLabel t = Theme.label("Lesson complete!", 38, true, Theme.GREEN_T);
        t.setAlignmentX(0.5f); card.add(t);
        JLabel what = Theme.label(song != null ? song.title + "  -  " + Content.LEVELS[level] : opt.title + "  -  " + mode.title + "  -  " + Content.LEVELS[level], 18, true, Theme.VIOLET);
        what.setAlignmentX(0.5f); card.add(Box.createVerticalStrut(Theme.px(8))); card.add(what);
        String msg = stars == 3 ? "Perfect! No mistakes" : (stars == 2 ? "Very good! Almost perfect" : "Good job! Keep practicing");
        JLabel m = Theme.label(msg, 20, false, Theme.GRAY); m.setAlignmentX(0.5f);
        card.add(Box.createVerticalStrut(Theme.px(6))); card.add(m);
        card.add(Box.createVerticalStrut(Theme.px(22)));
        JPanel sp = new JPanel(new FlowLayout(FlowLayout.CENTER, Theme.px(8), 0)); sp.setOpaque(false);
        for (int i = 0; i < 3; i++) sp.add(new JLabel(new Theme.VIcon(Theme.VIcon.Kind.STAR, Theme.px(100), i < stars ? Theme.YELLOW : Theme.GRAY_L)));
        card.add(sp);
        card.add(Box.createVerticalStrut(Theme.px(22)));

        JPanel stats = new JPanel(new FlowLayout(FlowLayout.CENTER, Theme.px(40), 0)); stats.setOpaque(false);
        stats.add(stat(new Theme.VIcon(Theme.VIcon.Kind.BOLT, Theme.px(34), Theme.YELLOW_D), "+" + xp + " XP", Theme.YELLOW_D));
        stats.add(stat(new Theme.VIcon(Theme.VIcon.Kind.CROSS, Theme.px(30), Theme.RED), mistakes + (mistakes == 1 ? " mistake" : " mistakes"), Theme.RED_D));
        stats.add(stat(new Theme.VIcon(Theme.VIcon.Kind.FLAME, Theme.px(34), Theme.ORANGE, Theme.YELLOW), u.currentStreak() + " day(s)", Theme.ORANGE_D));
        card.add(stats);
        card.add(Box.createVerticalStrut(Theme.px(30)));

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.CENTER, Theme.px(20), 0)); btns.setOpaque(false);
        Theme.Btn again = new Theme.Btn("TRY AGAIN", Color.WHITE, Theme.GRAY_D, Theme.BLUE_D); again.outline = true; again.setFont(Theme.font(20, true));
        again.addActionListener(e -> app.startLesson(opt, mode, level, song));
        Theme.Btn go = new Theme.Btn("CONTINUE", Theme.GREEN, Theme.GREEN_D, Color.WHITE); go.setFont(Theme.font(20, true));
        go.setPreferredSize(new Dimension(Theme.px(260), go.getPreferredSize().height + Theme.px(6)));
        go.addActionListener(e -> app.openOption(opt, mode));
        btns.add(again); btns.add(go);
        card.add(btns);
        holder.add(card);
        holder.revalidate();
    }

    private JPanel stat(Icon icon, String text, Color c) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, Theme.px(8), 0)); p.setOpaque(false);
        p.add(new JLabel(icon)); p.add(Theme.label(text, 22, true, c));
        return p;
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = Theme.aa(g);
        for (double[] c : confetti) {
            g2.setColor(cols[(int) c[6]]);
            g2.rotate(c[4], c[0], c[1]);
            g2.fillRoundRect((int) c[0], (int) c[1], (int) c[2], (int) (c[2] * 0.6), 3, 3);
            g2.rotate(-c[4], c[0], c[1]);
        }
        g2.dispose();
    }
}
