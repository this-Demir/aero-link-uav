package drone.core.commands;

import drone.core.PhysicsEngine;

record SetElevatorCommand(double value) implements FlightCommand {
    @Override public void execute(PhysicsEngine e) { e.setElevator(value); }
}