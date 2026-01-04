package drone.core.commands;

import drone.core.PhysicsEngine;

/**
 * Roll
 */
public record SetAileronCommand(double value) implements FlightCommand {
    @Override
    public void execute(PhysicsEngine e) {
        e.setAileron(value);
    }
}