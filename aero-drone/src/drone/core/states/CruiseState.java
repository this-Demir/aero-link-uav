package drone.core.states;

import drone.core.PhysicsEngine;
import drone.model.UavState;

/**
 * Autopilot phase: Level flight at target altitude and speed.
 */
public class CruiseState implements FlightState {
    private final double cruiseAlt;
    private final double cruiseSpeed;

    public CruiseState(double alt, double speed) {
        this.cruiseAlt = alt;
        this.cruiseSpeed = speed;
    }

    @Override
    public void handle(PhysicsEngine context, double dt) {
        UavState state = context.getState();

        if (Math.abs(context.getAileron()) < 0.05) {
            context.setAileron(-state.roll() * 0.08); // Pasif stabilizasyon
        }

        // 1. Altitude Hold: Maintain level flight (Pitch near 0)
        double altError = cruiseAlt - state.altitudeFeet();
        // targetPitch will be very small, just enough to stay at altitude
        double targetPitch = Math.clamp(altError * 0.1, -2.0, 2.0);
        double pitchError = targetPitch - state.pitch();
        context.setElevator(pitchError * -0.1);

        // 2. Speed Hold: Maintain target speed precisely
        double speedError = cruiseSpeed - state.airSpeedKnots();
        // Cruise throttle is generally between 30% and 70% for TB2
        double throttleOutput = Math.clamp(0.5 + (speedError * 0.1), 0.3, 0.8);
        context.setThrottle(throttleOutput);


    }
}