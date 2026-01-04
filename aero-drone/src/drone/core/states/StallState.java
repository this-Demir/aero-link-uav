package drone.core.states;

import drone.core.PhysicsEngine;

/**
 * Emergency state simulating a pilot error or hardware failure.
 * Kills engines and forces a nose-down attitude.
 */
public class StallState implements FlightState {
    @Override
    public void handle(PhysicsEngine context, double dt) {
        context.setThrottle(0);    // Low power
        context.setElevator(0);    // Push nose down heavily
        context.setAileron(0.2);
        System.out.println("[Warning] STALL COMMAND RECEIVED - LOSING ALTITUDE");
    }
}