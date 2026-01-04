package drone.config;

/**
 * Bayraktar TB2 Technical Specifications based on official data.
 * Url: <a href="https://baykartech.com/tr/dokumanlar/">info</a>
 */
public final record Tb2Config() implements AircraftConfig {
    @Override public double maxTakeoffWeight() { return 650.0; }     // Maximum takeoff weight in kg
    @Override public double emptyWeight() { return 420.0; }          // Estimated dry weight
    @Override public double enginePowerHp() { return 100.0; }        // Internal combustion engine power
    @Override public double fuelCapacityKg() { return 100.0; }       // Mogas/Avgas capacity
    @Override public double cruiseSpeedKnots() { return 70.0; }      // Normal cruise speed
    @Override public double maxSpeedKnots() { return 116.0; }         // Max speed at altitude
    @Override public double absoluteCeilingFeet() { return 25000.0; } // Maximum flight altitude
    @Override public double operationalAltitudeFeet() { return 18000.0; } // Operational altitude
}