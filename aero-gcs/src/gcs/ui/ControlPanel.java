package gcs.ui;

import gcs.network.CommandSender;
import gcs.model.UavState;
import javax.swing.*;
import java.awt.*;
import java.util.concurrent.atomic.AtomicReference;

public class ControlPanel extends JPanel {
    public ControlPanel(AtomicReference<UavState> state) {
        setLayout(new GridLayout(1, 3, 10, 0)); // 3 Eşit Bölme
        setBackground(new Color(15, 15, 15));
        setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));

        JPanel missionBox = new JPanel(new BorderLayout());
        missionBox.setOpaque(false);
        missionBox.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(Color.GRAY), "[ MISSION LIST ]", 0, 0, null, Color.WHITE));

        JTextArea missionList = new JTextArea("ACTIVE WAYPOINTS:\n- STARTING ENGINE\n- WAIT FOR TAKEOFF...");
        missionList.setBackground(new Color(5, 5, 5));
        missionList.setForeground(Color.YELLOW);
        missionList.setFont(new Font("Monospaced", Font.PLAIN, 12));
        missionBox.add(new JScrollPane(missionList));

        JPanel buttonBox = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 40));
        buttonBox.setOpaque(false);

        JButton takeoff = new JButton("TAKEOFF");
        JButton stabilize = new JButton("STABILIZE");
        JButton rtb = new JButton("RTB");
        JButton stall = new JButton("FORCE STALL"); stall.setBackground(new Color(150, 0, 0)); stall.setForeground(Color.WHITE);

        takeoff.addActionListener(e -> CommandSender.sendCommand("localhost", 5006, "TAKEOFF:3000:75"));
        stabilize.addActionListener(e -> CommandSender.sendCommand("localhost", 5006, "TURN:0.0"));
        rtb.addActionListener(e -> CommandSender.sendCommand("localhost", 5006, "RTB"));
        stall.addActionListener(e -> CommandSender.sendCommand("localhost", 5006, "STALL"));

        buttonBox.add(takeoff); buttonBox.add(stabilize); buttonBox.add(rtb); buttonBox.add(stall);

        ConsolePanel console = new ConsolePanel();

        add(missionBox);
        add(buttonBox);
        add(console);
    }
}