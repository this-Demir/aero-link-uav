package drone.core.commands;

import drone.core.PhysicsEngine;

public interface FlightCommand {
    void execute(PhysicsEngine engine);
}