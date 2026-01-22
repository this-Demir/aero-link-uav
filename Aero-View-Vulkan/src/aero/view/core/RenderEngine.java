package aero.view.core;

import aero.view.model.UavState;
import java.util.concurrent.atomic.AtomicReference;

public class RenderEngine implements Runnable {
    private final AtomicReference<UavState> uavState;
    private final Engine engine;
    private volatile boolean running = true;
    private final Thread thread;

    public RenderEngine(AtomicReference<UavState> state, Engine engine) {
        this.uavState = state;
        this.engine = engine;
        this.thread = new Thread(this, "AeroView-Render-Thread");
        this.thread.setDaemon(true);
    }

    public void start() {
        this.thread.start();
    }

    @Override
    public void run() {
        System.out.println("LOG (VRT): Render Döngüsü başlatıldı.");
        while (running) {
            UavState current = uavState.get();

            engine.drawFrame(current);

            try { Thread.sleep(1); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
    }

    public void stop() {
        running = false;
        try { thread.join(1000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}