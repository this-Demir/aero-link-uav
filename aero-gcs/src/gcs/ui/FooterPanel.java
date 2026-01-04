package gcs.ui;

import javax.swing.*;
import java.awt.*;
import java.lang.management.ManagementFactory;
import com.sun.management.OperatingSystemMXBean;

public class FooterPanel extends JPanel {
    private final JLabel cpuLabel = new JLabel("CPU: 0%");
    private final JLabel netLabel = new JLabel("NET: 120 kbps");

    public FooterPanel() {
        setLayout(new FlowLayout(FlowLayout.RIGHT, 20, 5));
        setBackground(new Color(25, 25, 25));
        setPreferredSize(new Dimension(0, 30));

        cpuLabel.setForeground(Color.LIGHT_GRAY);
        cpuLabel.setFont(new Font("Monospaced", Font.PLAIN, 11));
        netLabel.setForeground(Color.LIGHT_GRAY);
        netLabel.setFont(new Font("Monospaced", Font.PLAIN, 11));

        add(new JLabel("VULKAN VIEW: DISABLED") {{ setForeground(Color.GRAY); setFont(new Font("Monospaced", Font.PLAIN, 11)); }});
        add(cpuLabel);
        add(netLabel);

        new Timer(1000, e -> {
            OperatingSystemMXBean osBean = ManagementFactory.getPlatformMXBean(OperatingSystemMXBean.class);
            double load = osBean.getCpuLoad() * 100;
            cpuLabel.setText(String.format("CPU: %.1f%%", load));
        }).start();
    }
}