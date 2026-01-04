package drone.core;

import drone.security.CryptoEngine;
import drone.model.UavState;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Server responsible for broadcasting encrypted telemetry data to GCS clients.
 * Uses AES-128 encryption for the Data Link.
 */
public class TelemetryServer {
    private final int port;
    private final PhysicsEngine physicsEngine;
    private final ExecutorService clientPool = Executors.newCachedThreadPool();

    public TelemetryServer(int port, PhysicsEngine physicsEngine) {
        this.port = port;
        this.physicsEngine = physicsEngine;
    }

    public void start() {
        new Thread(() -> {
            try (ServerSocket serverSocket = new ServerSocket(port)) {
                System.out.println("Telemetry Server listening on port: " + port);

                while (true) {
                    Socket clientSocket = serverSocket.accept();
                    System.out.println("GCS Client connected: " + clientSocket.getInetAddress());
                    clientPool.execute(() -> handleClient(clientSocket));
                }
            } catch (Exception e) {
                System.err.println("Server Error: " + e.getMessage());
            }
        }).start();
    }

    private void handleClient(Socket socket) {
        try (PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {
            while (!socket.isClosed()) {
                UavState state = physicsEngine.getState();

                // 1. Create raw telemetry string with full 6-DOF data
                String rawData = String.format(Locale.US,
                        "ALT:%.2f;SPD:%.2f;PIT:%.2f;ROL:%.2f;HDG:%.2f;LAT:%.6f;LON:%.6f;VSPD:%.2f;FUEL:%.2f",
                        state.altitudeFeet(),
                        state.airSpeedKnots(),
                        state.pitch(),
                        state.roll(),
                        state.heading(),
                        state.latitude(),
                        state.longitude(),
                        state.verticalSpeedFps(),
                        state.fuelRemainingKg()
                );

                // 2. Encrypt using Phase 1 CryptoEngine
                String encryptedData = CryptoEngine.encrypt(rawData);

                //System.out.println(encryptedData);

                // 3. Send over the wire
                out.println(encryptedData);

                // Broadcast frequency (20Hz)
                Thread.sleep(50);
            }
        } catch (Exception e) {
            System.out.println("Client disconnected.");
        }
    }
}