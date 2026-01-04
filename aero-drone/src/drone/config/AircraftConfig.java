package drone.config;

/**
 * Base interface for aircraft configurations.
 * Need Java 17+ Sealed classes to restrict implementations.
 */
public sealed interface AircraftConfig permits Tb2Config {
    double maxTakeoffWeight();
    double emptyWeight();
    double enginePowerHp();
    double fuelCapacityKg();
    double cruiseSpeedKnots();
    double maxSpeedKnots();
    double absoluteCeilingFeet();
    double operationalAltitudeFeet();
}