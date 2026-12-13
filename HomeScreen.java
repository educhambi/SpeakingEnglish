import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Window;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/** Screen 2: user profile + the 5 main options with the new Sidebar layout. */
public class HomeScreen extends JPanel {
    private final App app;
    private static final String[] RANKS = {"Beginner", "Explorer", "Speaker", "Master"};
    private static final int[] RANK_XP = {0, 100, 300, 600, Integer.MAX_VALUE};

    public HomeScreen(App app) {
        this.app = app;
        setLayout(new BorderLayout());
        setBackground(Theme.BG);
    }

    public void setUser(UserStore.User u) {
        removeAll();
        add(topBar(u), BorderLayout.NORTH);
        
        // Estructura principal con Barra Lateral (Izquierda) y Contenido (Centro)
        JPanel mainLayout = new JPanel(new BorderLayout(Theme.px(24), 0));
        mainLayout.setOpaque(false);
        mainLayout.setBorder(new EmptyBorder(Theme.px(20), Theme.px(24), Theme.px(20), Theme.px(24)));
        
        mainLayout.add(sidebarCard(u), BorderLayout.WEST);
        
        JScrollPane sp = new JScrollPane(content(u));
        sp.setBorder(null);
        sp.setOpaque(false); sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(Theme.px(24));
        mainLayout.add(sp, BorderLayout.CENTER);
        
        add(mainLayout, BorderLayout.CENTER);
        revalidate(); repaint();
    }

    // ---------- Barra superior rediseñada con estilos Duolingo y datos dinámicos ----------
    private JPanel topBar(UserStore.User u) {
        JPanel bar = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                int w = getWidth();
                int h = getHeight();
                if (w > 1 && h > 1) {
                    // Fondo azul suave
                    g2.setColor(new Color(230, 240, 255));
                    g2.fillRect(0, 0, w, h);
                    
                    // Línea inferior de separación
                    g2.setColor(new Color(200, 215, 240));
                    g2.fillRect(0, h - Theme.px(2), w, Theme.px(2));
                }
            }
        };
        bar.setBorder(new EmptyBorder(Theme.px(8), Theme.px(24), Theme.px(8), Theme.px(24)));
        
        // --- SECCIÓN IZQUIERDA: Logo + Título "Speaking English" + Slogan ---
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.px(12), 0));
        left.setOpaque(false);
        left.add(Theme.logoComponent(Theme.px(44)));
        
        JLabel titleLbl = new JLabel("<html><span style='color: #1E6091;'>Speaking</span> <span style='color: #2ECC71;'>English</span></html>");
        titleLbl.setFont(Theme.font(28, true));
        left.add(titleLbl);

        // Separador vertical sutil
        JPanel sep = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(new Color(190, 210, 235));
                g.fillRect(getWidth() / 2, Theme.px(4), 1, getHeight() - Theme.px(8));
            }
        };
        sep.setPreferredSize(new Dimension(Theme.px(16), Theme.px(32)));
        sep.setOpaque(false);
        left.add(sep);

        JLabel sloganLbl = new JLabel("<html><b style='color: #557090;'>Practice. Learn. Speak.</b></html>");
        sloganLbl.setFont(Theme.font(22, true));
        left.add(sloganLbl);

        bar.add(left, BorderLayout.WEST);

        // --- SECCIÓN DERECHA: Estadísticas dinámicas + Botón Log Out estilo Duolingo ---
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.px(12), 0));
        right.setOpaque(false);

        // 1. Chip de Racha (Streak)
        int streak = (u != null) ? u.currentStreak() : 0;
        right.add(statChip(new Theme.VIcon(Theme.VIcon.Kind.FLAME, Theme.px(22), Theme.ORANGE), streak + "", "Day streak", Theme.ORANGE));

        // 2. Chip de Nivel / XP
        int r = 0;
        while (u != null && r < RANK_XP.length - 1 && u.xp >= RANK_XP[r + 1]) r++;
        int level = r + 1;
        right.add(statChip(new Theme.VIcon(Theme.VIcon.Kind.STAR, Theme.px(22), Theme.YELLOW), (u != null ? u.xp : 0) + " XP", "Level " + level, Theme.YELLOW_D));

        // 3. Chip de Lecciones hechas dinámico (Suma real de estrellas/lecciones completadas por el usuario)
        int totalLessonsDone = 0;
        if (u != null) {
            for (Content.Option o : Content.Option.values()) {
                totalLessonsDone += u.optionStars(o);
            }
        }
        right.add(statChip(new Theme.VIcon(Theme.VIcon.Kind.BOLT, Theme.px(22), Theme.GREEN), totalLessonsDone + "", "Lessons Done", Theme.GREEN));

        // 4. Botón de Log Out con fondo verde estilo Duolingo y relieve inferior
        JButton logoutBtn = new JButton("Log out") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                int w = getWidth();
                int h = getHeight();
                
                // Fondo verde base (Theme.GREEN)
                g2.setColor(Theme.GREEN);
                g2.fillRoundRect(0, 0, w, h, Theme.px(12), Theme.px(12));
                
                // Relieve inferior estilo 3D de Duolingo (Theme.GREEN_D)
                g2.setColor(Theme.GREEN_D);
                g2.fillRoundRect(0, h - Theme.px(4), w, Theme.px(4), Theme.px(12), Theme.px(12));
                
                super.paintComponent(g);
            }
        };
        logoutBtn.setFont(Theme.font(17, true)); // Aumentado en +4 puntos (de 13 a 17)
        logoutBtn.setForeground(Color.WHITE);     // Texto blanco puro
        logoutBtn.setContentAreaFilled(false);
        logoutBtn.setBorderPainted(false);
        logoutBtn.setFocusPainted(false);
        logoutBtn.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        logoutBtn.setBorder(new EmptyBorder(Theme.px(6), Theme.px(18), Theme.px(8), Theme.px(18)));
        logoutBtn.addActionListener(e -> app.logout());
        
        right.add(Box.createHorizontalStrut(Theme.px(8)));
        right.add(logoutBtn);

        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // ---------- Componente auxiliar para las píldoras de estadísticas (Texto +2px) ----------
    private JPanel statChip(Icon icon, String mainText, String subText, Color valueColor) {
        JPanel chip = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.px(8), 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                int w = getWidth();
                int h = getHeight();
                if (w > 1 && h > 1) {
                    g2.setColor(new Color(238, 245, 255));
                    g2.fillRoundRect(0, 0, w, h, Theme.px(14), Theme.px(14));
                    g2.setColor(new Color(205, 222, 245));
                    g2.setStroke(new BasicStroke(1f));
                    g2.drawRoundRect(0, 0, w - 1, h - 1, Theme.px(14), Theme.px(14));
                }
            }
        };
        chip.setOpaque(false);
        chip.setBorder(new EmptyBorder(Theme.px(6), Theme.px(12), Theme.px(6), Theme.px(12)));

        if (icon != null) {
            chip.add(new JLabel(icon));
        }

        JPanel texts = new JPanel();
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.setOpaque(false);

        // Texto principal de la estadística aumentado a 16px (+2px)
        JLabel mainLbl = Theme.label(mainText, 16, true, valueColor);
        mainLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        texts.add(mainLbl);

        JLabel subLbl = Theme.label(subText, 10, true, new Color(110, 125, 145));
        subLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        texts.add(subLbl);

        chip.add(texts);
        return chip;
    }

    // ---------- Barra Lateral (Sidebar) con textos e iconos aumentados ----------
    private JPanel sidebarCard(UserStore.User u) {
        JPanel sidebar = new JPanel() {
            private final java.awt.Image bgImage = Theme.image("banner_bg.png"); 
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (bgImage != null) {
                    g.drawImage(bgImage, 0, 0, getWidth(), getHeight(), this);
                } else {
                    g.setColor(new Color(13, 40, 80)); 
                    g.fillRect(0, 0, getWidth(), getHeight());
                }
            }
        };
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(Theme.px(280), 0));
        sidebar.setBorder(new EmptyBorder(Theme.px(28), Theme.px(18), Theme.px(20), Theme.px(18)));

        Avatar av = new Avatar(u.name, Theme.px(84)); 
        av.setAlignmentX(JComponent.CENTER_ALIGNMENT);
        sidebar.add(av);
        
        sidebar.add(Box.createVerticalStrut(Theme.px(12)));
        
        JLabel nameLbl = Theme.label(u.name, 24, true, Color.WHITE);
        nameLbl.setAlignmentX(JComponent.CENTER_ALIGNMENT);
        sidebar.add(nameLbl);
        
        sidebar.add(Box.createVerticalStrut(Theme.px(4)));
        
        int r = rankIndex(u);
        JLabel rankLbl = Theme.label("👑 " + RANKS[r] + " Learner", 16, true, new Color(240, 220, 100));
        rankLbl.setFont(new java.awt.Font("Segoe UI Emoji", java.awt.Font.BOLD, 16));
        rankLbl.setAlignmentX(JComponent.CENTER_ALIGNMENT);
        sidebar.add(rankLbl);
        
        sidebar.add(Box.createVerticalStrut(Theme.px(20)));

        JPanel divider = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(new Color(255, 255, 255, 70));
                g.fillRect(0, getHeight() / 2, getWidth(), 2);
            }
        };
        divider.setOpaque(false);
        divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.px(12)));
        sidebar.add(divider);
        
        sidebar.add(Box.createVerticalStrut(Theme.px(16)));

        JPanel navPanel = new JPanel();
        navPanel.setLayout(new BoxLayout(navPanel, BoxLayout.Y_AXIS));
        navPanel.setOpaque(false);
        
        navPanel.add(navItemTranslucent("home", "Home", true, null));
        navPanel.add(Box.createVerticalStrut(Theme.px(12)));
        navPanel.add(navItemTranslucent("stats", "Statistics", false, () -> showStatistics(u)));
        navPanel.add(Box.createVerticalStrut(Theme.px(12)));
        navPanel.add(navItemTranslucent("ranking", "Ranking", false, () -> showRanking(u)));
        navPanel.add(Box.createVerticalStrut(Theme.px(12)));
        navPanel.add(navItemTranslucent("help", "Help", false, () -> showHelp()));
        
        sidebar.add(navPanel);
        sidebar.add(Box.createVerticalGlue());

        return sidebar;
    }

    private JPanel navItemTranslucent(String iconType, String title, boolean active, Runnable action) {
        final boolean[] hover = {false};
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.px(18), Theme.px(12))) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                if (active) {
                    g2.setPaint(new GradientPaint(0, 0, new Color(30, 130, 240), getWidth(), 0, new Color(20, 90, 200)));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), Theme.px(18), Theme.px(18));
                } else if (hover[0]) {
                    g2.setColor(new Color(255, 255, 255, 40));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), Theme.px(18), Theme.px(18));
                }
            }
        };
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.px(56)));
        
        JLabel iconLbl = new JLabel(new MenuIcon(iconType, Theme.px(26)));
        p.add(iconLbl);
        p.add(Theme.label(title, 18, true, Color.WHITE));
        
        if (action != null) {
            p.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            p.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseClicked(java.awt.event.MouseEvent e) { action.run(); }
                @Override public void mouseEntered(java.awt.event.MouseEvent e) { hover[0] = true;  p.repaint(); }
                @Override public void mouseExited(java.awt.event.MouseEvent e)  { hover[0] = false; p.repaint(); }
            });
        }
        return p;
    }

    // =========================================================================
    // ACCIONES DE LA BARRA LATERAL (Statistics, Ranking, Help)
    // =========================================================================

    private int rankIndex(UserStore.User u) {
        int r = 0;
        while (r < RANK_XP.length - 1 && u.xp >= RANK_XP[r + 1]) r++;
        return r;
    }

    /** Diálogo base reutilizable con botón "Close" estilo Duolingo. */
    private JDialog baseDialog(String title, JPanel body, int w, int h) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog d = new JDialog(owner, title, java.awt.Dialog.ModalityType.APPLICATION_MODAL);

        JPanel root = new JPanel(new BorderLayout(0, Theme.px(14)));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(Theme.px(20), Theme.px(24), Theme.px(20), Theme.px(24)));
        root.add(body, BorderLayout.CENTER);

        JButton close = new JButton("Close") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                g2.setColor(Theme.GREEN);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), Theme.px(12), Theme.px(12));
                g2.setColor(Theme.GREEN_D);
                g2.fillRoundRect(0, getHeight() - Theme.px(4), getWidth(), Theme.px(4), Theme.px(12), Theme.px(12));
                super.paintComponent(g);
            }
        };
        close.setFont(Theme.font(15, true));
        close.setForeground(Color.WHITE);
        close.setContentAreaFilled(false);
        close.setBorderPainted(false);
        close.setFocusPainted(false);
        close.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        close.setBorder(new EmptyBorder(Theme.px(8), Theme.px(24), Theme.px(10), Theme.px(24)));
        close.addActionListener(e -> d.dispose());

        JPanel south = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        south.setOpaque(false);
        south.add(close);
        root.add(south, BorderLayout.SOUTH);

        d.setContentPane(root);
        d.setSize(Theme.px(w), Theme.px(h));
        d.setLocationRelativeTo(this);
        return d;
    }

    private JPanel miniBar(float pct, Color fill) {
        JPanel bar = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                g2.setColor(new Color(230, 235, 245));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, (int) (getWidth() * Math.min(1f, pct)), getHeight(), getHeight(), getHeight());
            }
        };
        bar.setOpaque(false);
        bar.setAlignmentX(Component.LEFT_ALIGNMENT);
        bar.setPreferredSize(new Dimension(0, Theme.px(12)));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.px(12)));
        return bar;
    }

    private JLabel leftLabel(String text, int size, boolean bold, Color c) {
        JLabel l = Theme.label(text, size, bold, c);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    // ---------- Statistics ----------
    private void showStatistics(UserStore.User u) {
        int r = rankIndex(u);
        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setOpaque(false);

        body.add(leftLabel("Your statistics", 24, true, Theme.INK));
        body.add(Box.createVerticalStrut(Theme.px(10)));
        body.add(leftLabel("Level " + (r + 1) + " - " + RANKS_SAFE(r), 16, true, Theme.INK));
        body.add(leftLabel(u.xp + " XP total", 14, true, Theme.GRAY));
        body.add(leftLabel("Streak: " + u.currentStreak() + " days", 14, true, Theme.GRAY));
        body.add(leftLabel("Total stars: " + u.totalStars(), 14, true, Theme.GRAY));
        body.add(Box.createVerticalStrut(Theme.px(16)));
        body.add(leftLabel("Progress by practice mode", 18, true, Theme.INK));
        body.add(Box.createVerticalStrut(Theme.px(8)));

        Content.Option[] opts = Content.Option.values();
        for (int i = 0; i < Math.min(opts.length, 5); i++) {
            Content.Option o = opts[i];
            int got = u.optionStars(o);
            int max = Content.maxStars(o);
            body.add(leftLabel(o.title + "  (" + got + " / " + max + " stars)", 14, true, OPT_EDGE[i]));
            body.add(Box.createVerticalStrut(Theme.px(4)));
            body.add(miniBar(max > 0 ? (float) got / max : 0f, OPT_FACE[i]));
            body.add(Box.createVerticalStrut(Theme.px(10)));
        }

        baseDialog("Statistics", body, 480, 520).setVisible(true);
    }

    // ---------- Ranking (mismo diálogo que "See more") ----------
    private void showRanking(UserStore.User u) {
        UserStore store = app.store();
        if (store == null) {
            javax.swing.JOptionPane.showMessageDialog(this, "The ranking is not available right now.",
                    "Ranking", javax.swing.JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            Window owner = SwingUtilities.getWindowAncestor(this);
            FriendsRanking.RankingDialog dialog = new FriendsRanking.RankingDialog(owner, store, u);
            Leaderboard.refresh(store, u, dialog::show);
            dialog.setLocationRelativeTo(this);
            dialog.setVisible(true);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    // ---------- Help ----------
    private void showHelp() {
        StringBuilder levels = new StringBuilder();
        for (int i = 0; i < RANKS.length; i++) {
            levels.append("&bull; <b>").append(RANKS[i]).append("</b>: from ")
                  .append(RANK_XP[i]).append(" XP<br>");
        }
        String html = "<html><body style='width: " + Theme.px(380) + "px'>"
            + "<h2>How Speaking English works</h2>"
            + "<p>Pick one of the <b>5 practice modes</b> on the Home screen and press <b>Start</b>. "
            + "Each lesson you complete gives you <b>stars</b> and <b>XP</b>.</p>"
            + "<p><b>Streak:</b> practice every day to keep your streak alive.</p>"
            + "<p><b>Levels:</b><br>" + levels + "</p>"
            + "<p><b>Statistics</b> shows your progress per mode and <b>Ranking</b> lets you compare "
            + "your XP with your friends.</p>"
            + "</body></html>";

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        JLabel text = new JLabel(html);
        text.setVerticalAlignment(SwingConstants.TOP);
        text.setFont(Theme.font(14, false));
        body.add(text, BorderLayout.NORTH);

        baseDialog("Help", body, 460, 460).setVisible(true);
    }

    private static class Avatar extends JComponent {
        private final String letter; private final int size;
        Avatar(String name, int size) {
            letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(); this.size = size;
            Dimension d = new Dimension(size + Theme.px(16), size + Theme.px(16));
            setPreferredSize(d); setMaximumSize(d); setMinimumSize(d);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = Theme.aa(g);
            int x = (getWidth() - size) / 2, y = (getHeight() - size) / 2;
            
            g2.setColor(Color.WHITE);
            g2.fillOval(x - Theme.px(3), y - Theme.px(3), size + Theme.px(6), size + Theme.px(6));
            
            g2.setPaint(new GradientPaint(x, y, Theme.PURPLE, x + size, y + size, Theme.VIOLET));
            g2.fillOval(x, y, size, size);
            
            g2.setColor(Color.WHITE); g2.setFont(Theme.font(size / 2, true));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(letter, x + (size - fm.stringWidth(letter)) / 2, y + (size + fm.getAscent() - fm.getDescent()) / 2);
            
            int dotSize = Theme.px(16);
            int dotX = x + size - dotSize - Theme.px(2);
            int dotY = y + size - dotSize - Theme.px(2);
            g2.setColor(Color.WHITE);
            g2.fillOval(dotX - Theme.px(2), dotY - Theme.px(2), dotSize + Theme.px(4), dotSize + Theme.px(4));
            g2.setColor(new Color(46, 204, 113));
            g2.fillOval(dotX, dotY, dotSize, dotSize);
            
            g2.dispose();
        }
    }

    private static final Color[] OPT_FACE = {Theme.GREEN, Theme.BLUE, Theme.ORANGE, Theme.PURPLE, Theme.PINK};
    private static final Color[] OPT_EDGE = {Theme.GREEN_D, Theme.BLUE_D, Theme.ORANGE_D, Theme.PURPLE_D, new Color(0xD14F94)};

    // ---------- Content optimizado con Fase 3 Horizontal y espacio para Fase 4 ----------
    private JPanel content(UserStore.User u) {
        Theme.ScrollPanel c = new Theme.ScrollPanel();
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setBorder(new EmptyBorder(0, 0, Theme.px(10), Theme.px(6)));

        // 1. Banner superior
        JPanel banner = new JPanel() {
            private final java.awt.Image bgImage = Theme.image("banner_top.png");
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (bgImage != null) {
                    g.drawImage(bgImage, 0, 0, getWidth(), getHeight(), this);
                } else {
                    g.setColor(new Color(24, 76, 148));
                    g.fillRect(0, 0, getWidth(), getHeight());
                }
            }
        };
        banner.setBorder(new EmptyBorder(Theme.px(35), Theme.px(30), Theme.px(35), Theme.px(30)));
        banner.setLayout(new BoxLayout(banner, BoxLayout.Y_AXIS));
        
        JLabel titleLbl = Theme.label("<html><div style='text-align: center;'>Welcome back, <span style='color: #FFD700;'>" + u.name + "</span>!</div></html>", 36, true, Color.WHITE);
        titleLbl.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        titleLbl.setAlignmentX(JLabel.CENTER_ALIGNMENT);
        
        JLabel subLbl = Theme.label("Keep going to reach new levels!", 20, true, Color.WHITE);
        subLbl.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        subLbl.setAlignmentX(JLabel.CENTER_ALIGNMENT);
        
        banner.add(titleLbl);
        banner.add(Box.createVerticalStrut(Theme.px(6)));
        banner.add(subLbl);
        
        banner.setAlignmentX(0f);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.px(170)));
        c.add(banner);

        c.add(Box.createVerticalStrut(Theme.px(16)));

        // 2. FASE 3: Las 5 tarjetas de práctica horizontales
        c.add(createPracticeModesPanel(u));

        c.add(Box.createVerticalStrut(Theme.px(16)));

        // 3. FASE 4: Panel inferior de 3 columnas (Progress, Friends Ranking, Recent Activity)
        JPanel bottomGrid = new JPanel(new GridLayout(1, 3, Theme.px(16), 0));
        bottomGrid.setOpaque(false);
        bottomGrid.setAlignmentX(0f);
        bottomGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.px(225))); // Altura optimizada sin scroll

        bottomGrid.add(createProgressCard(u));
        
        UserStore store = app.store();
        if (store != null) {
            bottomGrid.add(createFriendsRankingCard(store, u));
        } else {
            bottomGrid.add(new JPanel() {{ setOpaque(false); }});
        }
        
        bottomGrid.add(createRecentActivityCard(u));
        c.add(bottomGrid);

        return c;
    }

    private JPanel createPracticeModesPanel(UserStore.User u) {
        JPanel container = new JPanel();
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setOpaque(false);
        container.setAlignmentX(0f);
        container.setBorder(new EmptyBorder(Theme.px(0), Theme.px(0), Theme.px(15), Theme.px(0)));

        JLabel titleLbl = Theme.label(" Choose a practice mode", 24, true, Theme.INK);
        JPanel headerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        headerPanel.setOpaque(false);
        headerPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.px(40)));
        headerPanel.add(titleLbl);

        container.add(headerPanel);
        container.add(Box.createVerticalStrut(Theme.px(10)));

        // Aumentamos la altura máxima del panel de tarjetas a 280px para evitar recortes
        JPanel cardsPanel = new JPanel(new GridLayout(1, 5, Theme.px(12), 0));
        cardsPanel.setOpaque(false);
        cardsPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.px(280)));

        Content.Option[] opts = Content.Option.values();
        for (int i = 0; i < Math.min(opts.length, 5); i++) {
            cardsPanel.add(optionCard(u, opts[i], i));
        }

        container.add(cardsPanel);
        container.setMaximumSize(new Dimension(Integer.MAX_VALUE, container.getPreferredSize().height));
        return container;
    }

    private JPanel optionCard(UserStore.User u, Content.Option o, int i) {
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                
                // Fondo base blanco
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), Theme.px(16), Theme.px(16));
                
                // Fondo secundario muy suave basado en el color representativo
                g2.setColor(new Color(OPT_FACE[i].getRed(), OPT_FACE[i].getGreen(), OPT_FACE[i].getBlue(), 22));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), Theme.px(16), Theme.px(16));
                
                // Borde temático
                g2.setColor(OPT_EDGE[i]);
                g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawRoundRect(1, 1, getWidth() - 2, getHeight() - 2, Theme.px(16), Theme.px(16));
            }
        };
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(Theme.px(12), Theme.px(8), Theme.px(12), Theme.px(8)));

        // --- CÁLCULO DE PROGRESO POR OPCIÓN ---
        int max = Content.maxStars(o);
        int earned = (u != null) ? u.optionStars(o) : 0;
        float progressFraction = (max > 0) ? Math.min(1.0f, (float) earned / max) : 0f;

        // Panel contenedor exclusivo para el círculo de imagen (Garantiza dimensiones fijas visibles)
        JPanel imgWrapper = new JPanel() {
            private final java.awt.Image imgContent = Theme.image(o.pic);

            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                // Graphics propio (g.create) para no depender de Theme.aa ni afectar al resto de la pintura
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

                int size = Theme.px(60);   // Diámetro exterior del anillo
                int ring = Theme.px(5);    // Grosor del anillo de progreso
                int gap  = Theme.px(2);    // Espacio entre el anillo y la imagen
                int x = (getWidth() - size) / 2;
                int y = (getHeight() - size) / 2;
                float half = ring / 2f;

                // 1. Anillo base en el color que representa la opción
                g2.setColor(OPT_FACE[i]);
                g2.setStroke(new BasicStroke(ring));
                g2.draw(new java.awt.geom.Ellipse2D.Float(x + half, y + half, size - ring, size - ring));

                // 2. Arco BLANCO sobre el anillo, proporcional a las estrellas ganadas (empieza arriba, sentido horario)
                if (progressFraction > 0f) {
                    g2.setColor(Color.WHITE);
                    g2.setStroke(new BasicStroke(ring + 1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
                    g2.draw(new java.awt.geom.Arc2D.Float(x + half, y + half, size - ring, size - ring,
                            90f, -360f * progressFraction, java.awt.geom.Arc2D.OPEN));
                }

                // 3. Imagen circular más pequeña, DENTRO del anillo (antes tapaba el anillo y el arco)
                int imgSize = size - 2 * (ring + gap);
                int imgX = x + ring + gap;
                int imgY = y + ring + gap;
                if (imgContent != null) {
                    java.awt.image.BufferedImage buf = new java.awt.image.BufferedImage(imgSize, imgSize, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                    Graphics2D gb = buf.createGraphics();
                    gb.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    gb.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    gb.fill(new java.awt.geom.Ellipse2D.Float(0, 0, imgSize, imgSize)); // máscara suave
                    gb.setComposite(java.awt.AlphaComposite.SrcIn);
                    gb.drawImage(imgContent, 0, 0, imgSize, imgSize, this);
                    gb.dispose();
                    g2.drawImage(buf, imgX, imgY, null);
                } else {
                    g2.setColor(OPT_FACE[i]);
                    g2.fillOval(imgX, imgY, imgSize, imgSize);
                }
                g2.dispose();
            }
        };
        // Forzamos un tamaño estricto para que el Layout Manager no lo oculte
        imgWrapper.setPreferredSize(new Dimension(Theme.px(64), Theme.px(64)));
        imgWrapper.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.px(64)));
        imgWrapper.setOpaque(false);
        imgWrapper.setAlignmentX(Component.CENTER_ALIGNMENT);

        card.add(imgWrapper);
        card.add(Box.createVerticalStrut(Theme.px(4)));
        
        // Título de la opción
        Theme.CenterText title = new Theme.CenterText(o.title, 14, true, Theme.INK, 1);
        title.setAlignmentX(Component.CENTER_ALIGNMENT); 
        card.add(title);
        card.add(Box.createVerticalStrut(Theme.px(3)));
        
        // Subtítulo descriptivo
        String hexColor = String.format("#%02x%02x%02x", OPT_EDGE[i].getRed(), OPT_EDGE[i].getGreen(), OPT_EDGE[i].getBlue());
        JLabel subLbl = new JLabel("<html><div style='text-align: center; color: " + hexColor + "; font-size: 10px; font-weight: bold;'>" + o.sub + "</div></html>");
        subLbl.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(subLbl);
        
        card.add(Box.createVerticalStrut(Theme.px(6)));
        
        // Texto de Estadísticas de Progreso (Estrellas)
        JLabel prog = Theme.label(earned + " / " + max + " stars", 11, true, Theme.YELLOW_D);
        prog.setAlignmentX(Component.CENTER_ALIGNMENT); 
        card.add(prog);
        card.add(Box.createVerticalStrut(Theme.px(6)));
        
        // Botón Start inferior
        JButton startBtn = new JButton("Start") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                g2.setColor(OPT_FACE[i]);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                super.paintComponent(g);
            }
        };
        startBtn.setFont(Theme.font(14, true));
        startBtn.setForeground(Color.WHITE);
        
        startBtn.setIcon(new javax.swing.Icon() {
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = Theme.aa(g);
                g2.setColor(Color.WHITE);
                int[] xPoints = {x, x + 7, x};
                int[] yPoints = {y, y + 5, y + 10};
                g2.fillPolygon(xPoints, yPoints, 3);
                g2.dispose();
            }
            @Override public int getIconWidth() { return 7; }
            @Override public int getIconHeight() { return 10; }
        });
        
        startBtn.setIconTextGap(6);
        startBtn.setHorizontalTextPosition(javax.swing.SwingConstants.RIGHT);
        startBtn.setContentAreaFilled(false);
        startBtn.setBorderPainted(false);
        startBtn.setFocusPainted(false);
        startBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        startBtn.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        startBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.px(28)));
        startBtn.addActionListener(e -> app.openOption(o, null));
        card.add(startBtn);
        return card;
    }
    // ---------- Iconos Vectoriales Personalizados ----------
    private static class MenuIcon implements javax.swing.Icon {
        private final String type;
        private final int size;

        public MenuIcon(String type, int size) {
            this.type = type;
            this.size = size;
        }

        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            switch (type) {
                case "home":
                    g2.setColor(new Color(255, 140, 20));
                    int[] xPoints = {x + size / 2, x, x + size};
                    int[] yPoints = {y, y + size / 2 - 2, y + size / 2 - 2};
                    g2.fillPolygon(xPoints, yPoints, 3);
                    
                    g2.setColor(Color.WHITE);
                    g2.fillRect(x + 3, y + size / 2 - 1, size - 6, size / 2 + 1);
                    
                    g2.setColor(new Color(20, 80, 160));
                    g2.fillRect(x + size / 2 - 3, y + size - 9, 6, 10);
                    break;
                    
                case "stats":
                    g2.setColor(new Color(46, 204, 113));
                    g2.fillRoundRect(x, y + size - 10, 5, 10, 2, 2);
                    g2.setColor(new Color(52, 152, 219));
                    g2.fillRoundRect(x + 7, y + size / 2 - 2, 5, size / 2 + 2, 2, 2);
                    g2.setColor(new Color(241, 196, 15));
                    g2.fillRoundRect(x + 14, y, 5, size, 2, 2);
                    break;
                    
                case "ranking":
                    g2.setColor(new Color(241, 196, 15));
                    g2.drawArc(x + 1, y + 4, 6, 8, 90, 180);
                    g2.drawArc(x + size - 7, y + 4, 6, 8, 270, 180);
                    g2.fillRoundRect(x + 5, y + 2, size - 10, size - 10, 4, 4);
                    g2.fillRect(x + size / 2 - 2, y + size - 8, 4, 5);
                    g2.fillRect(x + 4, y + size - 3, size - 8, 4);
                    break;
                    
                case "help":
                    g2.setColor(new Color(52, 152, 219));
                    g2.setColor(Color.RED);
                    g2.setFont(new Font("Arial", Font.BOLD, size - 2));
                    g2.drawString("?", x + 6, y + size - 3);
                    break;
            }
            g2.dispose();
        }

        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }
    }
    
    // =========================================================================
    // FASE 4: FOOTER PANELS UNIFICADOS (Cabecera + 3 Tarjetas con datos reales)
    // =========================================================================

    private JPanel cardHeader(String titleText, String actionText, String iconSymbol, Runnable onAction) {
        JPanel header = new JPanel(new BorderLayout()) {
            private final java.awt.Image bgImage = Theme.image("banner_bg.png");
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (bgImage != null) {
                    int imgH = bgImage.getHeight(this);
                    int imgW = bgImage.getWidth(this);
                    int srcY = Math.max(0, (imgH - 40) / 4);
                    g.drawImage(bgImage, 0, 0, getWidth(), getHeight(), 0, srcY, imgW, srcY + 40, this);
                } else {
                    g.setColor(new Color(13, 40, 80));
                    g.fillRect(0, 0, getWidth(), getHeight());
                }
            }
        };
        header.setBorder(new EmptyBorder(Theme.px(10), Theme.px(14), Theme.px(10), Theme.px(14)));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.px(8), 0));
        left.setOpaque(false);
        
        JLabel iconLbl = new JLabel(iconSymbol);
        iconLbl.setFont(new Font("Dialog", Font.BOLD, 16));
        iconLbl.setForeground(Color.WHITE);
        left.add(iconLbl);

        left.add(Theme.label(titleText, 16, true, Color.WHITE));
        header.add(left, BorderLayout.WEST);

        if (actionText != null && !actionText.isEmpty()) {
            JLabel actionLbl = Theme.label(actionText, 13, true, new Color(200, 220, 255));
            actionLbl.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            if (onAction != null) {
                actionLbl.addMouseListener(new java.awt.event.MouseAdapter() {
                    @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                        onAction.run();
                    }
                });
            }
            header.add(actionLbl, BorderLayout.EAST);
        }

        return header;
    }

    // ---------- Tarjeta 1: Your Progress (Círculo grande y distribución óptima) ----------
    private JPanel createProgressCard(UserStore.User u) {
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(220, 225, 235));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
            }
        };
        card.setLayout(new BorderLayout());
        card.setOpaque(false);
        
        JPanel topWrapper = new JPanel(new BorderLayout());
        topWrapper.setOpaque(false);
        topWrapper.add(cardHeader("Your Progress", null, "🎯", null));
        card.add(topWrapper, BorderLayout.NORTH);

        // Cuerpo principal con BorderLayout para separar el círculo grande (izq) y los datos (centro/der)
        JPanel body = new JPanel(new BorderLayout(Theme.px(16), 0));
        body.setBorder(new EmptyBorder(Theme.px(16), Theme.px(18), Theme.px(16), Theme.px(18)));
        body.setOpaque(false);

        int r = rankIndex(u);
        int calculatedLevel = r + 1;
        // En el último rango (Master) RANK_XP[r + 1] es Integer.MAX_VALUE (centinela), no un umbral real.
        // Ahí el progreso pasa a ser el avance total del curso: estrellas ganadas / estrellas máximas de todos los modos.
        boolean maxRank = (r >= RANKS.length - 1);

        int starsEarned = 0, starsMax = 0;
        for (Content.Option opt : Content.Option.values()) {
            starsEarned += u.optionStars(opt);
            starsMax += Content.maxStars(opt);
        }
        float starsFraction = starsMax > 0 ? Math.min(1.0f, (float) starsEarned / starsMax) : 0f;

        int prevXpThreshold = RANK_XP[r];
        int nextXpThreshold = maxRank ? u.xp : RANK_XP[r + 1];
        int span = nextXpThreshold - prevXpThreshold;
        float percentage = maxRank ? starsFraction
            :   (span > 0 ? Math.min(1.0f, Math.max(0, u.xp - prevXpThreshold) / (float) span) : 1.0f);
        int percentInt = Math.round(percentage * 100);

        // Círculo estadístico significativamente más grande y centrado
        JPanel circlePanel = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                int size = Theme.px(96); // Círculo más grande
                int x = (getWidth() - size) / 2;
                int y = (getHeight() - size) / 2;
                
                g2.setColor(new Color(230, 240, 255));
                g2.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawArc(x, y, size, size, 0, 360);
                
                g2.setColor(new Color(46, 204, 113));
                int angle = (int)(-percentage * 360);
                g2.drawArc(x, y, size, size, 90, angle);
                
                g2.setColor(Theme.INK);
                g2.setFont(Theme.font(20, true)); // Texto del porcentaje más grande
                String text = percentInt + "%";
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(text, x + (size - fm.stringWidth(text)) / 2, y + (size + fm.getAscent() - fm.getDescent()) / 2);
            }
        };
        circlePanel.setPreferredSize(new Dimension(Theme.px(104), Theme.px(104)));
        circlePanel.setOpaque(false);
        body.add(circlePanel, BorderLayout.WEST);

        // Panel de información organizado para ocupar todo el espacio restante de forma limpia
        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setOpaque(false);
        
        JLabel lblCurrent = Theme.label("Current Level", 13, true, Theme.GRAY);
        lblCurrent.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoPanel.add(lblCurrent);
        infoPanel.add(Box.createVerticalStrut(Theme.px(4)));
        
        JPanel lvlRow = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.px(8), 0));
        lvlRow.setOpaque(false);
        lvlRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        
        JLabel lblNum = Theme.label(calculatedLevel + "", 28, true, Theme.INK);
        lvlRow.add(lblNum);
        
        JLabel rankBadge = Theme.label(RANKS_SAFE(r), 13, true, Color.WHITE);
        rankBadge.setOpaque(true);
        rankBadge.setBackground(new Color(46, 204, 113));
        rankBadge.setBorder(new EmptyBorder(Theme.px(3), Theme.px(10), Theme.px(3), Theme.px(10)));
        lvlRow.add(rankBadge);
        
        infoPanel.add(lvlRow);
        infoPanel.add(Box.createVerticalStrut(Theme.px(10)));
        
        String xpText = maxRank ? (u.xp + " XP  ·  Max level") : (u.xp + " / " + nextXpThreshold + " XP");
        JLabel lblXp = Theme.label(xpText, 14, true, Theme.GRAY);
        lblXp.setAlignmentX(Component.LEFT_ALIGNMENT);
        infoPanel.add(lblXp);
        infoPanel.add(Box.createVerticalStrut(Theme.px(8)));

        // Barra de XP adaptada para ocupar todo el ancho disponible de la tarjeta
        JPanel xpBar = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                g2.setColor(new Color(230, 235, 245));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
                g2.setColor(new Color(52, 152, 219));
                int fillWidth = (int)(getWidth() * percentage);
                g2.fillRoundRect(0, 0, fillWidth, getHeight(), getHeight(), getHeight());
            }
        };
        xpBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        xpBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.px(12)));
        xpBar.setPreferredSize(new Dimension(0, Theme.px(12)));
        infoPanel.add(xpBar);

        body.add(infoPanel, BorderLayout.CENTER);
        card.add(body, BorderLayout.CENTER);

        return card;
    }
    
    private String RANKS_SAFE(int index) {
        if (RANKS != null && index >= 0 && index < RANKS.length) return RANKS[index];
        return "Pro";
    }

    // ---------- Tarjeta 2: Friends Ranking (Sin usuarios falsos y See more real) ----------
    private JPanel createFriendsRankingCard(UserStore store, UserStore.User u) {
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(220, 225, 235));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
            }
        };
        card.setLayout(new BorderLayout());
        card.setOpaque(false);
        
        // Acción real para "See more ->" que abre la ventana real de la tabla de clasificación
        Runnable openRankingAction = () -> {
            try {
                Window owner = SwingUtilities.getWindowAncestor(card);
                FriendsRanking.RankingDialog dialog = new FriendsRanking.RankingDialog(owner, store, u);
                Leaderboard.refresh(store, u, dialog::show);
                dialog.setLocationRelativeTo(card);
                dialog.setVisible(true);
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        };
        
        card.add(cardHeader("Friends Ranking", "See more ->", "🏆", openRankingAction), BorderLayout.NORTH);

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setOpaque(false);
        listPanel.setBorder(new EmptyBorder(Theme.px(10), Theme.px(12), Theme.px(10), Theme.px(12)));

        Color yellowMedal = new Color(241, 196, 15);

        // Muestra estrictamente al usuario real actual, sin inventar usuarios falsos
        listPanel.add(rankRow("★ 1", u != null ? u.name + " (You)" : "You", (u != null ? u.xp : 0) + " XP", yellowMedal, true));

        card.add(listPanel, BorderLayout.CENTER);
        return card;
    }

    private JPanel rankRow(String rankText, String name, String xp, Color rankColor, boolean isUser) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.px(34)));
        if (isUser) {
            row.setBackground(new Color(235, 243, 255));
            row.setOpaque(true);
        }

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.px(8), 0));
        left.setOpaque(false);
        
        JLabel rankLbl = new JLabel(rankText);
        rankLbl.setFont(new Font("Dialog", Font.BOLD, 14));
        rankLbl.setForeground(rankColor);
        left.add(rankLbl);
        
        left.add(Theme.label(name, 15, true, isUser ? new Color(30, 130, 240) : Theme.INK));
        row.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.px(8), 0));
        right.setOpaque(false);
        right.add(Theme.label(xp, 15, true, new Color(230, 126, 34))); // Texto limpio sin fallos de renderizado
        row.add(right, BorderLayout.EAST);

        return row;
    }

    private JPanel activityRow(String iconSymbol, String title, String time, String xp, Color iconColor) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Theme.px(36)));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.px(8), 0));
        left.setOpaque(false);
        
        JLabel iconLbl = new JLabel(iconSymbol, SwingConstants.CENTER);
        iconLbl.setFont(new Font("Dialog", Font.BOLD, 13));
        iconLbl.setForeground(Color.WHITE);
        iconLbl.setOpaque(true);
        iconLbl.setBackground(iconColor);
        iconLbl.setPreferredSize(new Dimension(Theme.px(24), Theme.px(24)));
        left.add(iconLbl);

        JPanel textPanel = new JPanel();
        textPanel.setLayout(new BoxLayout(textPanel, BoxLayout.Y_AXIS));
        textPanel.setOpaque(false);
        textPanel.add(Theme.label(title, 14, true, Theme.INK));
        textPanel.add(Theme.label(time, 12, true, Theme.GRAY));
        left.add(textPanel);

        row.add(left, BorderLayout.WEST);

        if (xp != null && !xp.isEmpty()) {
            row.add(Theme.label(xp, 14, true, new Color(46, 204, 113)), BorderLayout.EAST);
        }

        return row;
    }

    // ---------- Tarjeta 3: Recent Activity (Dinámica basada en el usuario) ----------
    private JPanel createRecentActivityCard(UserStore.User u) {
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                g2.setColor(Color.WHITE);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(220, 225, 235));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
            }
        };
        card.setLayout(new BorderLayout());
        card.setOpaque(false);
        card.add(cardHeader("Recent Activity", null, "⚡", null), BorderLayout.NORTH);

        JPanel listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setOpaque(false);
        listPanel.setBorder(new EmptyBorder(Theme.px(10), Theme.px(12), Theme.px(10), Theme.px(12)));

        int streak = (u != null) ? u.currentStreak() : 0;
        int xp = (u != null) ? u.xp : 0;
        int stars = (u != null) ? u.totalStars() : 0;

        listPanel.add(activityRow("✓", "Active Streak: " + streak + " Days", "Current", "", new Color(46, 204, 113)));
        listPanel.add(Box.createVerticalStrut(Theme.px(8)));
        listPanel.add(activityRow("★", "Total XP Accumulated", "Progress", xp + " XP", new Color(241, 196, 15)));
        listPanel.add(Box.createVerticalStrut(Theme.px(8)));
        listPanel.add(activityRow("🏆", "Total Stars: " + stars, "Earned", "", new Color(230, 126, 34)));

        card.add(listPanel, BorderLayout.CENTER);
        return card;
    }
}