package gcs.ui;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ConsolePanel extends JPanel {
    private final JTextPane logArea = new JTextPane();
    private final JScrollPane scrollPane;
    private final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss");

    public ConsolePanel() {
        setLayout(new BorderLayout());
        setBackground(Color.BLACK);
        setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(Color.GRAY), "[ SYSTEM CONSOLE LOGS ]",
                0, 0, null, Color.WHITE));

        logArea.setBackground(new Color(5, 5, 5));
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 13));

        scrollPane = new JScrollPane(logArea);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setBackground(Color.BLACK);

        add(scrollPane, BorderLayout.CENTER);

        addLog("GCS System initialized. Waiting for Uplink...", "INFO");
    }

    public void addLog(String message, String type) {
        SwingUtilities.invokeLater(() -> {
            String timestamp = "[" + LocalTime.now().format(timeFormatter) + "] ";
            Color color = switch (type.toUpperCase()) {
                case "WARN"  -> Color.YELLOW;
                case "ERROR" -> Color.RED;
                case "CMD"   -> new Color(0, 150, 255);
                case "TELEM" -> new Color(150, 150, 150);
                default      -> new Color(0, 255, 0);
            };

            appendColoredText(timestamp + type + ": " + message + "\n", color);
        });
    }

    private void appendColoredText(String text, Color color) {
        StyledDocument doc = logArea.getStyledDocument();
        SimpleAttributeSet style = new SimpleAttributeSet();
        StyleConstants.setForeground(style, color);
        try {
            doc.insertString(doc.getLength(), text, style);
            logArea.setCaretPosition(doc.getLength());
        } catch (BadLocationException e) {
            e.printStackTrace();
        }
    }
}