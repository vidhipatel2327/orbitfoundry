package com.orbitfoundry.simulation;

import com.orbitfoundry.math.Vector2D;
import com.orbitfoundry.model.CelestialBody;
import com.orbitfoundry.physics.GravityEngine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Advances an N-body gravitational simulation through time.
 *
 * The engine currently uses semi-implicit Euler integration:
 *
 * velocity = velocity + acceleration * dt
 * position = position + velocity * dt
 *
 * All calculations use SI units.
 */
public class SimulationEngine {

    private final List<CelestialBody> bodies;
    private double elapsedTime;

    public SimulationEngine() {
        this.bodies = new ArrayList<>();
        this.elapsedTime = 0.0;
    }

    /**
     * Adds a celestial body to the simulation.
     */
    public void addBody(CelestialBody body) {
        if (body == null) {
            throw new IllegalArgumentException("Body cannot be null.");
        }

        bodies.add(body);
    }

    /**
     * Removes a celestial body from the simulation.
     *
     * @return true if the body was present and removed
     */
    public boolean removeBody(CelestialBody body) {
        return bodies.remove(body);
    }

    /**
     * Returns a read-only view of the bodies currently in the simulation.
     */
    public List<CelestialBody> getBodies() {
        return Collections.unmodifiableList(bodies);
    }

    public double getElapsedTime() {
        return elapsedTime;
    }

    /**
     * Advances the entire simulation by one time step.
     *
     * @param deltaTime time step in seconds
     */
    public void step(double deltaTime) {
        if (!Double.isFinite(deltaTime) || deltaTime <= 0.0) {
            throw new IllegalArgumentException(
                    "Delta time must be a finite value greater than zero."
            );
        }

        resetAccelerations();
        calculateGravitationalAccelerations();
        integrate(deltaTime);

        elapsedTime += deltaTime;
    }

    /**
     * Resets all accumulated accelerations before calculating
     * the forces for the next simulation step.
     */
    private void resetAccelerations() {
        for (CelestialBody body : bodies) {
            body.resetAcceleration();
        }
    }

    /**
     * Applies gravity once for every unique pair of bodies.
     *
     * For n bodies, each pair (i, j) is processed only once.
     */
    private void calculateGravitationalAccelerations() {
        for (int i = 0; i < bodies.size(); i++) {
            for (int j = i + 1; j < bodies.size(); j++) {
                GravityEngine.applyGravity(
                        bodies.get(i),
                        bodies.get(j)
                );
            }
        }
    }

    /**
     * Updates velocity and position using semi-implicit Euler integration.
     */
    private void integrate(double deltaTime) {
        for (CelestialBody body : bodies) {

            Vector2D newVelocity =
                    body.getVelocity().add(
                            body.getAcceleration().multiply(deltaTime)
                    );

            Vector2D newPosition =
                    body.getPosition().add(
                            newVelocity.multiply(deltaTime)
                    );

            body.setVelocity(newVelocity);
            body.setPosition(newPosition);
        }
    }
}