package drone;

import drone.core.*;
import drone.util.EnvLoader;

public class DroneServerApp {
    public static void main(String[] args) {
        EnvLoader.load("aero-drone/.env");
        PhysicsEngine engine = new PhysicsEngine();

        // 1. Telemetry Server (Downlink - Outbound)
        new TelemetryServer(5005, engine).start();

        // 2. Command Server (Uplink - Inbound)
        new CommandServer(5006, engine).start();

        // 3. Simulation Loop
        new Thread(() -> {
            System.out.println("AERO-LINK: Drone Mission Computer IDLE. Awaiting GCS Command...");
            long lastTime = System.nanoTime();
            while (true) {
                long currentTime = System.nanoTime();
                double dt = (currentTime - lastTime) / 1_000_000_000.0;
                lastTime = currentTime;
                engine.update(dt * 2.0); // 2x Speed
                try { Thread.sleep(20); } catch (Exception ignored) {}
            }
        }).start();
    }
}