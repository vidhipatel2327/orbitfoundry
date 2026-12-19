# OrbitFoundry

**Build your own universe.**

OrbitFoundry is an interactive N-body gravitational physics simulator built with Java and JavaFX. It provides a visual environment for exploring orbital mechanics, gravitational interactions, numerical integration, energy conservation, collisions, and chaotic systems.

Users can explore the Solar System, run predefined gravitational scenarios, create custom celestial bodies, compare numerical integration methods, inspect live telemetry, and save simulations for later use.

---

## Features

### N-Body Gravity Simulation

OrbitFoundry models Newtonian gravitational interactions between multiple celestial bodies.

Each body contains physical properties including:

- Mass
- Radius
- Position
- Velocity
- Acceleration

Gravity is calculated between every unique pair of bodies in the system.

### Numerical Integration

OrbitFoundry supports two integration methods:

**Semi-Implicit Euler**

A simple and efficient integration method that updates velocity before position.

**Velocity Verlet**

A second-order integration method designed to provide improved long-term stability for orbital simulations.

Users can switch between the two methods from the simulation settings.

### Solar System Simulation

The default scenario includes:

- Sun
- Mercury
- Venus
- Earth
- Moon
- Mars
- Jupiter
- Saturn
- Uranus
- Neptune

Bodies use approximate real-world masses, radii, orbital distances, and velocities.

### Built-In Scenarios

OrbitFoundry includes several predefined experiments.

**Solar System**  
Explore planetary motion throughout the major Solar System.

**Earth–Moon System**  
Observe the gravitational relationship between Earth and its natural satellite.

**Binary Stars**  
Simulate two massive stars orbiting their shared center of mass.

**Three-Body Chaos**  
Explore complex gravitational behavior produced by three interacting massive bodies.

### Custom Celestial Bodies

Users can create their own objects while the simulation is running.

Custom properties include:

- Name
- Mass
- Radius
- X and Y position
- X and Y velocity

Each custom body receives its own visualization color and immediately becomes part of the N-body simulation.

### Collision Physics

OrbitFoundry detects physical collisions when the radii of two bodies overlap.

Colliding bodies can merge into a new object while conserving linear momentum.

The merged body uses:

- Combined mass
- Center-of-mass position
- Momentum-conserving velocity
- Volume-based radius
- Color inherited from the dominant body

Collision events are recorded in the event log.

### Energy Analysis

OrbitFoundry calculates live system energy values:

- Kinetic energy
- Gravitational potential energy
- Total mechanical energy
- Energy drift

Energy drift makes it possible to observe numerical stability and compare the behavior of different integration methods.

### Live Object Inspector

Selecting a celestial body displays live information including:

- Mass
- Radius
- Position
- Velocity
- Total speed
- Acceleration
- Distance from the simulation origin

The inspector updates while the simulation is running.

### System Telemetry

The dashboard provides live system-level information including:

- Number of bodies
- Total system mass
- Kinetic energy
- Potential energy
- Total energy
- Energy drift
- Elapsed simulated time

### Interactive Camera

The visualization supports:

- Zoom in and out
- Trackpad or mouse-wheel zoom
- Click-and-drag panning
- Reset View
- Fit System
- Focus tracking

`FOCUS` locks the camera onto the selected celestial body and follows it as it moves.

### Orbital Trajectories

OrbitFoundry records historical positions and renders trajectory trails for celestial bodies.

Trails can be enabled or disabled at any time.

### Simulation Speed

Users can run the simulation at:

- 1x
- 10x
- 100x
- 1000x

OrbitFoundry adjusts trajectory sampling and collision checks at high simulation speeds to maintain responsiveness.

### Save and Load

Simulation states can be saved using OrbitFoundry's `.orbit` project format.

Saved projects preserve:

- Celestial bodies
- Masses and radii
- Positions
- Velocities
- Visualization colors
- Elapsed simulation time
- Numerical integrator
- Physics timestep
- Collision settings
- Trail settings

Saved simulations can later be restored and continued.

---

## Visualization

OrbitFoundry uses a JavaFX Canvas-based renderer with:

- Procedural starfield
- Orbital trajectory rendering
- Selected-object highlighting
- Solar glow
- Planet shading
- Planet-specific visual details
- Saturn ring rendering
- Adaptive astronomical-unit scale indicator
- Responsive camera system

The visualization remains two-dimensional so the physics and orbital relationships stay easy to inspect while the celestial bodies use dimensional styling for visual clarity.

---

## Physics

OrbitFoundry uses Newtonian gravity.

The gravitational force between two bodies is based on:

```text
F = G(m1 × m2) / r²
```

For simulation purposes, the acceleration of a target body caused by another body is:

```text
a = Gm / r²
```

where:

```text
G = 6.67430 × 10⁻¹¹ m³ kg⁻¹ s⁻²
```

All internal physics calculations use SI units.

### Semi-Implicit Euler

OrbitFoundry's Euler integrator updates velocity first:

```text
v(t + dt) = v(t) + a(t)dt
```

and then position:

```text
x(t + dt) = x(t) + v(t + dt)dt
```

### Velocity Verlet

Velocity Verlet updates position using:

```text
x(t + dt) = x(t) + v(t)dt + ½a(t)dt²
```

Gravity is recalculated at the new positions before velocity is updated:

```text
v(t + dt) = v(t) + ½[a(t) + a(t + dt)]dt
```

This provides an alternative method for studying long-term numerical stability.

---

## Project Architecture

```text
src/
├── main/
│   └── java/
│       └── com/
│           └── orbitfoundry/
│               ├── OrbitFoundryApp.java
│               ├── math/
│               │   └── Vector2D.java
│               ├── model/
│               │   └── CelestialBody.java
│               ├── persistence/
│               │   └── SimulationPersistence.java
│               ├── physics/
│               │   ├── CollisionEngine.java
│               │   └── GravityEngine.java
│               ├── simulation/
│               │   └── SimulationEngine.java
│               ├── ui/
│               │   ├── BodyInspector.java
│               │   ├── BodyListPanel.java
│               │   └── SystemPanel.java
│               └── visualization/
│                   └── Trajectory.java
│
└── test/
    └── java/
        └── com/
            └── orbitfoundry/
                ├── math/
                │   └── Vector2DTest.java
                ├── model/
                │   └── CelestialBodyTest.java
                ├── persistence/
                │   └── SimulationPersistenceTest.java
                ├── physics/
                │   ├── CollisionEngineTest.java
                │   └── GravityEngineTest.java
                ├── simulation/
                │   └── SimulationEngineTest.java
                └── visualization/
                    └── TrajectoryTest.java
```

The project separates mathematical operations, physical models, simulation logic, persistence, visualization, and user-interface components.

---

## Technologies

- Java 17
- JavaFX
- Maven
- JUnit 5
- Git

---

## Requirements

To run OrbitFoundry you need:

- Java 17 or newer
- Maven

Verify your installation with:

```bash
java -version
mvn -version
```

---

## Running OrbitFoundry

Clone the repository:

```bash
git clone https://github.com/vidhipatel2327/orbitfoundry.git
```

Enter the project:

```bash
cd orbitfoundry
```

Run the application:

```bash
mvn javafx:run
```

---

## Running the Tests

Run the complete automated test suite:

```bash
mvn clean test
```

Current test suite:

```text
Tests run: 80
Failures: 0
Errors: 0
Skipped: 0
```

The tests cover:

- Vector mathematics
- Celestial body validation
- Newtonian gravity
- Gravitational acceleration
- Kinetic energy
- Potential energy
- Mechanical energy
- Semi-Implicit Euler integration
- Velocity Verlet integration
- Orbital stability
- Collision detection
- Collision merging
- Momentum conservation
- Trajectory history
- Save/load persistence
- Invalid project files
- Simulation edge cases

---

## Building

Create the project package with:

```bash
mvn clean package
```

The generated JAR is placed in:

```text
target/orbitfoundry-1.0-SNAPSHOT.jar
```

---

## Controls

| Control | Purpose |
|---|---|
| Pause / Play | Pause or resume the simulation |
| Reset View | Reset camera position and zoom |
| Focus | Track the selected body |
| Fit System | Fit all current bodies inside the viewport |
| Zoom − / + | Adjust camera zoom |
| Trails | Toggle trajectory rendering |
| 1x / 10x / 100x / 1000x | Change simulation speed |
| Add Body | Create a custom celestial body |
| Remove | Remove the selected body |
| Start Over | Restart the current scenario |
| Settings | Change integrator, timestep, collisions, and trails |
| Save | Save the current simulation |
| Load | Restore a saved `.orbit` project |
| ? | Open the built-in help panel |

---

## Testing and Validation

OrbitFoundry currently passes **80 automated tests** with no failures or errors.

The project also includes regression tests that simulate Earth orbiting the Sun for approximately one simulated year using both supported numerical integration methods.

Persistence tests verify that simulation state can be saved and restored while preserving body data and simulation settings.

Collision tests verify physical overlap detection, center-of-mass positioning, volume-based radius calculation, and conservation of linear momentum.

---

## Design Goals

OrbitFoundry was built around several goals:

1. Keep the physics engine independent from the user interface.
2. Use SI units throughout the simulation.
3. Make orbital mechanics visually understandable.
4. Allow users to experiment rather than only observe.
5. Expose numerical behavior such as energy drift instead of hiding it.
6. Maintain a responsive interface even at high simulation speeds.
7. Keep the project testable and modular.

---

## Screenshots

### Solar System Overview

Explore the complete Solar System with approximate real-world masses, orbital distances, velocities, live trajectories, and system telemetry.

![OrbitFoundry Solar System Overview](screenshots/solar-system-overview.png)

### Three-Body Chaos

The Three-Body Chaos scenario demonstrates how gravitational interactions between multiple massive bodies can produce complex and highly sensitive trajectories.

![OrbitFoundry Three-Body Chaos](screenshots/three-body-chaos.png)

### Saturn Focus

Focus tracking follows an individual celestial body while displaying its live position, velocity, acceleration, trajectory, distance, and system energy information.

![OrbitFoundry Saturn Focus](screenshots/saturn-focus.png)

### Jupiter with Velocity Verlet

OrbitFoundry supports both Semi-Implicit Euler and Velocity Verlet integration. Live energy telemetry allows users to observe numerical stability while the simulation evolves.

![OrbitFoundry Jupiter with Velocity Verlet](screenshots/jupiter-verlet.png)

---

## Future Possibilities

OrbitFoundry is feature-complete for its current scope. Possible future extensions could include:

- Additional predefined astronomical systems
- Import/export of scenario templates
- More advanced integrators
- Graphs for energy and orbital parameters
- Three-dimensional visualization
- Additional numerical-analysis tools

These are potential extensions rather than requirements for the current project.

---

## License

This project is intended for educational and portfolio use.