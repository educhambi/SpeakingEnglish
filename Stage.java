import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;

/** The picture / clue / sound / lyrics card on the left side of a lesson. */
class Stage extends JComponent {
    private enum Kind { NONE, IMAGE, TEXT, SOUND, LYRICS }
    private List<String> lyrics = new ArrayList<>();
    private int current = -1;
    private Kind kind = Kind.NONE;
    private BufferedImage img, scaled; private int sw, sh;
    private String main = "", small = "";
    private String caption = "", capSmall = "";
    private Runnable onClick;

    Stage() {
        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { if ((kind == Kind.SOUND || kind == Kind.IMAGE) && onClick != null) onClick.run(); }
        });
    }
    void showImage(BufferedImage i) { showImage(i, "", ""); }
    /** A picture with (optionally) the cue text in a card under it. */
    void showImage(BufferedImage i, String cap, String sm) {
        kind = Kind.IMAGE; img = i; scaled = null; onClick = null;
        caption = cap == null ? "" : cap.trim(); capSmall = sm == null ? "" : sm.trim();
        setCursor(Cursor.getDefaultCursor()); repaint();
    }
    /** Listening: the picture of the word (no text) with a speaker button on it; clicking the picture plays the sound again. */
    void showImageClickable(BufferedImage i, Runnable replay) {
        kind = Kind.IMAGE; img = i; scaled = null; caption = ""; capSmall = ""; onClick = replay;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); repaint();
    }
    void showText(String m, String s) { onClick = null; kind = Kind.TEXT; main = m; small = s; setCursor(Cursor.getDefaultCursor()); repaint(); }
    private BufferedImage cover, coverScaled; private int cw, ch;
    void showLyrics(List<String> l) { showLyrics(l, null); }
    /** The lyrics, with the cover of the song above them when there is one. */
    void showLyrics(List<String> l, BufferedImage c) { kind = Kind.LYRICS; lyrics = l; cover = c; coverScaled = null; current = -1; setCursor(Cursor.getDefaultCursor()); repaint(); }
    void highlight(int i) { current = i; repaint(); }
    void showSound(Runnable r) { kind = Kind.SOUND; onClick = r; setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); repaint(); }

    private static List<String> wrap(String text, FontMetrics fm, int maxW) {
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
        if (kind == Kind.NONE) return;
        Graphics2D g2 = Theme.aa(g);
        int pad = Theme.px(10), arc = Theme.px(34);
        if (kind == Kind.IMAGE && img != null) {
            int availW = getWidth() - pad * 2, availH = getHeight() - pad * 2 - Theme.px(8);
            // text card under the picture (only when the exercise has a cue text): shrink the font until it fits
            List<String> capLines = new ArrayList<>(), smLines = new ArrayList<>();
            int capH = 0, capFs = 30, smFs = 20, gap = Theme.px(14);
            if (!caption.isEmpty()) {
                int wrapW = Math.min(availW, Theme.px(440)) - Theme.px(36);
                for (capFs = 30; capFs >= 16; capFs -= 2) {
                    FontMetrics fm = g2.getFontMetrics(Theme.font(capFs, true));
                    capLines = wrap(caption, fm, wrapW);
                    capH = capLines.size() * fm.getHeight() + Theme.px(24);
                    smLines = new ArrayList<>();
                    if (!capSmall.isEmpty()) {
                        smFs = Math.max(13, capFs - 8);
                        FontMetrics f2 = g2.getFontMetrics(Theme.font(smFs, false));
                        smLines = wrap(capSmall, f2, wrapW);
                        capH += smLines.size() * f2.getHeight() + Theme.px(6);
                    }
                    if (capH <= availH * 0.34) break;
                }
            } else gap = 0;
            int maxW = availW, maxH = availH - capH - gap;
            double k = Math.min(maxW / (double) img.getWidth(), maxH / (double) img.getHeight());
            int w = Math.max(10, (int) (img.getWidth() * k)), h = Math.max(10, (int) (img.getHeight() * k));
            if (scaled == null || sw != w || sh != h) { scaled = Theme.scaleTo(img, w, h); sw = w; sh = h; }
            int x = (getWidth() - w) / 2, y = (getHeight() - (h + gap + capH) - Theme.px(8)) / 2;
            if (capH > 0) {
                int cw = Math.max(w + 8, Math.min(availW, Theme.px(440))), cx = (getWidth() - cw) / 2, cy = y + h + gap;
                int carc = Theme.px(26);
                g2.setColor(Theme.GRAY_L);
                g2.fill(new RoundRectangle2D.Double(cx, cy + Theme.px(6), cw, capH, carc, carc));
                g2.setColor(Color.WHITE);
                g2.fill(new RoundRectangle2D.Double(cx, cy, cw, capH, carc, carc));
                FontMetrics fm = g2.getFontMetrics(Theme.font(capFs, true));
                int tot = capLines.size() * fm.getHeight(), smH = 0;
                FontMetrics f2 = g2.getFontMetrics(Theme.font(smFs, false));
                if (!smLines.isEmpty()) smH = smLines.size() * f2.getHeight() + Theme.px(6);
                int ty = cy + (capH - tot - smH) / 2 + fm.getAscent();
                g2.setFont(Theme.font(capFs, true)); g2.setColor(Theme.INK);
                for (String l : capLines) { g2.drawString(l, cx + (cw - fm.stringWidth(l)) / 2, ty); ty += fm.getHeight(); }
                if (!smLines.isEmpty()) {
                    ty = ty - fm.getHeight() + fm.getDescent() + Theme.px(6) + f2.getAscent();   // baseline of the first small line
                    g2.setFont(Theme.font(smFs, false)); g2.setColor(Theme.GRAY);
                    for (String l : smLines) { g2.drawString(l, cx + (cw - f2.stringWidth(l)) / 2, ty); ty += f2.getHeight(); }
                }
            }
            g2.setColor(Theme.GRAY_L);
            g2.fill(new RoundRectangle2D.Double(x - 4, y - 4 + Theme.px(8), w + 8, h + 8, arc + 8, arc + 8));
            g2.setColor(Color.WHITE);
            g2.fill(new RoundRectangle2D.Double(x - 4, y - 4, w + 8, h + 8, arc + 8, arc + 8));
            g2.setClip(new RoundRectangle2D.Double(x, y, w, h, arc, arc));
            g2.drawImage(scaled, x, y, null);
            g2.setClip(null);
            if (onClick != null) {                                   // speaker badge: "tap to listen again"
                int d = Theme.px(66), bx = x + w - d - Theme.px(14), by = y + h - d - Theme.px(14);
                g2.setColor(Theme.BLUE_D); g2.fill(new Ellipse2D.Double(bx, by + Theme.px(5), d, d));
                g2.setColor(Theme.BLUE);   g2.fill(new Ellipse2D.Double(bx, by, d, d));
                new Theme.VIcon(Theme.VIcon.Kind.SPEAKER, d / 2, Color.WHITE).paintIcon(this, g2, bx + d / 4, by + d / 4);
            }
            g2.dispose();
            return;
        }
        // card for text / sound
        int size = Math.min(getWidth() - pad * 2, getHeight() - pad * 2 - Theme.px(8));
        int x = (getWidth() - size) / 2, y = (getHeight() - size - Theme.px(8)) / 2;
        g2.setColor(Theme.GRAY_L);
        g2.fill(new RoundRectangle2D.Double(x, y + Theme.px(8), size, size, arc, arc));
        g2.setColor(kind == Kind.SOUND ? Theme.BLUE_L : Color.WHITE);
        g2.fill(new RoundRectangle2D.Double(x, y, size, size, arc, arc));
        if (kind == Kind.LYRICS) {
            // a window of lines that follows the line being sung (7 lines; fewer when the cover takes the top of the card)
            int n = lyrics.size();
            g2.setFont(Theme.font(26, true));
            FontMetrics fm = g2.getFontMetrics();
            int lineH = fm.getHeight() + Theme.px(14);
            int top = y;
            if (cover != null) {
                int gap = Theme.px(14), maxCh = (int) (size * 0.40), maxCw = size - gap * 2;
                double k = Math.min(maxCw / (double) cover.getWidth(), maxCh / (double) cover.getHeight());
                int w = Math.max(10, (int) (cover.getWidth() * k)), h = Math.max(10, (int) (cover.getHeight() * k));
                if (coverScaled == null || cw != w || ch != h) { coverScaled = Theme.scaleTo(cover, w, h); cw = w; ch = h; }
                int cx = x + (size - w) / 2, cy = y + gap;
                g2.setClip(new RoundRectangle2D.Double(cx, cy, w, h, Theme.px(20), Theme.px(20)));
                g2.drawImage(coverScaled, cx, cy, null);
                g2.setClip(null);
                top = cy + h + gap / 2;
            }
            int areaH = y + size - top;
            int shown = Math.min(n, cover == null ? 7 : Math.min(7, Math.max(3, areaH / lineH)));
            int first = Math.max(0, Math.min((current < 0 ? 0 : current) - (cover == null ? 2 : shown / 2), n - shown));
            int yy = top + (areaH - shown * lineH) / 2 + fm.getAscent();
            for (int i = first; i < first + shown; i++) {
                boolean on = i == current;
                String t = lyrics.get(i);
                int fs = on ? 30 : 24;
                g2.setFont(Theme.font(fs, true));
                FontMetrics f2 = g2.getFontMetrics();
                while (f2.stringWidth(t) > size - Theme.px(36) && fs > 12) {   // shrink the font, never cut the words
                    fs--; g2.setFont(Theme.font(fs, true)); f2 = g2.getFontMetrics();
                }
                g2.setColor(on ? Theme.GREEN_T : (current < 0 ? Theme.INK : Theme.GRAY));
                g2.drawString(t, x + (size - f2.stringWidth(t)) / 2, yy);
                yy += lineH;
            }
            g2.dispose();
            return;
        }
        if (kind == Kind.SOUND) {
            int d = size / 2, cx = x + size / 2, cy = y + size / 2 - Theme.px(14);
            g2.setColor(Theme.BLUE_D); g2.fill(new Ellipse2D.Double(cx - d / 2.0, cy - d / 2.0 + Theme.px(8), d, d));
            g2.setColor(Theme.BLUE);   g2.fill(new Ellipse2D.Double(cx - d / 2.0, cy - d / 2.0, d, d));
            int is = d / 2;
            new Theme.VIcon(Theme.VIcon.Kind.SPEAKER, is, Color.WHITE).paintIcon(this, g2, cx - is / 2, cy - is / 2);
            g2.setColor(Theme.BLUE_D); g2.setFont(Theme.font(20, true));
            String cap = "Tap to listen again";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(cap, x + (size - fm.stringWidth(cap)) / 2, cy + d / 2 + Theme.px(52));
        } else {
            int fs = main.length() <= 18 ? 44 : main.length() <= 40 ? 34 : 28;
            g2.setFont(Theme.font(fs, true));
            FontMetrics fm = g2.getFontMetrics();
            List<String> lines = wrap(main, fm, size - Theme.px(60));
            FontMetrics fs2 = null;
            int lineH = fm.getHeight();
            int blockH = lines.size() * lineH;
            g2.setFont(Theme.font(20, false));
            List<String> sm = small.isEmpty() ? new ArrayList<>() : wrap(small, g2.getFontMetrics(), size - Theme.px(60));
            int smH = sm.size() * g2.getFontMetrics().getHeight() + (sm.isEmpty() ? 0 : Theme.px(18));
            int yy = y + (size - blockH - smH) / 2 + fm.getAscent();
            g2.setFont(Theme.font(fs, true)); g2.setColor(Theme.INK);
            for (String l : lines) { g2.drawString(l, x + (size - fm.stringWidth(l)) / 2, yy); yy += lineH; }
            g2.setFont(Theme.font(20, false)); g2.setColor(Theme.GRAY);
            FontMetrics f2 = g2.getFontMetrics();
            yy += Theme.px(10);
            for (String l : sm) { g2.drawString(l, x + (size - f2.stringWidth(l)) / 2, yy); yy += f2.getHeight(); }
        }
        g2.dispose();
    }
}
