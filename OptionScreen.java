import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/** After choosing a main option: pick the practice (writing, pronunciation, listening...) and the level (basic, medium, advanced). */
public class OptionScreen extends JPanel {
    private static final Color[] LV_FACE = {Theme.GREEN, Theme.BLUE, Theme.PURPLE};
    private static final Color[] LV_EDGE = {Theme.GREEN_D, Theme.BLUE_D, Theme.PURPLE_D};

    private final App app;
    private UserStore.User user;
    private Content.Option opt;
    private Content.Mode mode;

    public OptionScreen(App app) {
        this.app = app;
        setLayout(new BorderLayout());
        setBackground(Theme.BG);
    }

    public void show(UserStore.User u, Content.Option o, Content.Mode preferred) {
        user = u; opt = o;
        mode = o.modes[0];
        if (preferred != null) for (Content.Mode m : o.modes) if (m == preferred) mode = m;
        rebuild();
    }

    private void rebuild() {
        removeAll();

        // --- top bar ---
        JPanel top = new JPanel(new BorderLayout(Theme.px(20), 0)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Color.WHITE); g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(Theme.GRAY_L); g.fillRect(0, getHeight() - Theme.px(3), getWidth(), Theme.px(3));
            }
        };
        top.setBorder(new EmptyBorder(Theme.px(12), Theme.px(28), Theme.px(15), Theme.px(28)));
        Theme.Btn back = new Theme.Btn("BACK", Color.WHITE, Theme.GRAY_D, Theme.GRAY);
        back.outline = true; back.setFont(Theme.font(16, true));
        back.addActionListener(e -> app.goHome());
        top.add(back, BorderLayout.WEST);
        JPanel mid = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.px(14), 0));
        mid.setOpaque(false);
        mid.add(new Theme.CircleImg(Theme.image(opt.pic), Theme.px(56), Theme.GREEN, false));
        mid.add(Theme.label(opt.title, 30, true, Theme.INK));
        top.add(mid, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        // --- body ---
        JPanel body = new Theme.ScrollPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(Theme.px(26), Theme.px(60), Theme.px(20), Theme.px(60)));

        if (opt == Content.Option.SONGS) buildSongs(body); else {
        JLabel h1 = Theme.label("1. Choose a practice", 24, true, Theme.INK);
        h1.setAlignmentX(0f); body.add(h1);
        body.add(Box.createVerticalStrut(Theme.px(12)));
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        chips.setOpaque(false); chips.setAlignmentX(0f);
        for (Content.Mode m : opt.modes) {
            boolean sel = m == mode;
            Theme.Btn b = new Theme.Btn(m.title, sel ? Theme.BLUE : Color.WHITE, sel ? Theme.BLUE_D : Theme.GRAY_D, sel ? Color.WHITE : Theme.INK);
            b.outline = !sel;
            b.setFont(Theme.font(19, true));
            b.addActionListener(e -> { mode = m; rebuild(); });
            chips.add(b);
            chips.add(Box.createHorizontalStrut(Theme.px(14)));
        }
        chips.setMaximumSize(new Dimension(Integer.MAX_VALUE, chips.getPreferredSize().height));
        body.add(chips);
        body.add(Box.createVerticalStrut(Theme.px(8)));
        JLabel desc = Theme.label(mode.desc, 17, false, Theme.GRAY);
        desc.setAlignmentX(0f); body.add(desc);

        body.add(Box.createVerticalStrut(Theme.px(28)));
        JLabel h2 = Theme.label("2. Choose a level", 24, true, Theme.INK);
        h2.setAlignmentX(0f); body.add(h2);
        body.add(Box.createVerticalStrut(Theme.px(14)));
        JPanel row = new JPanel(new GridLayout(1, 3, Theme.px(22), 0));
        row.setOpaque(false); row.setAlignmentX(0f);
        for (int lv = 0; lv < 3; lv++) row.add(levelCard(lv));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        body.add(row);
        }
        body.add(Box.createVerticalGlue());

        JScrollPane sp = new JScrollPane(body);
        sp.setBorder(null); sp.setOpaque(false); sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(Theme.px(24));
        add(sp, BorderLayout.CENTER);
        revalidate(); repaint();
    }

    // ---------- Songs: pick a song inside each level ----------
    private void buildSongs(JPanel body) {
        JLabel h = Theme.label("Choose a song", 24, true, Theme.INK);
        h.setAlignmentX(0f); body.add(h);
        body.add(Box.createVerticalStrut(Theme.px(6)));
        JLabel d = Theme.label("Listen to each line, sing it into the microphone, and at the end sing the whole song.", 17, false, Theme.GRAY);
        d.setAlignmentX(0f); body.add(d);
        for (int lv = 0; lv < 3; lv++) {
            body.add(Box.createVerticalStrut(Theme.px(18)));
            JLabel name = Theme.label(Content.LEVELS[lv], 24, true, LV_FACE[lv]);
            name.setAlignmentX(0f); body.add(name);
            body.add(Box.createVerticalStrut(Theme.px(8)));
            List<Song> list = Song.ofLevel(lv);
            JPanel row = new JPanel(new GridLayout(0, 4, Theme.px(18), Theme.px(18)));
            row.setOpaque(false); row.setAlignmentX(0f);
            for (Song s : list) row.add(songCard(s, lv));
            for (int k = list.size(); k == 0 || k % 4 != 0; k++) row.add(new JPanel() {{ setOpaque(false); }});
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
            body.add(row);
        }
        body.add(Box.createVerticalStrut(Theme.px(18)));
        JLabel where = Theme.label("<html><div style='width:" + Theme.px(900) + "px'>Project folder: " + Theme.root().toString().replace("&", "&amp;")
                + "<br>Songs are read from  song/  and  content/songs/ ,  recordings from  audio/  (WAV files).</div></html>", 13, false, Theme.GRAY);
        where.setAlignmentX(0f);
        body.add(where);
    }

    private void openSync(Song s) {
        new SyncDialog(this, s, this::rebuild).setVisible(true);
    }

    private JPanel songCard(Song s, int lv) {
        Theme.Card card = new Theme.Card(Theme.px(14));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        if (!s.cover().isEmpty()) {
            Theme.CircleImg cov = new Theme.CircleImg(Theme.image(s.cover()), Theme.px(84), LV_FACE[lv], false);
            cov.setAlignmentX(0.5f); card.add(cov);
            card.add(Box.createVerticalStrut(Theme.px(6)));
        }
        JLabel title = Theme.label("<html><div style='text-align:center;width:" + Theme.px(210) + "px'>" + s.title.replace("&", "&amp;") + "</div></html>", 18, true, Theme.INK);
        title.setAlignmentX(0.5f); card.add(title);
        JLabel art = Theme.label(s.artist.isEmpty() ? " " : s.artist, 13, false, Theme.GRAY);
        art.setAlignmentX(0.5f); card.add(art);
        card.add(Box.createVerticalStrut(Theme.px(6)));
        JLabel src = Theme.label(s.playable() ? s.lines.size() + " lines  |  " + s.sourceLabel() : s.sourceLabel(), 13, true, s.playable() ? Theme.BLUE_D : Theme.ORANGE_D);
        src.setAlignmentX(0.5f); card.add(src);
        card.add(Box.createVerticalStrut(Theme.px(8)));
        int st = user.progress.getOrDefault("songs.say." + s.id, 0);
        Theme.Stars stars = new Theme.Stars(st, Theme.px(28)); stars.setAlignmentX(0.5f); card.add(stars);
        card.add(Box.createVerticalStrut(Theme.px(10)));
        Theme.Btn b = new Theme.Btn(!s.playable() ? "ADD LYRICS" : (st > 0 ? "PLAY AGAIN" : "START"), LV_FACE[lv], LV_EDGE[lv], Color.WHITE);
        b.setFont(Theme.font(16, true));
        b.setEnabled(s.playable());
        if (!s.playable()) b.setToolTipText("Write the lyrics in content/songs/" + s.id + ".txt (see README.txt)");
        b.setAlignmentX(0.5f);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, b.getPreferredSize().height));
        b.addActionListener(e -> {
            if (s.audioFile() != null && !s.timed()) {
                Object[] choices = {"SYNC NOW", "PLAY ANYWAY", "CANCEL"};
                int r = JOptionPane.showOptionDialog(this,
                        "This song has a recording, but its lines are not synced with it yet.\nWithout SYNC the computer voice is used (it sounds robotic).",
                        "Sync needed", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, choices, choices[0]);
                if (r == 0) { openSync(s); return; }
                if (r != 1) return;
            }
            app.startLesson(opt, Content.Mode.SAY, lv, s);
        });
        card.add(b);
        if (s.playable() && s.audioFile() != null) {
            card.add(Box.createVerticalStrut(Theme.px(8)));
            Theme.Btn sync = new Theme.Btn(s.timed() ? "RE-SYNC" : "SYNC WITH RECORDING", Color.WHITE, Theme.GRAY_D, Theme.GRAY);
            sync.outline = true;
            sync.setFont(Theme.font(13, true));
            sync.setAlignmentX(0.5f);
            sync.setMaximumSize(new Dimension(Integer.MAX_VALUE, sync.getPreferredSize().height));
            sync.addActionListener(e -> openSync(s));
            card.add(sync);
        }
        return card;
    }

    private JPanel levelCard(int lv) {
        int n = Content.count(opt, lv);
        Theme.Card card = new Theme.Card(Theme.px(20));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        // a picture taken from the exercises of this level (always the same one for the same option and level)
        java.util.List<String> withPic = new java.util.ArrayList<>();
        for (Content.Item it : Content.items(opt, lv)) if (!it.image.isEmpty()) withPic.add(it.image);
        String pic = withPic.isEmpty() ? opt.pic : withPic.get(new java.util.Random(opt.id.hashCode() * 31L + lv).nextInt(withPic.size()));
        Theme.CircleImg face = new Theme.CircleImg(Theme.image(pic), Theme.px(84), LV_FACE[lv], false);
        face.setAlignmentX(0.5f); card.add(face);
        card.add(Box.createVerticalStrut(Theme.px(8)));
        JLabel name = Theme.label(Content.LEVELS[lv], 30, true, LV_FACE[lv]);
        name.setAlignmentX(0.5f); card.add(name);
        if (!opt.topic(lv).isEmpty()) {
            JLabel topic = Theme.label(opt.topic(lv), 19, true, Theme.INK);
            topic.setAlignmentX(0.5f); card.add(topic);
        }
        card.add(Box.createVerticalStrut(Theme.px(6)));
        int shown = opt.ordered() ? n : Math.min(n, Content.MAX_PER_LESSON);
        JLabel cnt = Theme.label(n == 0 ? "No exercises yet" : shown + (shown == 1 ? " exercise" : " exercises"), 16, false, Theme.GRAY);
        cnt.setAlignmentX(0.5f); card.add(cnt);
        card.add(Box.createVerticalStrut(Theme.px(14)));
        Theme.Stars stars = new Theme.Stars(user.stars(opt, mode, lv), Theme.px(38));
        stars.setAlignmentX(0.5f); card.add(stars);
        card.add(Box.createVerticalStrut(Theme.px(18)));
        boolean done = user.stars(opt, mode, lv) > 0;
        Theme.Btn b = new Theme.Btn(n == 0 ? "COMING SOON" : (done ? "PLAY AGAIN" : "START"), LV_FACE[lv], LV_EDGE[lv], Color.WHITE);
        b.setFont(Theme.font(18, true));
        b.setEnabled(n > 0);
        b.setAlignmentX(0.5f);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, b.getPreferredSize().height));
        final int level = lv;
        b.addActionListener(e -> app.startLesson(opt, mode, level, null));
        card.add(b);
        return card;
    }
}
