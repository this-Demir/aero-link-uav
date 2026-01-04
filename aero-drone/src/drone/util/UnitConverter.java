package drone.util;

/**
 * Utility class for aviation unit conversions.
 */
public class UnitConverter {
    public static double knotsToMs(double knots) { return knots * 0.514444; }
    public static double feetToMeters(double feet) { return feet * 0.3048; }
    public static double hpToWatts(double hp) { return hp * 745.7; }
}