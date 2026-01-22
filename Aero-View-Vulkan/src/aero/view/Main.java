package aero.view;

import aero.view.core.Engine;
import aero.view.core.RenderEngine;
import aero.view.core.Window;
import aero.view.model.UavState;
import aero.view.network.TelemetryClient;
import aero.view.util.EnvLoader;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Aero-View Main Entry Point
 * Refactored for Multi-threaded Rendering & Adaptive Camera Support.
 */
public class Main {
    public static void main(String[] args) {
        EnvLoader.load("Aero-View-Vulkan/.env");
        AtomicReference<UavState> uavState = new AtomicReference<>(null);


        TelemetryClient telemetryClient = new TelemetryClient("localhost", 5005, uavState);
        telemetryClient.start();

        Window window = new Window("AERO-VIEW | Vulkan 3D Adaptive Display", 1280, 720);
        Engine engine = new Engine();
        RenderEngine renderEngine = null;

        try {
            window.init();
            engine.init(window.getWindowHandle(), window.getRequiredExtensions());

            renderEngine = new RenderEngine(uavState, engine);
            renderEngine.start();

            System.out.println("[System] Grafik motoru Render-Thread (VRT) üzerinde aktif.");
            System.out.println("[System] Adaptif Kamera ve Akıcı Takip sistemi hazır.");
            System.out.println("[System] Telemetri akışı bekleniyor...");


            while (!window.shouldClose()) {
                window.update();
                Thread.sleep(10);
            }

        } catch (Exception e) {
            System.err.println("[Critical Error] Uygulama beklenmedik şekilde durdu: " + e.getMessage());
            e.printStackTrace();
        } finally {
            System.out.println("[System] Uygulama kapatılıyor...");

            if (renderEngine != null) {
                renderEngine.stop();
            }

            engine.cleanup();
            window.cleanup();

            System.out.println("[System] Kaynaklar temizlendi. Güvenli çıkış.");
            System.exit(0);
        }
    }
}