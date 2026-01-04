package gcs.ui;

import javax.swing.*;
import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class HeaderPanel extends JPanel {
    public HeaderPanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(30, 30, 30));
        setPreferredSize(new Dimension(0, 40));
        setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, Color.DARK_GRAY));

        JLabel title = new JLabel("  AERO-SYNCHRON GCS v1.0 | ENCRYPTED DATA LINK: ACTIVE");
        title.setForeground(new Color(0, 255, 0));
        title.setFont(new Font("Monospaced", Font.BOLD, 14));

        JLabel timeLabel = new JLabel();
        timeLabel.setForeground(Color.WHITE);
        timeLabel.setFont(new Font("Monospaced", Font.BOLD, 14));

        new Timer(1000, e -> {
            timeLabel.setText(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "  ");
        }).start();

        add(title, BorderLayout.WEST);
        add(timeLabel, BorderLayout.EAST);
    }
}