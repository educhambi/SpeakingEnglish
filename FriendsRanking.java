import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * "Friends Ranking" card of the home screen: the top players by XP and a "See more" link that opens the whole table.
 * (Where the data comes from: see Leaderboard.)
 */
class FriendsRanking extends Theme.Card {
    private static final int ROWS = 5;
    private final UserStore store;
    private final UserStore.User me;
    private final JLabel[][] cell = new JLabel[ROWS][3];     // rank, name, xp
    private final JLabel status;
    private Leaderboard.Board board;
    private RankingDialog dialog;

    FriendsRanking(UserStore store, UserStore.User me) {
        super(Theme.px(18));
        this.store = store; this.me = me;
        setLayout(new BorderLayout(0, Theme.px(8)));

        add(Theme.label("Friends Ranking", 21, true, Theme.INK), BorderLayout.NORTH);

        JPanel rows = new JPanel(new GridLayout(ROWS, 1, 0, Theme.px(2)));
        rows.setOpaque(false);
        for (int i = 0; i < ROWS; i++) {
            JPanel r = new JPanel(new BorderLayout(Theme.px(12), 0));
            r.setOpaque(false);
            cell[i][0] = Theme.label(" ", 16, true, Theme.GRAY);
            cell[i][1] = Theme.label(" ", 16, false, Theme.INK);
            cell[i][2] = Theme.label(" ", 16, true, Theme.YELLOW_D);
            cell[i][0].setPreferredSize(new Dimension(Theme.px(34), 10));
            r.add(cell[i][0], BorderLayout.WEST); r.add(cell[i][1], BorderLayout.CENTER); r.add(cell[i][2], BorderLayout.EAST);
            rows.add(r);
        }
        add(rows, BorderLayout.CENTER);
        status = Theme.label("Loading...", 12, false, Theme.GRAY);
        JLabel more = Theme.label("See more", 15, true, Theme.BLUE_D);
        more.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        more.addMouseListener(new MouseAdapter() { @Override public void mouseClicked(MouseEvent e) { openDialog(); } });
        JPanel foot = new JPanel(new BorderLayout());
        foot.setOpaque(false);
        foot.add(status, BorderLayout.WEST);
        foot.add(more, BorderLayout.EAST);
        add(foot, BorderLayout.SOUTH);

        Leaderboard.refresh(store, me, this::show);
    }

    private void show(Leaderboard.Board b) {
        board = b;
        for (int i = 0; i < ROWS; i++) {
            boolean has = i < b.entries.size();
            Leaderboard.Entry e = has ? b.entries.get(i) : null;
            cell[i][0].setText(has ? "#" + (i + 1) : " ");
            cell[i][1].setText(has ? e.name : " ");
            cell[i][2].setText(has ? e.xp + " XP" : " ");
            Color c = has && e.me ? Theme.VIOLET : Theme.INK;
            cell[i][1].setForeground(c);
            cell[i][1].setFont(Theme.font(16, has && e.me));
        }
        status.setText("Local ranking");
        status.setToolTipText(b.note);
        if (dialog != null && dialog.isShowing()) dialog.show(b);
    }

    private void openDialog() {
        if (dialog == null) dialog = new RankingDialog(SwingUtilities.getWindowAncestor(this), store, me);
        if (board != null) dialog.show(board);
        dialog.setLocationRelativeTo(SwingUtilities.getWindowAncestor(this));
        dialog.setVisible(true);
    }

    private static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    /** The whole table (all players), with a refresh button. */
    static class RankingDialog extends JDialog {
        private final DefaultTableModel model = new DefaultTableModel(new Object[]{"#", "Player", "XP", "Stars"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        private final JTable table = new JTable(model);
        private final JLabel note = Theme.label(" ", 13, false, Theme.GRAY);
        private final UserStore store; private final UserStore.User me;
        private boolean[] mine = new boolean[0];

        RankingDialog(Window owner, UserStore store, UserStore.User me) {
            super(owner, "Friends Ranking", ModalityType.MODELESS);
            this.store = store; this.me = me;
            JPanel root = new JPanel(new BorderLayout(0, Theme.px(10)));
            root.setBackground(Theme.BG);
            root.setBorder(new EmptyBorder(Theme.px(16), Theme.px(20), Theme.px(16), Theme.px(20)));
            root.add(Theme.label("Friends Ranking (by XP)", 26, true, Theme.INK), BorderLayout.NORTH);

            table.setRowHeight(Theme.px(34));
            table.setFont(Theme.font(17, false));
            table.getTableHeader().setFont(Theme.font(15, true));
            table.setFillsViewportHeight(true);
            table.setShowGrid(false);
            table.setIntercellSpacing(new Dimension(0, 0));
            table.getColumnModel().getColumn(0).setMaxWidth(Theme.px(70));
            DefaultTableCellRenderer center = new DefaultTableCellRenderer() {
                @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                    Component comp = super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                    boolean me = r < mine.length && mine[r];
                    comp.setFont(Theme.font(17, me));
                    comp.setForeground(me ? Theme.VIOLET : Theme.INK);
                    return comp;
                }
            };
            center.setHorizontalAlignment(SwingConstants.CENTER);
            DefaultTableCellRenderer left = new DefaultTableCellRenderer() {
                @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                    Component comp = super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                    boolean me = r < mine.length && mine[r];
                    comp.setFont(Theme.font(17, me));
                    comp.setForeground(me ? Theme.VIOLET : Theme.INK);
                    return comp;
                }
            };
            for (int c = 0; c < 4; c++) table.getColumnModel().getColumn(c).setCellRenderer(c == 1 ? left : center);
            root.add(new JScrollPane(table), BorderLayout.CENTER);

            JPanel south = new JPanel(new BorderLayout(Theme.px(10), 0));
            south.setOpaque(false);
            south.add(note, BorderLayout.CENTER);
            Theme.Btn refresh = new Theme.Btn("REFRESH", Theme.GREEN, Theme.GREEN_D, Color.WHITE);
            refresh.setFont(Theme.font(15, true));
            refresh.addActionListener(e -> {
                note.setText("Loading...");
                Leaderboard.refresh(this.store, this.me, this::show);
            });
            south.add(refresh, BorderLayout.EAST);
            root.add(south, BorderLayout.SOUTH);

            setContentPane(root);
            setSize(Theme.px(640), Theme.px(560));
        }

        void show(Leaderboard.Board b) {
            model.setRowCount(0);
            mine = new boolean[b.entries.size()];
            for (int i = 0; i < b.entries.size(); i++) {
                Leaderboard.Entry e = b.entries.get(i);
                mine[i] = e.me;
                model.addRow(new Object[]{i + 1, e.name, e.xp, e.stars});
            }
            note.setText("<html><div style='width:" + Theme.px(420) + "px'>" + esc(b.note) + "</div></html>");
        }
    }
}
