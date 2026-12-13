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

/** Microphone indicator (pulses while listening). */
class MicDot extends JComponent {
    enum State { IDLE, LISTENING, OK, BAD }
    private State st = State.IDLE;
    private double phase;

    MicDot() {
        Dimension d = new Dimension(Theme.px(70), Theme.px(70));
        setPreferredSize(d); setMinimumSize(d); setMaximumSize(d);
        new javax.swing.Timer(40, e -> { phase += 0.18; if (st == State.LISTENING && isShowing()) repaint(); }).start();
    }
    void set(State s) { st = s; repaint(); }

    @Override protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        int w = getWidth(), h = getHeight(), core = Theme.px(50);
        int cx = w / 2, cy = h / 2;
        Color c = st == State.LISTENING ? Theme.RED : st == State.OK ? Theme.GREEN
                : st == State.BAD ? Theme.ORANGE : Theme.GRAY_D;
        if (st == State.LISTENING) {
            double k = (Math.sin(phase) + 1) / 2;
            int r = (int) (core / 2 + k * Theme.px(11));
            g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), (int) (90 - 60 * k)));
            g2.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        }
        g2.setColor(c);
        g2.fill(new Ellipse2D.Double(cx - core / 2.0, cy - core / 2.0, core, core));
        int is = Theme.px(30);
        Theme.VIcon.Kind kind = st == State.OK ? Theme.VIcon.Kind.CHECK : Theme.VIcon.Kind.MIC;
        new Theme.VIcon(kind, is, Color.WHITE).paintIcon(this, g2, cx - is / 2, cy - is / 2);
        g2.dispose();
    }
}
