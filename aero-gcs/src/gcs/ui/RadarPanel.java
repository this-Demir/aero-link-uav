package gcs.ui;

import gcs.model.UavState;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public class RadarPanel extends JPanel {
    private final AtomicReference<UavState> uavState;
    private final List<Point2D.Double> trail = new ArrayList<>();
    // Ölçek düşürüldü: Daha geniş bir alan görünür
    private static final double SCALE = 8000.0;
    private Image mapImage;

    public RadarPanel(AtomicReference<UavState> state) {
        this.uavState = state;
        this.setBackground(Color.BLACK);
        // mapImage = new ImageIcon("assets/satellite_view.png").getImage();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);


        if (mapImage != null) {
            g2.drawImage(mapImage, 0, 0, getWidth(), getHeight(), null);
        } else {
            g2.setColor(new Color(30, 30, 30));
            for(int i=0; i<getWidth(); i+=100) g2.drawLine(i, 0, i, getHeight());
            for(int i=0; i<getHeight(); i+=100) g2.drawLine(0, i, getWidth(), i);
        }

        UavState s = uavState.get();
        if (s == null) return;

        int cx = getWidth() / 2;
        int cy = getHeight() / 2;


        g2.translate(cx + (s.longitude() * SCALE), cy - (s.latitude() * SCALE));
        g2.rotate(Math.toRadians(s.heading()));

        g2.setColor(Color.CYAN);
        g2.fillPolygon(new int[]{0, -12, 12}, new int[]{-18, 10, 10}, 3);
        g2.setColor(Color.WHITE);
        g2.drawPolygon(new int[]{0, -12, 12}, new int[]{-18, 10, 10}, 3);
    }
}