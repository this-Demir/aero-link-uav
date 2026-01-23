
# AERO-LINK |  UAV Ground Control & Simulation Architecture

**Author:** Demir Demirdöğen



> **⚠️ WORK IN PROGRESS** > This project is currently under active development. The architecture described below represents the core engineering prototype. Features such as autonomous waypoint navigation and advanced lighting shaders are currently being implemented and optimized.

**Aero-Link** is a distributed, modular Unmanned Aerial Vehicle (UAV) simulation architecture designed to decouple flight dynamics, ground control operations, and high-fidelity visualization. The system operates on a client-server model where a "Headless" physics server acts as the single source of truth, communicating with a Java Swing-based Ground Control Station (GCS) and a Vulkan-based 3D visualization engine via secure, encrypted TCP/IP sockets.

This project demonstrates the implementation of 6-DOF (Six Degrees of Freedom) flight physics, AES-128 encrypted data links, and hardware-accelerated ray tracing using Vulkan Compute Shaders.

## System Architecture Overview

The system is composed of three distinct subsystems communicating over a local network loop. The **Drone Server** calculates physics and state; the **GCS** manages mission logic and commands; the **View** handles real-time rendering.

```mermaid
graph TD
    subgraph "Module 1: AERO-DRONE (The Brain)"
    DS[Drone Server]
    PE[Physics Engine<br>6-DOF Dynamics]
    SM[State Machine<br>Takeoff/Cruise/Stall]
    end

    subgraph "Module 2: AERO-GCS (The Interface)"
    GCS[Ground Control Station]
    UI[Swing UI / PFD / Radar]
    end

    subgraph "Module 3: AERO-VIEW (The Visualizer)"
    VR[Vulkan Renderer]
    GPU[GPU Compute<br>Ray Tracing & BVH]
    end

    %% Connections
    GCS --"Encrypted Commands (AES-128)<br>TCP Port 5006"--> DS
    DS --"Telemetry Stream (AES-128)<br>TCP Port 5005"--> GCS
    DS --"State Synchronization<br>TCP Port 5005"--> VR

    %% Internal Links
    PE --> SM
    SM --> PE
    DS -.-> PE

```

## Module 1: AERO-DRONE (Simulation Core)

The core of the architecture is a headless Java application responsible for flight dynamics and state management. It operates independently of the visualization layer, ensuring deterministic physics calculations.

* **Physics Engine:** Implements a custom 6-DOF aerodynamic model, calculating Lift, Drag, Thrust, and Gravity vectors based on atmospheric density and airspeed.
* **Finite State Machine (FSM):** Utilizes the State Design Pattern to manage flight phases (`IdleState`, `TakeoffState`, `ClimbState`, `CruiseState`, `StallState`). This prevents invalid transitions, such as engaging autopilot while on the ground.
* **Secure Data Link:** Implements `CryptoEngine` using AES-128 encryption to secure both the Command Link (Uplink) and Telemetry Link (Downlink).

**Key Classes:** `PhysicsEngine.java`, `TelemetryServer.java`, `CommandServer.java`, `Tb2Config.java`

## Module 2: AERO-GCS (Ground Control Station)

The Ground Control Station provides the operator interface for mission management. It is built using Java Swing for robust, thread-safe UI updates.

* **Primary Flight Display (PFD):** Renders an artificial horizon using `Graphics2D` affine transformations to visualize Pitch and Roll attitudes in real-time.
* **Tactical Radar:** A 2D canvas visualizing the UAV's geospatial position (Latitude/Longitude) relative to the ground, drawing a trailing flight path.
* **Command Interface:** Allows the operator to inject commands (e.g., `TAKEOFF`, `STALL`, `RTB`) which are serialized, encrypted, and transmitted to the Drone Server.
* **Telemetry Parsing:** Decrypts incoming data packets at 20Hz and updates the UI components using `AtomicReference` to ensure thread safety between the network and EDT (Event Dispatch Thread).

**Key Classes:** `GcsClientApp.java`, `PfdPanel.java`, `RadarPanel.java`, `CommandSender.java`

## Module 3: AERO-VIEW (Vulkan 3D Visualization)

The visualization layer is a high-performance rendering engine built with LWJGL and Vulkan. Unlike traditional rasterization, this module utilizes Compute Shaders for hybrid rendering.

* **Compute Shader Pipeline:** Offloads heavy rendering tasks to the GPU.
* **Bounding Volume Hierarchy (BVH):** Implements a custom BVH builder on the CPU (`BVHBuilder.java`) to organize scene geometry (triangles). This data is flattened into a GPU-friendly `ByteBuffer` structure (`BVHFlattener.java`) and uploaded to Storage Buffers for efficient intersection testing.
* **Adaptive Camera:** A camera system that smoothly interpolates position and rotation based on the UAV's telemetry, calculating dynamic "LookAt" matrices to simulate a chase camera.
* **Resource Management:** Manual memory management using `MemoryStack` and Vulkan barriers to handle synchronization between compute and transfer queues.

**Key Classes:** `Engine.java`, `RenderEngine.java`, `BVHBuilder.java`, `ComputeShader.spv`

## Technical Highlights & Design Patterns

### 1. Observer & State Patterns

The project strictly adheres to the Observer pattern for telemetry distribution and the State pattern for flight logic. This ensures that the addition of new flight modes (e.g., "Landing") does not require refactoring the core physics engine.

### 2. Concurrency & Thread Safety

Given the real-time nature of the simulation:

* **Atomic References:** `AtomicReference<UavState>` is used across all modules to share the latest vehicle state between Network threads, Physics threads, and Rendering threads without locking contention.
* **Daemon Threads:** Network listeners run on daemon threads to ensure clean application shutdown.

### 3. Low-Level Optimization

* **Bitwise Operations:** Used in `BVHFlattener` to pack node data efficiently for the GPU.
* **Vulkan Memory Barriers:** Explicit synchronization of image layouts (`VK_IMAGE_LAYOUT_GENERAL` to `VK_IMAGE_LAYOUT_PRESENT_SRC_KHR`) ensures graphical consistency without tearing.

## Installation and Execution

### Prerequisites

* Java Development Kit (JDK) 21 or higher.
* Vulkan SDK installed on the host machine.
* Maven or Gradle for dependency management (LWJGL).

### Running the System

The modules must be launched in the following order to establish the TCP handshake:

1. **Start the Drone Server:**
```bash
java -cp target/classes drone.DroneServerApp

```


*Output: "Telemetry Server listening on port: 5005"*
2. **Start the Ground Control Station:**
```bash
java -cp target/classes gcs.GcsClientApp

```


*Output: "Connected to Drone at localhost:5005"*
3. **Start the 3D View (Optional):**
```bash
java -cp target/classes aero.view.Main

```


*Output: "Vulkan Core initialized."*

## Future Roadmap

* **Phase 1 (Completed):** "Headless" Physics Engine and State Machine implementation.
* **Phase 2 (Completed):** Basic GCS with PFD, Radar, and Encryption.
* **Phase 3 (In Progress):** Full integration of the Vulkan Ray Tracer with dynamic lighting based on altitude.
* **Phase 4:** Implementation of autonomous waypoint navigation and GIS map integration.

## License

This project is developed by Demir Demirdöğen for academic and portfolio purposes. All rights reserved.