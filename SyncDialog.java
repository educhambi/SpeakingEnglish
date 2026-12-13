import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * SYNC tool: the recording plays and you press SPACE at the moment each line starts (and where each stanza ends).
 * The times are saved in the song file, so the app can later play every line and every stanza from the recording.
 */
public class SyncDialog extends JDialog {
    /** People press the key a little after the singer starts: this is subtracted from every tap (seconds). */
    private static final double TAP_DELAY = 0.15;

    private final Song song;
    private final File audio;
    private final int n;
    private final double[] starts, ends;
    private final List<int[]> events = new ArrayList<>();      // {line, 0 = starts / 1 = stanza ends}
    private int step = 0;
    private boolean playing;

    private final DefaultListModel<String> model = new DefaultListModel<>();
    private final JList<String> list = new JList<>(model);
    private final JLabel prompt = Theme.label(" ", 18, true, Theme.INK);
    private final JLabel current = Theme.label(" ", 26, true, Theme.GREEN_T);
    private final JLabel clock = Theme.label("0:00.0", 20, true, Theme.GRAY);
    private Theme.Btn playBtn, tapBtn, undoBtn, saveBtn;

    public SyncDialog(Component parent, Song song, Runnable onSaved) {
        super(SwingUtilities.getWindowAncestor(parent), "Sync: " + song.title, ModalityType.APPLICATION_MODAL);
        this.song = song;
        this.audio = song.audioFile();
        this.n = song.lines.size();
        starts = new double[n]; ends = new double[n];
        java.util.Arrays.fill(starts, -1); java.util.Arrays.fill(ends, -1);
        for (int i = 0; i < n; i++) {
            events.add(new int[]{i, 0});
            if (i == n - 1 || song.lines.get(i + 1).stanza != song.lines.get(i).stanza) events.add(new int[]{i, 1});
        }

        JPanel root = new JPanel(new BorderLayout(0, Theme.px(12)));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(Theme.px(18), Theme.px(24), Theme.px(18), Theme.px(24)));
        setContentPane(root);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel how = Theme.label("<html><div style='width:" + Theme.px(640) + "px'>1) Press PLAY.  2) Press the SPACE bar (or TAP) at the exact moment each line "
                + "STARTS, and again where each stanza ENDS.  3) BACKSPACE undoes the last tap.  4) Click a line to check it, then SAVE.</div></html>", 15, false, Theme.GRAY);
        how.setAlignmentX(0f); prompt.setAlignmentX(0f); current.setAlignmentX(0f); clock.setAlignmentX(0f);
        top.add(how); top.add(Box.createVerticalStrut(Theme.px(10)));
        top.add(clock); top.add(prompt); top.add(current);
        root.add(top, BorderLayout.NORTH);

        list.setFont(Theme.font(15, false));
        list.setFocusable(false);
        list.setFixedCellHeight(Theme.px(26));
        list.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { previewLine(list.locationToIndex(e.getPoint())); }
        });
        JScrollPane sp = new JScrollPane(list);
        sp.setPreferredSize(new Dimension(Theme.px(700), Theme.px(300)));
        root.add(sp, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.px(12), 0));
        btns.setOpaque(false);
        playBtn = btn("PLAY", Theme.BLUE, Theme.BLUE_D, e -> togglePlay());
        tapBtn = btn("TAP (SPACE)", Theme.GREEN, Theme.GREEN_D, e -> tap());
        undoBtn = btn("UNDO", Color.WHITE, Theme.GRAY_D, e -> undo());
        undoBtn.outline = true;
        saveBtn = btn("SAVE", Theme.ORANGE, Theme.ORANGE_D, e -> save(onSaved));
        Theme.Btn close = btn("CLOSE", Color.WHITE, Theme.GRAY_D, e -> dispose());
        close.outline = true;
        for (Theme.Btn b : new Theme.Btn[]{playBtn, tapBtn, undoBtn, saveBtn, close}) btns.add(b);
        root.add(btns, BorderLayout.SOUTH);

        JRootPane rp = getRootPane();
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "tap");
        rp.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0), "undo");
        rp.getActionMap().put("tap", new AbstractAction() { public void actionPerformed(java.awt.event.ActionEvent e) { tap(); } });
        rp.getActionMap().put("undo", new AbstractAction() { public void actionPerformed(java.awt.event.ActionEvent e) { undo(); } });

        new javax.swing.Timer(100, e -> {
            double p = SongPlayer.position();
            clock.setText(p < 0 ? "0:00.0" : String.format(Locale.ROOT, "%d:%04.1f", (int) (p / 60), p % 60));
            if (playing && !SongPlayer.isPlaying()) { playing = false; playBtn.setText("PLAY"); }
        }).start();

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent e) { SongPlayer.stop(); }
        });
        refresh();
        pack();
        setLocationRelativeTo(parent);
    }

    private Theme.Btn btn(String text, Color face, Color edge, java.awt.event.ActionListener a) {
        Theme.Btn b = new Theme.Btn(text, face, edge, face.equals(Color.WHITE) ? Theme.GRAY : Color.WHITE);
        b.setFont(Theme.font(16, true));
        b.setFocusable(false);
        b.addActionListener(a);
        return b;
    }

    private static String fmt(double t) { return t < 0 ? "  --  " : String.format(Locale.ROOT, "%d:%05.2f", (int) (t / 60), t % 60); }

    private void refresh() {
        int sel = step < events.size() ? events.get(step)[0] : -1;
        model.clear();
        for (int i = 0; i < n; i++) {
            boolean stanzaStart = i > 0 && song.lines.get(i).stanza != song.lines.get(i - 1).stanza;
            model.addElement((i == sel ? ">> " : "     ") + fmt(starts[i]) + "   " + song.lines.get(i).text + (stanzaStart ? "      (new stanza)" : ""));
        }
        if (sel >= 0) { list.ensureIndexIsVisible(Math.min(n - 1, sel + 2)); }
        boolean done = step >= events.size();
        if (done) { prompt.setText("All lines are marked. Click a line to check it, then press SAVE."); current.setText(" "); }
        else {
            int[] ev = events.get(step);
            prompt.setText(ev[1] == 0 ? "Press SPACE when this line STARTS (" + (ev[0] + 1) + " of " + n + "):" : "Press SPACE when this stanza ENDS:");
            current.setText("<html><div style='width:" + Theme.px(640) + "px'>" + song.lines.get(ev[0]).text.replace("&", "&amp;") + "</div></html>");
        }
        saveBtn.setEnabled(done);
        undoBtn.setEnabled(step > 0);
    }

    private void togglePlay() {
        if (audio == null) { JOptionPane.showMessageDialog(this, "The recording was not found in the audio folder."); return; }
        if (playing) { SongPlayer.stop(); playing = false; playBtn.setText("PLAY"); return; }
        if (!SongPlayer.playFrom(audio, 0)) { JOptionPane.showMessageDialog(this, SongPlayer.problem().isEmpty() ? "The recording could not be played (use a WAV file)." : SongPlayer.problem()); return; }
        playing = true; playBtn.setText("STOP");
    }

    private void tap() {
        if (!playing || step >= events.size()) return;
        double t = Math.max(0, SongPlayer.position() - TAP_DELAY);
        int[] ev = events.get(step);
        if (ev[1] == 0) starts[ev[0]] = t; else ends[ev[0]] = t;
        step++;
        if (step >= events.size()) { SongPlayer.stop(); playing = false; playBtn.setText("PLAY"); }
        refresh();
    }

    private void undo() {
        if (step == 0) return;
        step--;
        int[] ev = events.get(step);
        if (ev[1] == 0) starts[ev[0]] = -1; else ends[ev[0]] = -1;
        refresh();
    }

    private double endOfLine(int i) {
        if (ends[i] > starts[i]) return ends[i];
        return i + 1 < n && starts[i + 1] > starts[i] ? starts[i + 1] : starts[i] + 5;
    }

    private void previewLine(int i) {
        if (i < 0 || i >= n || starts[i] < 0 || audio == null) return;
        playing = false; playBtn.setText("PLAY");
        SongPlayer.preview(audio, starts[i], endOfLine(i));
    }

    private void save(Runnable onSaved) {
        double[] en = new double[n];
        for (int i = 0; i < n; i++) en[i] = endOfLine(i);
        try {
            song.saveTiming(starts, en, audio.getName());
            JOptionPane.showMessageDialog(this, "Saved! The song now plays every line from the recording.");
            dispose();
            if (onSaved != null) onSaved.run();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not save the file: " + ex.getMessage());
        }
    }
}
