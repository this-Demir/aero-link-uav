package drone.core;

import drone.config.*;
import drone.model.UavState;
import drone.core.states.*;
import drone.util.UnitConverter;
import java.time.Instant;

public class PhysicsEngine {
    private final AircraftConfig config = new Tb2Config();
    private UavState currentState;
    private FlightState currentFlightState = new IdleState();

    private static final double GRAVITY = 9.81;
    private static final double WING_SPAN = 12.0;

    private double throttle = 0, elevatorInput = 0, aileronInput = 0;
    private double forwardVelocity = 0, verticalVelocity = 0;
    private double pitchAngle = 0, pitchRate = 0;
    private double rollAngle = 0, rollRate = 0;
    private double heading = 0;
    private double posX = 0, posY = 0;

    public PhysicsEngine() {
        this.currentState = new UavState(0, 0, 0, 0, 0, 0, 0, 0,
                config.fuelCapacityKg(), true, config.emptyWeight() + 55.0, Instant.now());
    }

    public void update(double dt) {
        // 0. State Handling
        if (currentFlightState != null) currentFlightState.handle(this, dt);

        double totalMass = currentState.currentWeightKg();
        double currentRho = 1.225 * Math.exp(-UnitConverter.feetToMeters(currentState.altitudeFeet()) / 8500.0);
        double dynPressure = 0.5 * currentRho * Math.pow(forwardVelocity, 2);

        // 1. LATERAL (Roll & Heading)
        double asymmetryFactor = (forwardVelocity < 18.0 && currentState.altitudeFeet() > 1.0) ? (Math.random() - 0.5) * 0.5 : 0.0;

        double rollingMoment = dynPressure * 12.0 * WING_SPAN * (aileronInput * 0.25 - rollRate * 0.15 + asymmetryFactor);
        rollRate += (rollingMoment / (totalMass * 0.5)) * dt;
        rollAngle += Math.toDegrees(rollRate * dt);

        // temp : not workşng
        if (rollAngle > 180) rollAngle -= 360;
        if (rollAngle < -180) rollAngle += 360;

        if (forwardVelocity > 10.0 && currentState.altitudeFeet() > 1.0) {
            double turnRate = (GRAVITY * Math.tan(Math.toRadians(rollAngle))) / forwardVelocity;
            heading = (heading + Math.toDegrees(turnRate * dt) + 360) % 360;
        }

        // 2. LONGITUDINAL (Thrust, Pitch, Lift)
        double powerWatts = UnitConverter.hpToWatts(config.enginePowerHp()) * throttle;
        double thrust = (forwardVelocity < 2.0) ? powerWatts * 0.5 : (powerWatts * 0.8) / Math.max(forwardVelocity, 0.5);

        double alpha = Math.toRadians(pitchAngle) - Math.atan2(verticalVelocity, Math.max(forwardVelocity, 0.5));
        double lift = dynPressure * 12.0 * ((2 * Math.PI * alpha) + 0.35);
        double effectiveVerticalLift = lift * Math.cos(Math.toRadians(rollAngle));
        double drag = dynPressure * 12.0 * (0.025 + (0.05 * Math.pow(alpha, 2)) + (currentState.isLandingGearDown() ? 0.04 : 0));

        double pitchingMoment = dynPressure * 12.0 * 1.0 * (-0.18 * alpha + (elevatorInput * -0.3));
        pitchRate = (pitchRate + (pitchingMoment / (totalMass * 1.5)) * dt) * 0.96;
        pitchAngle += Math.toDegrees(pitchRate * dt);

        // 3. INTEGRATION (Physics and Forces)
        double weight = totalMass * GRAVITY;
        double accX = (thrust - drag - (weight * Math.sin(Math.toRadians(pitchAngle)))) / totalMass;

        if (currentState.altitudeFeet() <= 0.1) {
            accX -= 0.15; // Ground friction
            rollAngle *= 0.85; rollRate = 0;
        }

        forwardVelocity = Math.max(0, forwardVelocity + accX * dt);
        verticalVelocity += (effectiveVerticalLift - (weight * Math.cos(Math.toRadians(pitchAngle)))) / totalMass * dt;

        posX += forwardVelocity * Math.cos(Math.toRadians(heading)) * dt;
        posY += forwardVelocity * Math.sin(Math.toRadians(heading)) * dt;

        double newAltFeet = currentState.altitudeFeet() + (verticalVelocity * 3.2808 * dt);
        if (newAltFeet < 0) {
            newAltFeet = 0; verticalVelocity = 0;
            if (forwardVelocity < 25.0) { pitchAngle *= 0.8; pitchRate = 0; }
        }

        // 4. Update Final State
        this.currentState = new UavState(pitchAngle, rollAngle, heading, posX / 111111.0, posY / 111111.0,
                newAltFeet, forwardVelocity / 0.5144, verticalVelocity * 3.2808,
                currentState.fuelRemainingKg() - (throttle * 0.004 * dt),
                newAltFeet > 150 ? false : true, totalMass, Instant.now());
    }

    public void processCommand(String command) {
        String[] parts = command.split(":");
        switch (parts[0]) {
            case "TAKEOFF" -> {
                double alt = Double.parseDouble(parts[1]);
                double speed = Double.parseDouble(parts[2]);
                setFlightState(new TakeoffState(alt, speed));
            }
            case "STALL" -> setFlightState(new StallState());
            case "TURN" -> setAileron(Double.parseDouble(parts[1]));
        }
    }

    // --- Getters & Setters ---
    public void setFlightState(FlightState s) { this.currentFlightState = s; }
    public void setThrottle(double t) { this.throttle = Math.clamp(t, 0, 1); }
    public void setElevator(double e) { this.elevatorInput = Math.clamp(e, -1, 1); }
    public void setAileron(double a) { this.aileronInput = Math.clamp(a, -1, 1); }

    public UavState getState() { return currentState; }
    public double getAileron() { return aileronInput; }
    public double getThrottle() { return throttle; }
    public double getElevator() { return elevatorInput; }
}