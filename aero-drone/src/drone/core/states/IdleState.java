package drone.core.states;

import drone.core.PhysicsEngine;

/**
 * Initial state when the drone is on the ground waiting for commands.
 */
public class IdleState implements FlightState {
    @Override
    public void handle(PhysicsEngine context, double dt) {
        context.setThrottle(0);
        context.setElevator(0);
        context.setAileron(0);
    }
}