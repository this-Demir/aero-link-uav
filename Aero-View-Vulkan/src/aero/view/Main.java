package aero.view;

import aero.view.core.Engine;
import aero.view.core.Window;
import aero.view.model.UavState;
import aero.view.network.TelemetryClient;
import aero.view.util.EnvLoader;

import java.util.concurrent.atomic.AtomicReference;

public class Main {
    public static void main(String[] args) {
        EnvLoader.load("Aero-View-Vulkan/.env");

        AtomicReference<UavState> uavState = new AtomicReference<>(null);

        TelemetryClient telemetryClient = new TelemetryClient("localhost", 5005, uavState);
        telemetryClient.start();

        Window window = new Window("AERO-VIEW | Vulkan 3D External Display", 1280, 720);
        Engine engine = new Engine();

        try {
            window.init();
            engine.init(window.getWindowHandle(), window.getRequiredExtensions());

            System.out.println("[System] Grafik motoru ve Pencere hazır.");
            System.out.println("[System] Telemetri bekleniyor...");

            // --- MAIN RENDER LOOP ---
            while (!window.shouldClose()) {
                window.update();
                UavState state = uavState.get(); // Telemetri thread'inden veriyi al
                engine.drawFrame(state);         // Veriyi motora gönder
            }

        } catch (Exception e) {
            System.err.println("[Critical Error] Uygulama çöktü: " + e.getMessage());
            e.printStackTrace();
        } finally {
            engine.cleanup();
            window.cleanup();
            System.out.println("[System] Uygulama güvenli bir şekilde kapatıldı.");
            System.exit(0);
        }
    }
}