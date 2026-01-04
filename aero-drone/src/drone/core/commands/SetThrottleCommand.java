package drone.core.commands;

import drone.core.PhysicsEngine;

record SetThrottleCommand(double value) implements FlightCommand {
    @Override public void execute(PhysicsEngine e) { e.setThrottle(value); }
}
