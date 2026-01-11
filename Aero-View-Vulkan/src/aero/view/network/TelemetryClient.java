package aero.view.network;

import aero.view.model.UavState;
import aero.view.security.CryptoEngine;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.Socket;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Connects to the Drone server and decrypts incoming telemetry stream.
 */
public class TelemetryClient {
    private final String host;
    private final int port;
    private final AtomicReference<UavState> stateRef;

    public TelemetryClient(String host, int port, AtomicReference<UavState> ref) {
        this.host = host;
        this.port = port;
        this.stateRef = ref;
    }

    public void start() {
        new Thread(() -> {
            try (Socket socket = new Socket(host, port);
                 BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

                System.out.println("Connected to Drone at " + host + ":" + port);
                String encryptedLine;
                while ((encryptedLine = in.readLine()) != null) {
                    // Decrypt AES data link
                    String decrypted = CryptoEngine.decrypt(encryptedLine);
                    //System.out.println(decrypted);
                    parseAndSetState(decrypted);
                }
            } catch (Exception e) {
                System.err.println("GCS Connection Lost: " + e.getMessage());
            }
        }).start();
    }

    private void parseAndSetState(String data) {
        try {
            String[] parts = data.split(";");

            double alt = Double.parseDouble(parts[0].split(":")[1]);
            double spd = Double.parseDouble(parts[1].split(":")[1]);
            double pit = Double.parseDouble(parts[2].split(":")[1]);
            double rol = Double.parseDouble(parts[3].split(":")[1]);
            double hdg = Double.parseDouble(parts[4].split(":")[1]);
            double lat = Double.parseDouble(parts[5].split(":")[1]);
            double lon = Double.parseDouble(parts[6].split(":")[1]);
            double vspd = Double.parseDouble(parts[7].split(":")[1]);
            double fuel = Double.parseDouble(parts[8].split(":")[1]);

            stateRef.set(new UavState(
                    pit, rol, hdg, lat, lon, alt, spd, vspd, fuel, true, 650, Instant.now()
            ));

        } catch (Exception e) {
            System.err.println("Parsing Error: " + e.getMessage());
        }
    }
}