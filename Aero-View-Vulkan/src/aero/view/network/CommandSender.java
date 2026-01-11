package aero.view.network;


import aero.view.security.CryptoEngine;

import java.io.PrintWriter;
import java.net.Socket;

/**
 * Utility to send encrypted commands to the drone's Command Link.
 */
public class CommandSender {
    public static void sendCommand(String host, int port, String command) {
        new Thread(() -> {
            try (Socket socket = new Socket(host, port);
                 PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

                String encrypted = CryptoEngine.encrypt(command);
                out.println(encrypted);
                System.out.println("[GCS] Encrypted Command Sent: " + command);

            } catch (Exception e) {
                System.err.println("Failed to send command: " + e.getMessage());
            }
        }).start();
    }
}