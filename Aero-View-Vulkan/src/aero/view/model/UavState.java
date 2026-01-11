package aero.view.model;

import java.time.Instant;

/**
 * Enhanced 6-DOF State of the UAV.
 * Prepared for map logic and advanced flight dynamics.
 */
public record UavState(
        double pitch,
        double roll,
        double heading,
        double latitude,
        double longitude,
        double altitudeFeet,
        double airSpeedKnots,
        double verticalSpeedFps,
        double fuelRemainingKg,
        boolean isLandingGearDown,
        double currentWeightKg,
        Instant timestamp
) {}