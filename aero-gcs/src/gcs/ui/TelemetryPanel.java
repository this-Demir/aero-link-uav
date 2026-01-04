package gcs.ui;

import gcs.model.UavState;
import javax.swing.*;
import java.awt.*;
import java.util.concurrent.atomic.AtomicReference;

/**
 * TelemetryPanel
 */
public class TelemetryPanel extends JPanel {
    private final AtomicReference<UavState> uavState;

    public TelemetryPanel(AtomicReference<UavState> state) {
        this.uavState = state;
        this.setBackground(new Color(10, 10, 10));
        this.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Color.GRAY), "[ TELEMETRY DATA ]",
                0, 0, null, Color.WHITE));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        UavState s = uavState.get();
        if (s == null) {
            drawNoSignal(g2);
            return;
        }

        g2.setFont(new Font("Monospaced", Font.BOLD, 15));
        int x = 20;
        int y = 45;
        int gap = 24;

        // --- SECTION 1: FLIGHT PERFORMANCE (Green) ---
        g2.setColor(new Color(0, 255, 0));
        g2.drawString(String.format("ALT (ft)  : [%8.1f]", s.altitudeFeet()), x, y);
        g2.drawString(String.format("SPD (kts)  : [%8.1f]", s.airSpeedKnots()), x, y += gap);
        g2.drawString(String.format("V/S (fps)  : [%+8.1f]", s.verticalSpeedFps()), x, y += gap);

        y += 15; // Ayırıcı boşluk

        // --- SECTION 2: NAVIGATION & GPS (Cyan) ---
        g2.setColor(new Color(0, 255, 255));
        g2.drawString(String.format("LAT (gps)  : [%10.6f]", s.latitude()), x, y += gap);
        g2.drawString(String.format("LON (gps)  : [%10.6f]", s.longitude()), x, y += gap);
        g2.drawString(String.format("HDG (deg)  : [%8.1f]", s.heading()), x, y += gap);

        y += 15;

        // --- SECTION 3: SYSTEM & FUEL (Orange) ---
        g2.setColor(new Color(255, 140, 0));
        double fuelPct = s.fuelRemainingKg();
        g2.drawString(String.format("FUEL       : [%s]", generateFuelBar(fuelPct)), x, y += gap);
        g2.drawString(String.format("WGT (kg)   : [%8.1f]", s.currentWeightKg()), x, y += gap);

        y += 15;

        // TODO --- SECTION 4: WIND STATUS (Yellow) ---
        g2.setColor(Color.YELLOW);
        g2.drawString("WIND VECTOR (N-T-L-R):", x, y += gap);
        g2.setFont(new Font("Monospaced", Font.PLAIN, 13));
        g2.drawString("  N: 08.4 kts   L: 0.0 kts", x, y += gap);
        g2.drawString("  T: 02.1 kts   R: 0.0 kts", x, y += gap);
    }

    private String generateFuelBar(double pct) {
        int filled = (int) (pct / 10);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            if (i < filled) sb.append("#");
            else sb.append("-");
        }
        return sb.toString() + String.format(" %2.0f%%", pct);
    }

    private void drawNoSignal(Graphics2D g2) {
        g2.setColor(Color.RED);
        g2.setFont(new Font("Monospaced", Font.BOLD, 20));
        g2.drawString("DATA LINK LOST", 40, getHeight() / 2);
    }
}