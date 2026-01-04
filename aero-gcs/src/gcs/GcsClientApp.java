package gcs;

import gcs.model.UavState;
import gcs.network.TelemetryClient;
import gcs.ui.*;
import gcs.util.EnvLoader;
import javax.swing.*;
import java.awt.*;
import java.util.concurrent.atomic.AtomicReference;

public class GcsClientApp {
    public static void main(String[] args) {
        EnvLoader.load("aero-gcs/.env");
        AtomicReference<UavState> state = new AtomicReference<>(null);
        new TelemetryClient("localhost", 5005, state).start();

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("AERO-LINK | Ground Control Station");
            frame.getContentPane().setBackground(Color.BLACK);
            frame.setLayout(new BorderLayout());

            frame.add(new HeaderPanel(), BorderLayout.NORTH);

            JPanel mainDisplay = new JPanel(new BorderLayout());
            mainDisplay.setBackground(Color.BLACK);

            TelemetryPanel telemetry = new TelemetryPanel(state);
            telemetry.setPreferredSize(new Dimension(240, 0));

            PfdPanel pfd = new PfdPanel(state);
            pfd.setPreferredSize(new Dimension(300, 0));

            mainDisplay.add(telemetry, BorderLayout.WEST);
            mainDisplay.add(new RadarPanel(state), BorderLayout.CENTER);
            mainDisplay.add(pfd, BorderLayout.EAST);

            frame.add(mainDisplay, BorderLayout.CENTER);

            JPanel southContainer = new JPanel(new BorderLayout());
            southContainer.add(new ControlPanel(state), BorderLayout.CENTER);
            southContainer.add(new FooterPanel(), BorderLayout.SOUTH);

            frame.add(southContainer, BorderLayout.SOUTH);

            frame.setSize(1440, 900);
            frame.setLocationRelativeTo(null);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setVisible(true);

            new Timer(16, e -> frame.repaint()).start();
        });
    }
}