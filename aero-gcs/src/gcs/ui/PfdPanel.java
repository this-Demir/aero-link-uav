package gcs.ui;

import gcs.model.UavState;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.util.concurrent.atomic.AtomicReference;

/**
 * "Artificial Horizon"
 */
public class PfdPanel extends JPanel {
    private final AtomicReference<UavState> uavState;
    private static final int PITCH_SENSITIVITY = 10;

    public PfdPanel(AtomicReference<UavState> state) {
        this.uavState = state;
        this.setBackground(new Color(15, 15, 15));
        this.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Color.GRAY), "[ ATTITUDE (3D) ]",
                0, 0, null, Color.WHITE));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        UavState s = uavState.get();
        if (s == null) return;

        int cx = getWidth() / 2;
        int cy = getHeight() / 2;

        drawArtificialHorizon(g2, s, cx, cy);
    }

    private void drawArtificialHorizon(Graphics2D g2, UavState s, int cx, int cy) {
        AffineTransform old = g2.getTransform();
        g2.translate(cx, cy);

        g2.rotate(Math.toRadians(s.roll()));
        int pitchOffset = (int) (s.pitch() * PITCH_SENSITIVITY);


        g2.setColor(new Color(0, 150, 255, 100));
        g2.fillRect(-500, -500 + pitchOffset, 1000, 500);

        g2.setColor(new Color(100, 70, 40, 100));
        g2.fillRect(-500, pitchOffset, 1000, 500);

        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(2));
        g2.drawLine(-150, pitchOffset, 150, pitchOffset);

        for (int i = -30; i <= 30; i += 10) {
            if (i == 0) continue;
            int y = pitchOffset - (i * PITCH_SENSITIVITY);
            int len = (i % 20 == 0) ? 60 : 30;
            g2.drawLine(-len, y, len, y);
            g2.setFont(new Font("Monospaced", Font.PLAIN, 10));
            g2.drawString(String.valueOf(i), len + 5, y + 5);
        }

        g2.setTransform(old);

        g2.setColor(Color.YELLOW);
        g2.setStroke(new BasicStroke(4));
        g2.drawLine(cx - 80, cy, cx - 20, cy);
        g2.drawLine(cx + 20, cy, cx + 80, cy);
        g2.drawRect(cx - 5, cy - 5, 10, 10);
    }
}