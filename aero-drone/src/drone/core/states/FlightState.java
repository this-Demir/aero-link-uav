package drone.core.states;

import drone.core.PhysicsEngine;
import drone.model.UavState;

public interface FlightState {
    void handle(PhysicsEngine context, double dt);
}