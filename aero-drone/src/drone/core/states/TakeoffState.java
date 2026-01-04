package drone.core.states;

import drone.core.PhysicsEngine;
import drone.model.UavState;

/**
 * Manages the ground roll and rotation of the aircraft.
 */
public class TakeoffState implements FlightState {
    private final double targetAlt;
    private final double targetSpeed;

    public TakeoffState(double targetAlt, double targetSpeed) {
        this.targetAlt = targetAlt;
        this.targetSpeed = targetSpeed;
    }

    @Override
    public void handle(PhysicsEngine context, double dt) {
        UavState state = context.getState();
        context.setThrottle(1.0); // Full power for takeoff

        if (Math.abs(context.getAileron()) < 0.05) {
            context.setAileron(-state.roll() * 0.08);
        }

        // Rotate at V-Rotate (Approx 50 knots)
        if (state.airSpeedKnots() > 50.0) {
            context.setElevator(-0.4); // Pull up
        }

        // Check if airborne and clear of ground obstacles
        if (state.altitudeFeet() > 20.0) {
            System.out.println("[Autopilot] Airborne. Commencing climb to " + targetAlt + " ft.");
            context.setFlightState(new ClimbState(targetAlt, targetSpeed));
        }
    }
}