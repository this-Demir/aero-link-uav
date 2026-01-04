package drone.core.states;

import drone.core.PhysicsEngine;
import drone.model.UavState;

/**
 * Autopilot phase: Climbing to target altitude while maintaining target speed.
 */
public class ClimbState implements FlightState {
    private final double targetAlt;
    private final double targetSpeed;

    public ClimbState(double targetAlt, double targetSpeed) {
        this.targetAlt = targetAlt;
        this.targetSpeed = targetSpeed;
    }

    @Override
    public void handle(PhysicsEngine context, double dt) {
        UavState state = context.getState();
        double currentAlt = state.altitudeFeet();
        double altError = targetAlt - currentAlt;

        // Level off logic: Switch to Cruise when close to target altitude
        if (Math.abs(altError) < 15.0) {
            System.out.println("[Autopilot] Target Altitude Reached (" + targetAlt + " ft). Switching to Cruise.");
            context.setFlightState(new CruiseState(targetAlt, targetSpeed));
            return;
        }

        if (Math.abs(context.getAileron()) < 0.05) {
            context.setAileron(-state.roll() * 0.08);
        }

        // 1. Vertical Control: P-Controller for Climb Angle (Max 12 degrees)
        double targetPitch = Math.min(Math.max(altError * 0.01, 5), 12);
        double pitchError = targetPitch - state.pitch();
        context.setElevator(pitchError * -0.06);

        // 2. Speed Control: Adjust throttle to reach targetSpeed during climb
        double speedError = targetSpeed - state.airSpeedKnots();
        // During climb, prioritize power. We use at least 80% throttle.
        double throttleOutput = Math.clamp(0.8 + (speedError * 0.05), 0.7, 1.0);
        context.setThrottle(throttleOutput);
    }
}