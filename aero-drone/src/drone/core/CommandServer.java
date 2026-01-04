package drone.core;

import drone.security.CryptoEngine;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * Listens for incoming commands from the GCS and routes them to the Physics Engine.
 * Uses AES encryption for secure Command Link.
 */
public class CommandServer {
    private final int port;
    private final PhysicsEngine engine;

    public CommandServer(int port, PhysicsEngine engine) {
        this.port = port;
        this.engine = engine;
    }

    public void start() {
        new Thread(() -> {
            try (ServerSocket serverSocket = new ServerSocket(port)) {
                System.out.println("Command Link active on port: " + port);
                while (true) {
                    try (Socket socket = serverSocket.accept();
                         BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                        String encryptedCmd = in.readLine();
                        if (encryptedCmd != null) {
                            String decryptedCmd = CryptoEngine.decrypt(encryptedCmd);
                            System.out.println("[Uplink] Command Received: " + decryptedCmd);
                            engine.processCommand(decryptedCmd);
                        }
                    } catch (Exception e) {
                        System.err.println("Command Link Processing Error: " + e.getMessage());
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
}