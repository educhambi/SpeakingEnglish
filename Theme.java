import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.util.List;
import java.util.ArrayList;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.HashMap;
import java.util.Map;

/** Colores, fuentes y componentes visuales propios (botones 3D, tarjetas, campos, iconos). */
public final class Theme {
    private Theme() {}

    // ---------- Paleta ----------
    public static final Color GREEN = new Color(0x58CC02), GREEN_D = new Color(0x46A302), GREEN_L = new Color(0xD7FFB8), GREEN_T = new Color(0x3F8F00);
    public static final Color BLUE = new Color(0x1CB0F6), BLUE_D = new Color(0x1899D6), BLUE_L = new Color(0xDDF4FF);
    public static final Color PURPLE = new Color(0xCE82FF), PURPLE_D = new Color(0xA568CC);
    public static final Color VIOLET = new Color(0x6C4DF6), VIOLET_D = new Color(0x4B2FD0);
    public static final Color ORANGE = new Color(0xFF9600), ORANGE_D = new Color(0xCC7800);
    public static final Color RED = new Color(0xFF4B4B), RED_D = new Color(0xEA2B2B), RED_L = new Color(0xFFDFE0);
    public static final Color YELLOW = new Color(0xFFC800), YELLOW_D = new Color(0xE5A800);
    public static final Color PINK = new Color(0xFF6FB5);
    public static final Color INK = new Color(0x3C3C3C), GRAY = new Color(0x8A8A8A);
    public static final Color GRAY_L = new Color(0xE5E5E5), GRAY_D = new Color(0xCFCFCF), BG = new Color(0xF4F8FF);

    // ---------- Escala según tamaño de pantalla ----------
    public static double S = 1.0;
    public static void init() {
        int h = Toolkit.getDefaultToolkit().getScreenSize().height;
        S = Math.max(0.8, Math.min(1.7, h / 900.0));
    }
    public static int px(int v) { return (int) Math.round(v * S); }
    public static Font font(int size, boolean bold) { return new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, px(size)); }

    public static Graphics2D aa(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    public static Color mix(Color a, Color b, double t) {
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                         (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                         (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    public static JLabel label(String text, int size, boolean bold, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font(size, bold));
        l.setForeground(color);
        return l;
    }

    /**
     * A text centred in the width it is given. It wraps into at most maxLines lines, and (when it still does not fit)
     * shrinks its font a little. It always reserves the height of maxLines lines, so cards in a row stay aligned.
     */
    public static class CenterText extends JComponent {
        private final String text; private final int size, maxLines; private final boolean bold; private final Color color;
        public CenterText(String text, int size, boolean bold, Color color, int maxLines) {
            this.text = text; this.size = size; this.bold = bold; this.color = color; this.maxLines = maxLines;
            setOpaque(false);
        }
        @Override public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(font(size, bold));
            return new Dimension(px(120), fm.getHeight() * maxLines + px(2));
        }
        @Override public Dimension getMinimumSize() { return new Dimension(px(60), getPreferredSize().height); }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }

        private static List<String> wrapWords(String text, FontMetrics fm, int maxW) {
            List<String> lines = new ArrayList<>();
            StringBuilder line = new StringBuilder();
            for (String w : text.split(" ")) {
                String t = line.length() == 0 ? w : line + " " + w;
                if (fm.stringWidth(t) > maxW && line.length() > 0) { lines.add(line.toString()); line = new StringBuilder(w); }
                else line = new StringBuilder(t);
            }
            if (line.length() > 0) lines.add(line.toString());
            return lines;
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            int avail = Math.max(10, getWidth() - px(4));
            int fs = size;
            Font f = font(fs, bold);
            List<String> lines = wrapWords(text, g2.getFontMetrics(f), avail);
            // the longest word (or too many lines) does not fit: make the font a little smaller, never smaller than 60 %
            while ((lines.size() > maxLines || widest(lines, g2.getFontMetrics(f)) > avail) && fs > size * 0.6) {
                fs--; f = font(fs, bold);
                lines = wrapWords(text, g2.getFontMetrics(f), avail);
            }
            g2.setFont(f); g2.setColor(color);
            FontMetrics fm = g2.getFontMetrics();
            int y = fm.getAscent();
            for (int i = 0; i < lines.size() && i < maxLines; i++) {
                String l = lines.get(i);
                g2.drawString(l, (getWidth() - fm.stringWidth(l)) / 2, y);
                y += fm.getHeight();
            }
            g2.dispose();
        }
        private static int widest(List<String> lines, FontMetrics fm) {
            int w = 0;
            for (String l : lines) w = Math.max(w, fm.stringWidth(l));
            return w;
        }
    }

    // ---------- Carpeta del proyecto e imágenes ----------
    private static Path root;
    /**
     * The project folder = the folder that contains "images" (and next to it content, song, audio).
     * It is searched upwards from the current folder, upwards from where the program is, and then INTO the
     * sub-folders (VS Code often runs the app from the folder that contains the project folder).
     */
    public static Path root() {
        if (root != null) return root;
        Path cwd = Paths.get("").toAbsolutePath();
        List<Path> starts = new ArrayList<>();
        starts.add(cwd);
        try {
            Path code = Paths.get(Theme.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toAbsolutePath();
            starts.add(code);
        } catch (Exception ignored) {}
        for (Path start : starts) {
            Path p = start;
            for (int i = 0; i < 5 && p != null; i++) {
                if (Files.isDirectory(p.resolve("images"))) return root = p;
                p = p.getParent();
            }
        }
        for (Path start : starts) {
            Path found = findDown(start, 3);
            if (found != null) return root = found;
        }
        return root = cwd;
    }

    private static Path findDown(Path dir, int depth) {
        if (dir == null || depth < 0) return null;
        if (Files.isDirectory(dir.resolve("images"))) return dir;
        try (java.util.stream.Stream<Path> s = Files.list(dir)) {
            List<Path> kids = new ArrayList<>();
            s.filter(Files::isDirectory).sorted().forEach(kids::add);
            for (Path k : kids) {
                String n = k.getFileName().toString();
                if (n.startsWith(".") || n.equals("bin") || n.equals("node_modules") || n.equals("audio") || n.equals("images")) continue;
                Path r = findDown(k, depth - 1);
                if (r != null) return r;
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static final Map<String, BufferedImage> CACHE = new HashMap<>();
    /** Pictures are kept in memory at most this many pixels wide/high (the big files are shrunk while they are read). */
    private static final int MAX_PICTURE = 900;

    /** Reads a picture file, shrinking it while reading when it is bigger than MAX_PICTURE (saves a lot of memory). */
    private static BufferedImage readSmall(java.io.File f) throws java.io.IOException {
        try (javax.imageio.stream.ImageInputStream in = javax.imageio.ImageIO.createImageInputStream(f)) {
            java.util.Iterator<javax.imageio.ImageReader> it = javax.imageio.ImageIO.getImageReaders(in);
            if (!it.hasNext()) return null;
            javax.imageio.ImageReader r = it.next();
            try {
                r.setInput(in, true, true);
                int w = r.getWidth(0), h = r.getHeight(0), big = Math.max(w, h);
                javax.imageio.ImageReadParam prm = r.getDefaultReadParam();
                int sub = Math.max(1, big / MAX_PICTURE);          // read every 2nd / 3rd ... pixel
                if (sub > 1) prm.setSourceSubsampling(sub, sub, 0, 0);
                BufferedImage img = r.read(0, prm);
                int iw = img.getWidth(), ih = img.getHeight(), ibig = Math.max(iw, ih);
                if (ibig > MAX_PICTURE) {
                    double k = MAX_PICTURE / (double) ibig;
                    img = scaleTo(img, Math.max(1, (int) Math.round(iw * k)), Math.max(1, (int) Math.round(ih * k)));
                }
                return img;
            } finally { r.dispose(); }
        }
    }

    public static BufferedImage image(String file) {
        BufferedImage img = CACHE.get(file);
        if (img != null) return img;
        try { img = readSmall(root().resolve("images").resolve(file).toFile()); } catch (Exception ignored) {}
        if (img == null) {
            img = new BufferedImage(400, 400, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setColor(GRAY_L); g.fillRect(0, 0, 400, 400);
            g.setColor(GRAY); g.setFont(new Font("SansSerif", Font.BOLD, 28));
            g.drawString("Missing: " + file, 40, 200);
            g.dispose();
        }
        CACHE.put(file, img);
        return img;
    }

    private static List<String> PICS;
    /** File names of every picture in the images folder (jpg / png), sorted. */
    public static synchronized List<String> pictureFiles() {
        if (PICS == null) {
            List<String> l = new ArrayList<>();
            try (java.util.stream.Stream<Path> s = Files.list(root().resolve("images"))) {
                s.map(p -> p.getFileName().toString()).filter(n -> n.toLowerCase().matches(".*\\.(jpg|jpeg|png)")).sorted().forEach(l::add);
            } catch (Exception ignored) {}
            if (l.isEmpty()) l.add("play.jpg");
            PICS = l;
        }
        return PICS;
    }
    /** n different random pictures for decoration (the wide chair photo is left out of the round frames). */
    public static List<String> randomPictures(int n) {
        List<String> l = new ArrayList<>(pictureFiles());
        l.removeIf(f -> f.startsWith("song-"));   // song covers only appear with their song
        if (l.size() > n) l.remove("chair.jpg");
        java.util.Collections.shuffle(l);
        return new ArrayList<>(l.subList(0, Math.min(n, l.size())));
    }

    private static BufferedImage step(BufferedImage src, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, w, h, null);
        g.dispose();
        return out;
    }
    public static BufferedImage scaleTo(BufferedImage src, int w, int h) {
        BufferedImage cur = src;
        int cw = src.getWidth(), ch = src.getHeight();
        while (cw / 2 >= w && ch / 2 >= h) { cw /= 2; ch /= 2; cur = step(cur, cw, ch); }
        return step(cur, w, h);
    }
    /** Recorta al centro en cuadrado y escala. */
    public static BufferedImage square(BufferedImage src, int size, boolean gray) {
        int s = Math.min(src.getWidth(), src.getHeight());
        BufferedImage sq = src.getSubimage((src.getWidth() - s) / 2, (src.getHeight() - s) / 2, s, s);
        BufferedImage out = scaleTo(sq, size, size);
        if (gray) {
            for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
                int argb = out.getRGB(x, y);
                int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
                int v = (int) (0.3 * r + 0.59 * g + 0.11 * b);
                v = 150 + v / 3;
                out.setRGB(x, y, (argb & 0xFF000000) | (v << 16) | (v << 8) | v);
            }
        }
        return out;
    }

    // ---------- Fondo degradado con burbujas ----------
    public static class Gradient extends JPanel {
        private final Color a, b; private final boolean bubbles;
        public Gradient(Color a, Color b, boolean bubbles) { this.a = a; this.b = b; this.bubbles = bubbles; setLayout(new BorderLayout()); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            int w = getWidth(), h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, a, w, h, b));
            g2.fillRect(0, 0, w, h);
            if (bubbles) {
                double[][] c = {{0.08, 0.15, 0.22}, {0.92, 0.1, 0.14}, {0.5, 0.95, 0.25}, {0.97, 0.8, 0.2}, {0.02, 0.85, 0.12}, {0.7, 0.4, 0.07}};
                for (double[] d : c) {
                    int r = (int) (d[2] * Math.min(w, h));
                    g2.setColor(new Color(255, 255, 255, 22));
                    g2.fillOval((int) (d[0] * w) - r, (int) (d[1] * h) - r, r * 2, r * 2);
                }
            }
            g2.dispose();
        }
    }

    // ---------- Tarjeta blanca con "profundidad" ----------
    public static class Card extends JPanel {
        public Color fill = Color.WHITE, edge = GRAY_L; public int arc = px(28), depth = px(6);
        public Card(int pad) {
            setOpaque(false);
            setBorder(new EmptyBorder(pad, pad, pad + depth, pad));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            int w = getWidth(), h = getHeight();
            g2.setColor(edge); g2.fillRoundRect(0, depth, w, h - depth, arc, arc);
            g2.setColor(fill); g2.fillRoundRect(0, 0, w, h - depth, arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Panel con esquinas redondeadas y degradado horizontal. */
    public static class RoundGradient extends JPanel {
        private final Color a, b; private final int arc;
        public RoundGradient(Color a, Color b, int arc) { this.a = a; this.b = b; this.arc = arc; setOpaque(false); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            g2.setPaint(new GradientPaint(0, 0, a, getWidth(), getHeight(), b));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.setColor(new Color(255, 255, 255, 30));
            g2.fillOval(-getHeight() / 3, -getHeight() / 2, getHeight(), getHeight());
            g2.fillOval(getWidth() / 2, getHeight() / 2, getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // ---------- Botón 3D estilo app de idiomas ----------
    public static class Btn extends JButton {
        public Color face, edge, textColor;
        public boolean outline;
        public int arc = px(18), depth = px(5);
        private boolean hover, press;

        public Btn(String text, Color face, Color edge, Color textColor) {
            super(text);
            this.face = face; this.edge = edge; this.textColor = textColor;
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false);
            setMargin(new Insets(0, 0, 0, 0));
            setFont(font(18, true));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                @Override public void mouseExited(MouseEvent e) { hover = false; press = false; repaint(); }
                @Override public void mousePressed(MouseEvent e) { press = true; repaint(); }
                @Override public void mouseReleased(MouseEvent e) { press = false; repaint(); }
            });
        }
        public void setColors(Color f, Color e, Color t) { face = f; edge = e; textColor = t; repaint(); }

        @Override public Dimension getPreferredSize() {
            if (isPreferredSizeSet()) return super.getPreferredSize();
            FontMetrics fm = getFontMetrics(getFont());
            Icon ic = getIcon();
            boolean hasText = getText() != null && !getText().isEmpty();
            int iw = ic == null ? 0 : ic.getIconWidth() + (hasText ? px(10) : 0);
            int ih = ic == null ? 0 : ic.getIconHeight();
            return new Dimension(fm.stringWidth(getText()) + iw + px(48), Math.max(fm.getHeight(), ih) + px(24) + depth);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            int w = getWidth(), h = getHeight();
            boolean en = isEnabled();
            Color f = en ? face : GRAY_L, e = en ? edge : GRAY_D, t = en ? textColor : new Color(0xAFAFAF);
            if (en && hover) f = mix(f, Color.WHITE, 0.15);
            int d = depth, top = (press && en) ? d : 0;
            g2.setColor(e); g2.fillRoundRect(0, d, w, h - d, arc, arc);
            g2.setColor(f); g2.fillRoundRect(0, top, w, h - d, arc, arc);
            if (outline) {
                g2.setColor(e); g2.setStroke(new BasicStroke(px(2)));
                g2.drawRoundRect(1, top + 1, w - 2, h - d - 2, arc, arc);
            }
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            Icon ic = getIcon();
            String txt = getText() == null ? "" : getText();
            int iw = ic == null ? 0 : ic.getIconWidth() + (txt.isEmpty() ? 0 : px(10));
            int total = iw + fm.stringWidth(txt);
            int x = (w - total) / 2, cy = top + (h - d) / 2;
            if (ic != null) { ic.paintIcon(this, g2, x, cy - ic.getIconHeight() / 2); x += iw; }
            g2.setColor(t);
            g2.drawString(txt, x, cy + (fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    // ---------- Campos de texto redondeados ----------
    private static void paintFieldBg(JTextComponent c, Graphics g) {
        Graphics2D g2 = aa(g);
        int w = c.getWidth(), h = c.getHeight(), arc = px(18);
        g2.setColor(new Color(0xF4F6FA)); g2.fillRoundRect(0, 0, w, h, arc, arc);
        g2.setColor(c.hasFocus() ? BLUE : GRAY_L); g2.setStroke(new BasicStroke(px(2)));
        g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);
        g2.dispose();
    }
    private static void paintHint(JTextComponent c, Graphics g, String hint, boolean empty) {
        if (!empty) return;
        Graphics2D g2 = aa(g);
        g2.setColor(new Color(0xA9AFBB)); g2.setFont(c.getFont());
        FontMetrics fm = g2.getFontMetrics();
        Insets in = c.getInsets();
        g2.drawString(hint, in.left, (c.getHeight() + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
    }
    private static void styleField(JTextComponent c) {
        c.setOpaque(false);
        c.setFont(font(18, false));
        c.setForeground(INK);
        c.setCaretColor(BLUE_D);
        c.setBorder(new EmptyBorder(px(12), px(18), px(12), px(18)));
        c.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { c.repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent e) { c.repaint(); }
        });
    }
    public static class Field extends JTextField {
        private final String hint;
        public Field(String hint) { this.hint = hint; styleField(this); }
        @Override protected void paintComponent(Graphics g) {
            paintFieldBg(this, g); super.paintComponent(g); paintHint(this, g, hint, getText().isEmpty());
        }
    }
    public static class Pass extends JPasswordField {
        private final String hint;
        public Pass(String hint) { this.hint = hint; styleField(this); }
        @Override protected void paintComponent(Graphics g) {
            paintFieldBg(this, g); super.paintComponent(g); paintHint(this, g, hint, getPassword().length == 0);
        }
    }

    // ---------- Barra de progreso ----------
    public static class Bar extends JComponent {
        private double value; private Color color; private final Color track = GRAY_L;
        private Timer anim;
        public Bar(Color color) { this.color = color; setPreferredSize(new Dimension(px(200), px(18))); }
        public void setValue(double v) { value = Math.max(0, Math.min(1, v)); repaint(); }
        public void animateTo(double target) {
            if (anim != null) anim.stop();
            final double goal = Math.max(0, Math.min(1, target));
            anim = new Timer(15, e -> {
                value += (goal - value) * 0.18;
                if (Math.abs(goal - value) < 0.002) { value = goal; ((Timer) e.getSource()).stop(); }
                repaint();
            });
            anim.start();
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            int w = getWidth(), h = getHeight();
            g2.setColor(track); g2.fillRoundRect(0, 0, w, h, h, h);
            int fw = (int) Math.max(value > 0 ? h : 0, w * value);
            if (fw > 0) {
                g2.setColor(color); g2.fillRoundRect(0, 0, fw, h, h, h);
                g2.setColor(new Color(255, 255, 255, 80));
                g2.fillRoundRect(h / 3, h / 5, Math.max(0, fw - h * 2 / 3), h / 4, h / 4, h / 4);
            }
            g2.dispose();
        }
    }

    // ---------- Imagen circular ----------
    public static class CircleImg extends JComponent {
        private final BufferedImage img; private final int size; private final Color ring; private final boolean locked;
        public CircleImg(BufferedImage src, int size, Color ring, boolean locked) {
            this.img = square(src, size, locked); this.size = size; this.ring = ring; this.locked = locked;
            Dimension d = new Dimension(size + px(12), size + px(12));
            setPreferredSize(d); setMinimumSize(d); setMaximumSize(d);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = aa(g);
            int off = (getWidth() - size) / 2, offY = (getHeight() - size) / 2, rw = px(5);
            g2.setColor(ring);
            g2.fillOval(off - rw, offY - rw, size + rw * 2, size + rw * 2);
            Shape old = g2.getClip();
            g2.setClip(new Ellipse2D.Double(off, offY, size, size));
            g2.drawImage(img, off, offY, null);
            g2.setClip(old);
            if (locked) {
                new VIcon(VIcon.Kind.LOCK, size / 3, new Color(0x777777), Color.WHITE).paintIcon(this, g2, off + size / 2 - size / 6, offY + size / 2 - size / 6);
            }
            g2.dispose();
        }
    }

    // ---------- Iconos dibujados ----------
    public static class VIcon implements Icon {
        public enum Kind { SPEAKER, LOCK, STAR, FLAME, BOLT, CHECK, CROSS, MIC }
        private final Kind kind; private final int size; private final Color c, c2;
        public VIcon(Kind kind, int size, Color c) { this(kind, size, c, Color.WHITE); }
        public VIcon(Kind kind, int size, Color c, Color c2) { this.kind = kind; this.size = size; this.c = c; this.c2 = c2; }
        @Override public int getIconWidth() { return size; }
        @Override public int getIconHeight() { return size; }
        @Override public void paintIcon(Component comp, Graphics g, int x, int y) {
            Graphics2D g2 = aa(g);
            g2.translate(x, y);
            double s = size;
            g2.setColor(c);
            switch (kind) {
                case SPEAKER: {
                    Path2D p = new Path2D.Double();
                    p.moveTo(.08 * s, .38 * s); p.lineTo(.26 * s, .38 * s); p.lineTo(.5 * s, .16 * s);
                    p.lineTo(.5 * s, .84 * s); p.lineTo(.26 * s, .62 * s); p.lineTo(.08 * s, .62 * s); p.closePath();
                    g2.fill(p);
                    g2.setStroke(new BasicStroke((float) (.08 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    double[] rs = {.18, .32, .46};
                    for (double r : rs) g2.draw(new Arc2D.Double(.5 * s - r * s * .5, .5 * s - r * s, r * s, 2 * r * s, -50, 100, Arc2D.OPEN));
                    break;
                }
                case LOCK: {
                    g2.setStroke(new BasicStroke((float) (.11 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new Arc2D.Double(.28 * s, .08 * s, .44 * s, .6 * s, 0, 180, Arc2D.OPEN));
                    g2.draw(new Line2D.Double(.28 * s, .38 * s, .28 * s, .5 * s));
                    g2.draw(new Line2D.Double(.72 * s, .38 * s, .72 * s, .5 * s));
                    g2.fill(new RoundRectangle2D.Double(.16 * s, .44 * s, .68 * s, .5 * s, .16 * s, .16 * s));
                    g2.setColor(c2);
                    g2.fill(new Ellipse2D.Double(.43 * s, .6 * s, .14 * s, .14 * s));
                    g2.fill(new Rectangle2D.Double(.47 * s, .68 * s, .06 * s, .12 * s));
                    break;
                }
                case STAR: {
                    Path2D p = new Path2D.Double();
                    for (int i = 0; i < 10; i++) {
                        double ang = Math.toRadians(-90 + i * 36), r = (i % 2 == 0) ? .48 : .21;
                        double px = .5 * s + Math.cos(ang) * r * s, py = .54 * s + Math.sin(ang) * r * s;
                        if (i == 0) p.moveTo(px, py); else p.lineTo(px, py);
                    }
                    p.closePath();
                    g2.fill(p);
                    g2.setStroke(new BasicStroke((float) (.07 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(p);
                    break;
                }
                case FLAME: {
                    Path2D p = flame(s, 1.0);
                    g2.fill(p);
                    g2.setColor(c2);
                    g2.fill(flame(s, 0.52));
                    break;
                }
                case BOLT: {
                    Path2D p = new Path2D.Double();
                    p.moveTo(.6 * s, .02 * s); p.lineTo(.2 * s, .56 * s); p.lineTo(.46 * s, .56 * s);
                    p.lineTo(.38 * s, .98 * s); p.lineTo(.8 * s, .4 * s); p.lineTo(.54 * s, .4 * s); p.closePath();
                    g2.fill(p);
                    g2.setStroke(new BasicStroke((float) (.05 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(p);
                    break;
                }
                case MIC: {
                    g2.fill(new RoundRectangle2D.Double(.36 * s, .06 * s, .28 * s, .52 * s, .28 * s, .28 * s));
                    g2.setStroke(new BasicStroke((float) (.08 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new Arc2D.Double(.24 * s, .26 * s, .52 * s, .46 * s, 180, 180, Arc2D.OPEN));
                    g2.draw(new Line2D.Double(.5 * s, .72 * s, .5 * s, .9 * s));
                    g2.draw(new Line2D.Double(.34 * s, .92 * s, .66 * s, .92 * s));
                    break;
                }
                case CHECK: {
                    g2.setStroke(new BasicStroke((float) (.15 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    Path2D p = new Path2D.Double();
                    p.moveTo(.16 * s, .54 * s); p.lineTo(.42 * s, .78 * s); p.lineTo(.86 * s, .24 * s);
                    g2.draw(p);
                    break;
                }
                case CROSS: {
                    g2.setStroke(new BasicStroke((float) (.15 * s), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.draw(new Line2D.Double(.2 * s, .2 * s, .8 * s, .8 * s));
                    g2.draw(new Line2D.Double(.8 * s, .2 * s, .2 * s, .8 * s));
                    break;
                }
            }
            g2.dispose();
        }
        private static Path2D flame(double s, double k) {
            Path2D p = new Path2D.Double();
            p.moveTo(.5, .02); p.curveTo(.56, .26, .9, .40, .85, .68);
            p.curveTo(.81, .90, .64, .98, .5, .98); p.curveTo(.36, .98, .19, .90, .15, .68);
            p.curveTo(.12, .46, .36, .32, .5, .02); p.closePath();
            AffineTransform at = new AffineTransform();
            at.scale(s, s);
            at.translate(.5, .98); at.scale(k, k); at.translate(-.5, -.98);
            p.transform(at);
            return p;
        }
    }

    /** Fila de 3 estrellas (llenas / vacías). */
    public static class Stars extends JComponent {
        private final int n, size;
        public Stars(int n, int size) {
            this.n = n; this.size = size;
            Dimension d = new Dimension(size * 3 + px(12), size + px(4));
            setPreferredSize(d); setMaximumSize(d); setMinimumSize(d);
        }
        @Override protected void paintComponent(Graphics g) {
            int gap = px(6), x = (getWidth() - (size * 3 + gap * 2)) / 2;
            for (int i = 0; i < 3; i++) {
                new VIcon(VIcon.Kind.STAR, size, i < n ? YELLOW : GRAY_L).paintIcon(this, g, x + i * (size + gap), 2);
            }
        }
    }

    /** Logo: dos globos de diálogo. */
    public static BufferedImage logo(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = aa(img.getGraphics());
        double s = size;
        g.setColor(BLUE_D);
        g.fill(new RoundRectangle2D.Double(.32 * s, .34 * s, .64 * s, .46 * s, .28 * s, .28 * s));
        Path2D t2 = new Path2D.Double(); t2.moveTo(.78 * s, .76 * s); t2.lineTo(.9 * s, .96 * s); t2.lineTo(.6 * s, .78 * s); t2.closePath(); g.fill(t2);
        g.setColor(GREEN);
        g.fill(new RoundRectangle2D.Double(.04 * s, .06 * s, .66 * s, .5 * s, .3 * s, .3 * s));
        Path2D t1 = new Path2D.Double(); t1.moveTo(.2 * s, .5 * s); t1.lineTo(.12 * s, .8 * s); t1.lineTo(.4 * s, .54 * s); t1.closePath(); g.fill(t1);
        g.setColor(Color.WHITE); g.setFont(new Font("Segoe UI", Font.BOLD, (int) (.3 * s)));
        FontMetrics fm = g.getFontMetrics();
        g.drawString("Hi!", (int) (.37 * s - fm.stringWidth("Hi!") / 2.0), (int) (.31 * s + fm.getAscent() / 2.6));
        g.setFont(new Font("Segoe UI", Font.BOLD, (int) (.17 * s))); fm = g.getFontMetrics();
        g.drawString("Hello", (int) (.64 * s - fm.stringWidth("Hello") / 2.0), (int) (.57 * s + fm.getAscent() / 2.6));
        g.dispose();
        return img;
    }
    public static JComponent logoComponent(int size) {
        BufferedImage img = logo(size * 2);
        JComponent c = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = aa(g);
                g2.drawImage(img, 0, 0, size, size, null);
                g2.dispose();
            }
        };
        Dimension d = new Dimension(size, size);
        c.setPreferredSize(d); c.setMinimumSize(d); c.setMaximumSize(d);
        return c;
    }

    /** Panel con scroll que ajusta su ancho al de la ventana. */
    public static class ScrollPanel extends JPanel implements Scrollable {
        public ScrollPanel() { setOpaque(false); }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return px(24); }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return px(200); }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
