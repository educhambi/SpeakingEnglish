import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * One lesson = one main option + one practice + one level. Four kinds of practice:
 *  RECOGNIZE (flashcards): look at the picture / clue and pick the right word.
 *  WRITING:   see the cue and type the answer (then the answer is spoken).
 *  PRONUNCIATION: hear it, then say it into the microphone until it is pronounced well.
 *  LISTENING: hear it and type what you heard.
 * In every exercise the student can press SKIP: the exercise goes to the end of the lesson.
 */
public class LessonScreen extends JPanel {
    /**
     * How much of what the student says must look like the target (0..1, see SpeechMatch) to accept the pronunciation.
     * 0.60 = lenient: a word that sounds alike counts, and 2 of 3 words are enough. Lower = more permissive, higher = stricter.
     */
    private static final double MIN_MATCH = 0.60;
    /** After this many silent listening windows, the app waits for the user to press SPEAK. */
    private static final int MAX_SILENCES = 3;
    /** Singing is harder to recognize than speaking, so songs accept a lower match. */
    private static final double SONG_MIN_MATCH = 0.50;

    private final App app;
    private Content.Option opt = Content.Option.FLASH;
    private Content.Mode mode = Content.Mode.WRITE;
    private int level, idx, total, mistakes, skips, xpGain, wrongThisQ, token, silences;
    private List<Content.Item> queue = new ArrayList<>();
    private Content.Item cur;
    private Song song;             // Songs option only
    private Theme.Btn playSongBtn;
    private JLabel finalNote, finalTitle;
    private int playFrom, playTo;
    private String target = "";     // the text that is typed / heard / said in this exercise
    private boolean solved;         // the exercise is finished: NEXT is allowed

    private final Stage stage = new Stage();
    private final Theme.Bar bar = new Theme.Bar(Theme.GREEN);
    private final JLabel levelLbl = Theme.label("", 17, true, Theme.GRAY);
    private final JLabel xpLbl = Theme.label("", 18, true, Theme.YELLOW_D);
    private final Feedback fb = new Feedback();
    private final CardLayout rightCards = new CardLayout();
    private final JPanel right = new JPanel(rightCards);

    // pick
    private final Theme.Btn[] opts = new Theme.Btn[4];
    private final boolean[] dead = new boolean[4];
    // type (writing + listening)
    private Theme.Field field;
    private Theme.Btn checkBtn, replayBtn;
    private JLabel typeTitle, typeSub, hintLbl;
    // say (pronunciation)
    private JLabel sayTitle, sayWord, statusLbl;
    private Theme.Btn listenAgain, speakBtn, micSkip;
    private final MicDot mic = new MicDot();

    public LessonScreen(App app) {
        this.app = app;
        setLayout(new BorderLayout());
        setBackground(Theme.BG);

        // --- top bar ---
        JPanel top = new JPanel(new BorderLayout(Theme.px(24), 0));
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(Theme.px(20), Theme.px(40), Theme.px(8), Theme.px(40)));
        Theme.Btn close = new Theme.Btn("", Color.WHITE, Theme.GRAY_D, Theme.GRAY);
        close.outline = true;
        close.setIcon(new Theme.VIcon(Theme.VIcon.Kind.CROSS, Theme.px(22), Theme.GRAY));
        close.setPreferredSize(new Dimension(Theme.px(60), Theme.px(56)));
        close.addActionListener(e -> {
            int r = JOptionPane.showConfirmDialog(this, "Leave the lesson? You will lose your progress in this lesson.",
                    "Speaking English", JOptionPane.YES_NO_OPTION);
            if (r == JOptionPane.YES_OPTION) { stopAudio(); app.openOption(opt, mode); }
        });
        top.add(close, BorderLayout.WEST);
        JPanel barWrap = new JPanel(new GridBagLayout());
        barWrap.setOpaque(false);
        bar.setPreferredSize(new Dimension(10, Theme.px(22)));
        GridBagConstraints gc = new GridBagConstraints();
        gc.fill = GridBagConstraints.HORIZONTAL; gc.weightx = 1;
        barWrap.add(bar, gc);
        top.add(barWrap, BorderLayout.CENTER);
        JPanel east = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.px(16), Theme.px(10)));
        east.setOpaque(false);
        east.add(levelLbl);
        east.add(new JLabel(new Theme.VIcon(Theme.VIcon.Kind.BOLT, Theme.px(26), Theme.YELLOW_D)));
        east.add(xpLbl);
        top.add(east, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // --- center: stage (picture / clue / sound) + exercise ---
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.setBorder(new EmptyBorder(Theme.px(10), Theme.px(50), Theme.px(10), Theme.px(50)));
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = 0; g.fill = GridBagConstraints.BOTH; g.weighty = 1;
        g.gridx = 0; g.weightx = 0.5; g.insets = new Insets(0, 0, 0, Theme.px(40));
        stage.setPreferredSize(new Dimension(Theme.px(560), Theme.px(560)));
        stage.setMinimumSize(new Dimension(Theme.px(240), Theme.px(240)));
        center.add(stage, g);
        right.setOpaque(false);
        right.add(pickPanel(), "pick");
        right.add(typePanel(), "type");
        right.add(sayPanel(), "say");
        right.add(finalPanel(), "final");
        g.gridx = 1; g.weightx = 0.5; g.insets = new Insets(0, 0, 0, 0);
        center.add(right, g);
        add(center, BorderLayout.CENTER);
        add(fb, BorderLayout.SOUTH);

        // --- keyboard: 1-4 pick, Enter = next ---
        InputMap im = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();
        for (int i = 0; i < 4; i++) {
            final int n = i;
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_1 + i, 0), "opt" + i);
            im.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD1 + i, 0), "opt" + i);
            am.put("opt" + i, new AbstractAction() { public void actionPerformed(java.awt.event.ActionEvent e) { if (mode == Content.Mode.PICK) pick(n); } });
        }
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "next");
        am.put("next", new AbstractAction() { public void actionPerformed(java.awt.event.ActionEvent e) { if (solved) next(); } });
    }

    // ================= Panels =================
    private JPanel pickPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        JPanel box = vbox();
        box.add(left(Theme.label("Which word is it?", 34, true, Theme.INK)));
        box.add(Box.createVerticalStrut(Theme.px(6)));
        box.add(left(Theme.label("Pick the right word", 20, false, Theme.GRAY)));
        box.add(Box.createVerticalStrut(Theme.px(34)));
        JPanel grid = new JPanel(new GridLayout(2, 2, Theme.px(22), Theme.px(10)));
        grid.setOpaque(false);
        for (int i = 0; i < 4; i++) {
            final int n = i;
            Theme.Btn b = new Theme.Btn("", Color.WHITE, Theme.GRAY_D, Theme.INK);
            b.outline = true;
            b.setFont(Theme.font(28, true));
            b.setPreferredSize(new Dimension(Theme.px(240), Theme.px(110)));
            b.addActionListener(e -> pick(n));
            opts[i] = b;
            grid.add(b);
        }
        box.add(left(grid));
        box.add(Box.createVerticalStrut(Theme.px(14)));
        box.add(left(Theme.label("Tip: you can also press the keys 1, 2, 3 and 4", 14, false, Theme.GRAY)));
        p.add(box);
        return p;
    }

    private JPanel typePanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        JPanel box = vbox();
        typeTitle = Theme.label("", 32, true, Theme.INK);
        typeSub = Theme.label("", 20, false, Theme.GRAY);
        box.add(left(typeTitle));
        box.add(Box.createVerticalStrut(Theme.px(6)));
        box.add(left(typeSub));
        box.add(Box.createVerticalStrut(Theme.px(22)));

        JPanel row = new JPanel(new BorderLayout(Theme.px(14), 0));
        row.setOpaque(false);
        field = new Theme.Field("Type here");
        field.setFont(Theme.font(24, true));
        field.setPreferredSize(new Dimension(Theme.px(380), Theme.px(74)));
        field.addActionListener(e -> { if (solved) next(); else checkTyped(); });
        checkBtn = new Theme.Btn("CHECK", Theme.GREEN, Theme.GREEN_D, Color.WHITE);
        checkBtn.setFont(Theme.font(20, true));
        checkBtn.setPreferredSize(new Dimension(Theme.px(150), Theme.px(80)));
        checkBtn.addActionListener(e -> checkTyped());
        row.add(field, BorderLayout.CENTER);
        row.add(checkBtn, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.px(82)));
        box.add(left(row));

        hintLbl = Theme.label(" ", 17, true, Theme.ORANGE_D);
        box.add(Box.createVerticalStrut(Theme.px(8)));
        box.add(left(hintLbl));
        box.add(Box.createVerticalStrut(Theme.px(10)));

        replayBtn = new Theme.Btn("LISTEN AGAIN", Theme.BLUE, Theme.BLUE_D, Color.WHITE);
        replayBtn.setIcon(new Theme.VIcon(Theme.VIcon.Kind.SPEAKER, Theme.px(26), Color.WHITE));
        replayBtn.setFont(Theme.font(17, true));
        replayBtn.addActionListener(e -> Speaker.speak(target, null));
        box.add(left(replayBtn));
        p.add(box);
        return p;
    }

    private JPanel sayPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        JPanel box = vbox();
        sayTitle = Theme.label("Listen and repeat", 32, true, Theme.INK);
        box.add(left(sayTitle));
        box.add(Box.createVerticalStrut(Theme.px(6)));
        box.add(left(Theme.label("Say it out loud when the microphone is red", 20, false, Theme.GRAY)));
        box.add(Box.createVerticalStrut(Theme.px(18)));

        JPanel wordRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        wordRow.setOpaque(false);
        sayWord = Theme.label(" ", 44, true, Theme.GREEN_T);
        wordRow.add(mic);
        wordRow.add(Box.createHorizontalStrut(Theme.px(16)));
        wordRow.add(sayWord);
        box.add(left(wordRow));
        box.add(Box.createVerticalStrut(Theme.px(6)));
        statusLbl = Theme.label(" ", 17, true, Theme.INK);
        box.add(left(statusLbl));
        box.add(Box.createVerticalStrut(Theme.px(12)));

        listenAgain = new Theme.Btn("LISTEN AGAIN", Theme.BLUE, Theme.BLUE_D, Color.WHITE);
        listenAgain.setIcon(new Theme.VIcon(Theme.VIcon.Kind.SPEAKER, Theme.px(26), Color.WHITE));
        listenAgain.setFont(Theme.font(17, true));
        listenAgain.addActionListener(e -> { if (cur != null && !solved) playThenListen(); else if (cur != null) playTarget(null); });
        speakBtn = new Theme.Btn("SPEAK", Theme.ORANGE, Theme.ORANGE_D, Color.WHITE);
        speakBtn.setIcon(new Theme.VIcon(Theme.VIcon.Kind.MIC, Theme.px(26), Color.WHITE));
        speakBtn.setFont(Theme.font(17, true));
        speakBtn.addActionListener(e -> {
            if (cur == null || solved) return;
            token++; silences = 0; Recognizer.cancel();
            status("Starting the microphone...");
            listenNow(token);
        });
        micSkip = new Theme.Btn("CONTINUE WITHOUT MICROPHONE", Color.WHITE, Theme.GRAY_D, Theme.GRAY);
        micSkip.outline = true;
        micSkip.setFont(Theme.font(14, true));
        micSkip.setVisible(false);
        micSkip.addActionListener(e -> { if (!solved) pronounced(true, null); });
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        btnRow.setOpaque(false);
        btnRow.add(listenAgain);
        btnRow.add(Box.createHorizontalStrut(Theme.px(14)));
        btnRow.add(speakBtn);
        box.add(left(btnRow));
        box.add(Box.createVerticalStrut(Theme.px(10)));
        box.add(left(micSkip));
        p.add(box);
        return p;
    }

    private static JPanel vbox() {
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        return box;
    }
    private static <T extends JComponent> T left(T c) { c.setAlignmentX(0f); return c; }
    private static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    // ================= Lesson flow =================
    public void start(Content.Option o, Content.Mode m, int level, Song song) {
        opt = o; mode = m; this.level = level; this.song = song;
        if (o == Content.Option.SONGS && song != null) {
            // one exercise per line of the song (in order) + the final "sing the whole song"
            queue = new ArrayList<>();
            int n = song.lines.size();
            List<int[]> st = song.stanzas();
            for (int si = 0; si < st.size(); si++) {
                int[] r = st.get(si);
                for (int i = r[0]; i <= r[1]; i++) {
                    Song.Line l = song.lines.get(i);
                    Content.Item it = new Content.Item(song.title + " :: line " + (i + 1) + " of " + n, new ArrayList<>(Arrays.asList(l.text)), "");
                    it.line = l; it.stanza = si;
                    queue.add(it);
                }
                if (st.size() > 1) {      // after the lines of a stanza: sing the whole stanza straight through
                    Content.Item step = new Content.Item(song.title, new ArrayList<>(Arrays.asList(song.title)), "");
                    step.stanzaStep = true; step.stanza = si; step.from = r[0]; step.to = r[1];
                    queue.add(step);
                }
            }
            Content.Item fin = new Content.Item(song.title, new ArrayList<>(Arrays.asList(song.title)), "");
            fin.finale = true;
            queue.add(fin);
        } else {
            this.song = null;
            queue = Content.lessonItems(o, level);
        }
        total = queue.size();
        idx = 0; mistakes = 0; skips = 0; xpGain = 0;
        levelLbl.setText(this.song != null ? this.song.title + "  |  " + Content.LEVELS[level] : o.title + "  |  " + Content.LEVELS[level] + "  |  " + m.title);
        xpLbl.setText("0");
        bar.setValue(0);
        rightCards.show(right, m == Content.Mode.PICK ? "pick" : m == Content.Mode.SAY ? "say" : "type");
        if (m == Content.Mode.SAY || m == Content.Mode.LISTEN || m == Content.Mode.WRITE) Speaker.warmUp();
        if (m == Content.Mode.SAY) Recognizer.warmUp();   // the sentence to expect is sent before each listening (listenNow)
        if (this.song != null) SongPlayer.preload(this.song.audioFile());
        if (total == 0 || (this.song != null && this.song.lines.isEmpty())) { app.openOption(o, m); return; }
        loadQuestion();
    }

    private void stopAudio() { token++; Recognizer.cancel(); SongPlayer.stop(); }

    private void loadQuestion() {
        cur = queue.get(idx);
        solved = false; wrongThisQ = 0;
        stopAudio();
        rightCards.show(right, mode == Content.Mode.PICK ? "pick" : mode == Content.Mode.SAY ? "say" : "type");
        if (cur.finale) { loadFinale(); return; }
        if (cur.stanzaStep) { loadStanza(); return; }
        target = (mode == Content.Mode.LISTEN && opt == Content.Option.QA && !cur.asking) ? cur.question() : cur.answer();
        switch (mode) {
            case PICK:   loadPick(); break;
            case WRITE:  loadType(false); break;
            case LISTEN: loadType(true); break;
            default:     loadSay(); break;
        }
    }

    private void showCue() {
        if (!cur.image.isEmpty()) stage.showImage(Theme.image(cur.image), cur.question(), cur.guidance());   // picture + its cue text underneath
        else stage.showText(cur.question(), cur.guidance());
    }

    // ---------- Recognize ----------
    private void loadPick() {
        showCue();
        List<String> choices = new ArrayList<>();
        choices.add(cur.answer());
        List<String> same = new ArrayList<>(), other = new ArrayList<>();
        for (Content.Item it : Content.items(opt, level)) same.add(it.answer());
        for (int l = 0; l < 3; l++) if (l != level) for (Content.Item it : Content.items(opt, l)) other.add(it.answer());
        Collections.shuffle(same); Collections.shuffle(other);
        same.addAll(other);
        for (String a : same) {
            if (choices.size() == 4) break;
            if (choices.contains(a) || Content.similar(a, cur.answer())) continue;
            choices.add(a);
        }
        Collections.shuffle(choices);
        for (int i = 0; i < 4; i++) {
            dead[i] = false;
            opts[i].setVisible(i < choices.size());
            if (i < choices.size()) {
                opts[i].setText(choices.get(i));
                opts[i].setFont(Theme.font(choices.get(i).length() > 10 ? 22 : 28, true));
            }
            opts[i].setEnabled(true);
            opts[i].setColors(Color.WHITE, Theme.GRAY_D, Theme.INK);
        }
        fb.neutral("Tap the correct answer");
    }

    private void pick(int i) {
        if (solved || dead[i] || cur == null || mode != Content.Mode.PICK || !opts[i].isVisible()) return;
        if (opts[i].getText().equals(cur.answer())) {
            solved = true;
            opts[i].setColors(Theme.GREEN, Theme.GREEN_D, Color.WHITE);
            for (int j = 0; j < 4; j++) if (j != i && !dead[j]) opts[j].setColors(new Color(0xF2F2F2), Theme.GRAY_L, new Color(0xB5B5B5));
            earn();
            fb.correct("Correct!", "<html><b>" + esc(cur.answer()) + "</b></html>", 26);
            fb.buttons(true, true, true);
            Speaker.speak(cur.answer(), null);                 // the correct word is spoken right away
        } else {
            dead[i] = true; wrongThisQ++; mistakes++;
            opts[i].setColors(Theme.RED, Theme.RED_D, Color.WHITE);
            fb.wrong("Incorrect", "Try again");
            fb.buttons(false, false, false);
        }
    }

    // ---------- Writing and Listening ----------
    private void loadType(boolean listening) {
        if (listening) {
            // the picture of the word (tap it to hear it again); the big speaker is only used if an exercise has no picture
            if (!cur.image.isEmpty()) stage.showImageClickable(Theme.image(cur.image), () -> Speaker.speak(target, null));
            else stage.showSound(() -> Speaker.speak(target, null));
            typeTitle.setText("What do you hear?");
            typeSub.setText("Listen and type the words you hear");
        } else {
            showCue();
            String[] t = writeTexts();
            typeTitle.setText(t[0]); typeSub.setText(t[1]);
        }
        replayBtn.setVisible(listening);
        field.setText("");
        field.setEditable(true);
        field.setForeground(Theme.INK);
        checkBtn.setEnabled(true);
        hintLbl.setText(" ");
        fb.neutral(listening ? "Listen, type what you hear and press CHECK" : "Type the answer and press CHECK");
        SwingUtilities.invokeLater(() -> field.requestFocusInWindow());
        if (listening) Speaker.speak(target, null);
    }

    private String[] writeTexts() {
        switch (opt) {
            case SENTENCES: return new String[]{"Put the words in order", "Type the complete sentence"};
            case QA:        return cur != null && cur.asking ? new String[]{"Ask the question", "Type the question in English"}
                                                             : new String[]{"Answer the question", "Type your answer in English"};
            case PHRASES:   return new String[]{"How do you say it?", "Type the phrase in English"};
            default:        return new String[]{"What word is this?", "Type the English word"};
        }
    }

    private boolean accepted(String typed) {
        if (mode == Content.Mode.LISTEN) return Content.same(typed, target);
        for (String a : cur.answers) if (Content.same(typed, a)) return true;
        return false;
    }


    private String hint() {
        int totalLetters = countLetters(target);

        if (totalLetters == 0) {
            return "No hint available.";
        }

        int stage = Math.min(10, (wrongThisQ / 2) * 2);

        if (stage >= 10) {
            return "Answer: " + target;
        }

        int revealCount = (int) Math.ceil(totalLetters * stage / 10.0);

        boolean[] revealed = new boolean[target.length()];

        // Collect the positions of the actual letters.
        List<Integer> positions = new ArrayList<>();

        for (int i = 0; i < target.length(); i++) {
            if (Character.isLetter(target.charAt(i))) {
                positions.add(i);
            }
        }

        // Reveal letters distributed throughout the answer.
        if (revealCount == 1) {
            revealed[positions.get(0)] = true;
        } else {
            for (int i = 0; i < revealCount; i++) {
                int position = (int) Math.round(
                i * (positions.size() - 1.0) / (revealCount - 1)
            );
            revealed[positions.get(position)] = true;
            }
        }

        StringBuilder result = new StringBuilder();

        for (int i = 0; i < target.length(); i++) {
            char c = target.charAt(i);

            if (Character.isLetter(c)) {
                result.append(revealed[i] ? c : '_');
            } else {
                // Preserve spaces, apostrophes and punctuation.
                result.append(c);
            }
        }

        return "Hint (" + revealCount + "/" + totalLetters + "): " + result;
    }

    private int countLetters(String text) {
        int count = 0;

        for (int i = 0; i < text.length(); i++) {
            if (Character.isLetter(text.charAt(i))) {
                count++;
            }
        }

        return count;
    }


    private void checkTyped() {
        if (solved || cur == null ||
            (mode != Content.Mode.WRITE && mode != Content.Mode.LISTEN)) {
            return;
        }

        String a = field.getText().trim();

        if (a.isEmpty()) return;

        if (accepted(a)) {
            solved = true;
            field.setText(target);
            field.setEditable(false);
            field.setForeground(Theme.GREEN_T);
            checkBtn.setEnabled(false);
            hintLbl.setText(" ");

            earn();

            fb.correct("Correct!",
                "<html><b>" + esc(target) + "</b></html>", 22);

            fb.buttons(false, true, true);

            if (mode == Content.Mode.WRITE) {
                Speaker.speak(target, null);
            }

        } else {
            wrongThisQ++;
            mistakes++;

            if (wrongThisQ >= 2 && wrongThisQ % 2 == 0) {
                hintLbl.setText(hint());
            }

            fb.wrong("Not quite", "Check it and try again");
            fb.buttons(false, false, false);

            field.selectAll();
            field.requestFocusInWindow();
        }
    }
    // ---------- Pronunciation ----------
    private void loadSay() {
        if (!cur.image.isEmpty()) {
            // the sentence itself is on the right, so sentences only need the picture; questions/situations keep their text under it
            boolean cueText = opt == Content.Option.QA || opt == Content.Option.PHRASES;
            stage.showImage(Theme.image(cur.image), cueText ? cur.question() : "", cueText ? cur.guidance() : "");
        }
        else if (songCover() != null) stage.showImage(songCover(), cur.question(), cur.guidance());   // song line: the cover + "Song title / line 1 of 8"
        else if (opt == Content.Option.SENTENCES) stage.showSound(() -> playTarget(null));
        else stage.showText(cur.question(), cur.guidance());
        int len = target.length();
        sayWord.setFont(Theme.font(len <= 14 ? 48 : len <= 30 ? 34 : 28, true));
        sayWord.setText("<html><div style='width:" + Theme.px(420) + "px'>" + esc(target) + "</div></html>");
        micSkip.setVisible(false);
        mic.set(MicDot.State.IDLE);
        fb.neutral("Listen, then say it out loud");
        playThenListen();
    }

    private void status(String text) { statusLbl.setText("<html><div style='width:" + Theme.px(430) + "px'>" + text + "</div></html>"); }

    /** Plays the sentence; when the sound ends, the microphone opens. */
    private void playThenListen() {
        final int t = ++token;
        Recognizer.cancel();
        silences = 0;
        mic.set(MicDot.State.IDLE);
        status("Listen carefully...");
        listenAgain.setEnabled(false); speakBtn.setEnabled(false);
        playTarget(() -> {
            listenAgain.setEnabled(true); speakBtn.setEnabled(true);
            if (t == token && !solved) {
                if (!Recognizer.isReady() && Recognizer.isSupported()) status("Starting the microphone (the first time can take a few seconds)...");
                listenNow(t);
            }
        });
    }

    private void listenNow(final int t) {
        final boolean[] answered = {false};
        if (!Recognizer.isReady() && Recognizer.isSupported()) status("Starting the microphone... (the first time can take a few seconds)");
        javax.swing.Timer watchdog = new javax.swing.Timer(12000, e -> {
            if (!answered[0] && t == token && !solved) {
                String d = Recognizer.details();
                status("The microphone is not answering." + (d.isEmpty() ? "" : " (" + esc(d) + ")") + " Press SPEAK to try again.");
                mic.set(MicDot.State.BAD);
            }
        });
        watchdog.setRepeats(false); watchdog.start();
        final List<String> accepted = acceptedSpeech();
        Recognizer.setVocabulary(accepted);
        Recognizer.listen(new Recognizer.Listener() {
            @Override public void onListening() {
                answered[0] = true;
                if (t != token || solved) return;
                mic.set(MicDot.State.LISTENING);
                status("Listening... say it now");
            }
            @Override public void onResult(String heard, double conf, List<String> alternates) {
                answered[0] = true;
                if (t != token || solved) return;
                // free dictation wrote down what it heard: accept it when it looks like (or sounds like) the target
                SpeechMatch.Result r = SpeechMatch.best(heard, alternates, accepted);
                if (r.score >= (song != null ? SONG_MIN_MATCH : MIN_MATCH)) { pronounced(false, r); return; }
                wrongThisQ++; mistakes++;
                mic.set(MicDot.State.BAD);
                String said = esc(Content.pretty(heard));
                String msg = r.score >= 0.35 ? "Almost! I heard “" + said + "”. Say it again, a little clearer."
                                             : "I heard “" + said + "”. Try again!";
                status(msg);
                fb.wrong("Not quite", msg);
                fb.buttons(false, true, false);
                javax.swing.Timer retry = new javax.swing.Timer(1200, e -> { if (t == token && !solved) listenNow(t); });
                retry.setRepeats(false); retry.start();
            }
            @Override public void onSilence() {
                answered[0] = true;
                if (t != token || solved) return;
                mic.set(MicDot.State.IDLE);
                if (++silences >= MAX_SILENCES) status("I could not hear you. Press SPEAK and try again.");
                else { status("I did not hear anything. Say it again!"); listenNow(t); }
            }
            @Override public void onUnavailable(String why) {
                answered[0] = true;
                if (t != token || solved) return;
                mic.set(MicDot.State.BAD);
                status(esc(why));
                micSkip.setVisible(true);
            }
        });
    }

    /** What the recognizer is allowed to match in this exercise: every accepted answer (a song line has just its text). */
    private List<String> acceptedSpeech() {
        List<String> l = new ArrayList<>();
        if (song == null && cur != null) l.addAll(cur.answers);
        if (l.isEmpty()) l.add(target);
        return l;
    }

    private void pronounced(boolean noMic, SpeechMatch.Result r) {
        solved = true;
        stopAudio();
        mic.set(noMic ? MicDot.State.IDLE : MicDot.State.OK);
        if (!noMic) {
            // green message: for the student the correct sentence was heard (even if what was said was only similar)
            String said = r != null && !r.target.isEmpty() ? r.target : target;
            status("Perfect! I heard “" + esc(said) + "”. Well done!");
            earn();
            fb.correct("Great pronunciation!", "<html><b>" + esc(target) + "</b></html>", 22);
        } else {
            mistakes++;
            bar.animateTo((idx + 1) / (double) total);
            status("Skipped the speaking part.");
            fb.correct("Skipped", "<html><b>" + esc(target) + "</b></html>", 22);
        }
        micSkip.setVisible(false);
        fb.buttons(false, true, true);
    }

    // ---------- common ----------

    private void earn() {
        int points;

        if (wrongThisQ < 2) {
            points = 10;
        } else if (wrongThisQ < 4) {
            points = 8;
        } else if (wrongThisQ < 6) {
            points = 6;
        } else if (wrongThisQ < 8) {
            points = 4;
        } else if (wrongThisQ < 10) {
            points = 2;
        } else {
            points = 0;
        }

        xpGain += points;

        xpLbl.setText(String.valueOf(xpGain));
        bar.animateTo((idx + 1) / (double) total);
    }


    /** SKIP: the exercise goes to the end of the lesson and will come back later. */
    /** Index just after the exercises that can be exchanged with the current one (songs: the rest of its stanza). */
    private int lineEnd() {
        if (song == null) return queue.size();
        int j = idx + 1;
        while (j < queue.size() && !queue.get(j).finale && !queue.get(j).stanzaStep && queue.get(j).stanza == cur.stanza) j++;
        return j;
    }
    private boolean canSkip() { return !solved && cur != null && !cur.finale && !cur.stanzaStep && lineEnd() - idx > 1; }

    private void skipExercise() {
        if (!canSkip()) return;
        skips++;
        stopAudio();
        int end = lineEnd();
        Content.Item it = queue.remove(idx);
        queue.add(end - 1, it);     // goes to the end of its stanza (or of the lesson)
        loadQuestion();
    }

    // ---------- Songs: play a line / the whole song ----------
    private void playTarget(Runnable done) {
        final Runnable d = done == null ? () -> {} : done;
        if (song != null && cur != null && cur.line != null) SongPlayer.playLine(song, cur.line, d);
        else Speaker.speak(target, d);
    }

    private JPanel finalPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        JPanel box = vbox();
        finalTitle = Theme.label("Now sing the whole song!", 32, true, Theme.INK);
        box.add(left(finalTitle));
        box.add(Box.createVerticalStrut(Theme.px(6)));
        box.add(left(Theme.label("Listen and sing along with the lyrics", 20, false, Theme.GRAY)));
        box.add(Box.createVerticalStrut(Theme.px(24)));
        playSongBtn = new Theme.Btn("PLAY THE SONG", Theme.BLUE, Theme.BLUE_D, Color.WHITE);
        playSongBtn.setIcon(new Theme.VIcon(Theme.VIcon.Kind.SPEAKER, Theme.px(28), Color.WHITE));
        playSongBtn.setFont(Theme.font(20, true));
        playSongBtn.addActionListener(e -> startPlay(playFrom, playTo));
        box.add(left(playSongBtn));
        box.add(Box.createVerticalStrut(Theme.px(14)));
        finalNote = Theme.label(" ", 16, false, Theme.GRAY);
        box.add(left(finalNote));
        p.add(box);
        return p;
    }

    /** The cover of the song being practiced (null if it has none). */
    private BufferedImage songCover() {
        if (song == null) return null;
        String f = song.cover();
        return f.isEmpty() ? null : Theme.image(f);
    }

    private void showLyricsOf(int from, int to) {
        List<String> lyrics = new ArrayList<>();
        for (int i = from; i <= to; i++) lyrics.add(song.lines.get(i).text);
        stage.showLyrics(lyrics, songCover());
    }

    private void loadStanza() {
        rightCards.show(right, "final");
        finalTitle.setText("Now sing the whole stanza!");
        playSongBtn.setText("PLAY THE STANZA");
        showLyricsOf(cur.from, cur.to);
        solved = true;
        earn();
        fb.correct("Well done!", "Sing this stanza along with the recording", 22);
        fb.buttons(false, true, true);
        startPlay(cur.from, cur.to);
    }

    private void loadFinale() {
        rightCards.show(right, "final");
        finalTitle.setText("Now sing the whole song!");
        playSongBtn.setText("PLAY THE SONG");
        showLyricsOf(0, song.lines.size() - 1);
        solved = true;
        earn();
        fb.correct("Great job!", "You practiced every line. Now sing it all!", 22);
        fb.buttons(false, true, true);
        startPlay(0, song.lines.size() - 1);
    }

    /** Plays lines from..to straight through, highlighting the line being sung. */
    private void startPlay(int from, int to) {
        if (song == null) return;
        playFrom = from; playTo = to;
        String note = "Playing: " + song.sourceLabel().toLowerCase();
        String pr = SongPlayer.problem();
        finalNote.setText("<html><div style='width:" + Theme.px(430) + "px'>" + esc(pr.isEmpty() ? note : pr) + "</div></html>");
        final int base = from;
        SongPlayer.playRange(song, from, to, i -> stage.highlight(i - base), () -> stage.highlight(-1));
    }

    private void next() {
        if (!solved) return;
        if (idx + 1 < queue.size()) { idx++; loadQuestion(); }
        else {
            stopAudio();
            int limit = Math.max(2, total / 4);
            int stars = mistakes == 0 ? 3 : (mistakes <= limit ? 2 : 1);
            app.finishLesson(opt, mode, level, stars, xpGain, mistakes, song);
        }
    }

    // ================= Stage: picture, clue card or big speaker =================
    // ================= Bottom answer bar =================
    private class Feedback extends JPanel {
        private Color bg = Color.WHITE;
        private final JLabel icon = new JLabel(), title = Theme.label("", 26, true, Theme.INK), sub = Theme.label("", 20, false, Theme.INK);
        private final Theme.Btn listen, skip, next;

        Feedback() {
            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(Theme.px(20), Theme.px(60), Theme.px(24), Theme.px(60)));
            setPreferredSize(new Dimension(10, Theme.px(150)));

            JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.px(18), 0));
            left.setOpaque(false);
            JPanel texts = new JPanel(); texts.setOpaque(false); texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
            texts.add(title); texts.add(Box.createVerticalStrut(Theme.px(4))); texts.add(sub);
            left.add(icon); left.add(texts);
            add(left, BorderLayout.WEST);

            listen = new Theme.Btn("LISTEN", Theme.BLUE, Theme.BLUE_D, Color.WHITE);
            listen.setIcon(new Theme.VIcon(Theme.VIcon.Kind.SPEAKER, Theme.px(30), Color.WHITE));
            listen.setFont(Theme.font(19, true));
            listen.addActionListener(e -> {
                if (cur == null) return;
                listen.setEnabled(false);
                Speaker.speak(cur.answer(), () -> listen.setEnabled(true));
            });
            skip = new Theme.Btn("SKIP FOR NOW", Color.WHITE, Theme.GRAY_D, Theme.GRAY);
            skip.outline = true;
            skip.setFont(Theme.font(17, true));
            skip.setToolTipText("Send this exercise to the end and come back to it later");
            skip.addActionListener(e -> skipExercise());
            next = new Theme.Btn("NEXT", Theme.GREEN, Theme.GREEN_D, Color.WHITE);
            next.setFont(Theme.font(21, true));
            next.setPreferredSize(new Dimension(Theme.px(220), next.getPreferredSize().height + Theme.px(6)));
            next.addActionListener(e -> next());
            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.px(14), 0));
            right.setOpaque(false);
            right.add(listen); right.add(skip); right.add(next);
            add(right, BorderLayout.EAST);
            neutral("");
        }

        private void updateSkip() { skip.setVisible(canSkip()); }

        void buttons(boolean listenVisible, boolean nextVisible, boolean nextEnabled) {
            listen.setVisible(listenVisible);
            next.setVisible(nextVisible);
            next.setEnabled(nextEnabled);
            next.setText(idx + 1 == queue.size() ? "FINISH" : "NEXT");
            updateSkip();
            repaint();
        }
        void neutral(String hint) {
            bg = Color.WHITE;
            icon.setIcon(null); title.setText(" "); title.setForeground(Theme.INK);
            sub.setFont(Theme.font(20, false));
            sub.setText(hint); sub.setForeground(Theme.GRAY);
            listen.setVisible(false); next.setVisible(false);
            updateSkip();
            repaint();
        }
        void correct(String t, String s, int subSize) {
            bg = Theme.GREEN_L;
            icon.setIcon(new Theme.VIcon(Theme.VIcon.Kind.CHECK, Theme.px(54), Theme.GREEN));
            title.setText(t); title.setForeground(Theme.GREEN_T);
            sub.setFont(Theme.font(subSize, false));
            sub.setText(s); sub.setForeground(Theme.GREEN_T);
            updateSkip();
            repaint();
        }
        void wrong(String t, String s) {
            bg = Theme.RED_L;
            icon.setIcon(new Theme.VIcon(Theme.VIcon.Kind.CROSS, Theme.px(46), Theme.RED_D));
            title.setText(t); title.setForeground(Theme.RED_D);
            sub.setFont(Theme.font(20, false));
            sub.setText("<html>" + s + "</html>"); sub.setForeground(Theme.RED_D);
            updateSkip();
            repaint();
        }
        @Override protected void paintComponent(Graphics g) {
            g.setColor(bg); g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(Theme.GRAY_L); g.fillRect(0, 0, getWidth(), Theme.px(3));
        }
    }
}
