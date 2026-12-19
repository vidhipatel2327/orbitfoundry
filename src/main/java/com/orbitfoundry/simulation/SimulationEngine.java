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
 * Supports semi-implicit Euler and Velocity Verlet integration.
 * All calculations use SI units.
 */
public class SimulationEngine {

    public enum Integrator {
        SEMI_IMPLICIT_EULER("Semi-Implicit Euler"),
        VELOCITY_VERLET("Velocity Verlet");

        private final String displayName;

        Integrator(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    private final List<CelestialBody> bodies;
    private double elapsedTime;
    private Integrator integrator;

    public SimulationEngine() {
        bodies = new ArrayList<>();
        elapsedTime = 0.0;
        integrator = Integrator.SEMI_IMPLICIT_EULER;
    }

    public void addBody(CelestialBody body) {
        if (body == null) {
            throw new IllegalArgumentException("Body cannot be null.");
        }

        bodies.add(body);
    }

    public boolean removeBody(CelestialBody body) {
        return bodies.remove(body);
    }

    public List<CelestialBody> getBodies() {
        return Collections.unmodifiableList(bodies);
    }

    public double getElapsedTime() {
        return elapsedTime;
    }

    public void setElapsedTime(double elapsedTime) {
        if (!Double.isFinite(elapsedTime) || elapsedTime < 0.0) {
            throw new IllegalArgumentException("Elapsed time must be finite and non-negative.");
        }

        this.elapsedTime = elapsedTime;
    }

    public Integrator getIntegrator() {
        return integrator;
    }

    public void setIntegrator(Integrator integrator) {
        if (integrator == null) {
            throw new IllegalArgumentException("Integrator cannot be null.");
        }

        this.integrator = integrator;
    }

    /**
     * Advances the simulation by one physics timestep.
     */
    public void step(double deltaTime) {
        if (!Double.isFinite(deltaTime) || deltaTime <= 0.0) {
            throw new IllegalArgumentException(
                    "Delta time must be a finite value greater than zero."
            );
        }

        if (integrator == Integrator.VELOCITY_VERLET) {
            integrateVelocityVerlet(deltaTime);
        } else {
            integrateSemiImplicitEuler(deltaTime);
        }

        elapsedTime += deltaTime;
    }

    /**
     * Existing OrbitFoundry integration method.
     *
     * v(t + dt) = v(t) + a(t)dt
     * x(t + dt) = x(t) + v(t + dt)dt
     */
    private void integrateSemiImplicitEuler(double deltaTime) {
        calculateAccelerations();

        for (CelestialBody body : bodies) {
            Vector2D newVelocity = body.getVelocity().add(
                    body.getAcceleration().multiply(deltaTime)
            );

            Vector2D newPosition = body.getPosition().add(
                    newVelocity.multiply(deltaTime)
            );

            body.setVelocity(newVelocity);
            body.setPosition(newPosition);
        }
    }

    /**
     * Velocity Verlet integration.
     *
     * x(t + dt) = x(t) + v(t)dt + 0.5a(t)dt^2
     *
     * Gravity is recalculated at the new positions, then:
     *
     * v(t + dt) = v(t) + 0.5(a(t) + a(t + dt))dt
     */
    private void integrateVelocityVerlet(double deltaTime) {
        calculateAccelerations();

        List<Vector2D> oldAccelerations = new ArrayList<>(bodies.size());
        List<Vector2D> oldVelocities = new ArrayList<>(bodies.size());

        for (CelestialBody body : bodies) {
            oldAccelerations.add(body.getAcceleration());
            oldVelocities.add(body.getVelocity());
        }

        double halfDtSquared = 0.5 * deltaTime * deltaTime;

        for (int i = 0; i < bodies.size(); i++) {
            CelestialBody body = bodies.get(i);

            Vector2D newPosition = body.getPosition()
                    .add(oldVelocities.get(i).multiply(deltaTime))
                    .add(oldAccelerations.get(i).multiply(halfDtSquared));

            body.setPosition(newPosition);
        }

        calculateAccelerations();

        for (int i = 0; i < bodies.size(); i++) {
            CelestialBody body = bodies.get(i);

            Vector2D averageAcceleration = oldAccelerations.get(i)
                    .add(body.getAcceleration())
                    .multiply(0.5);

            Vector2D newVelocity = oldVelocities.get(i)
                    .add(averageAcceleration.multiply(deltaTime));

            body.setVelocity(newVelocity);
        }
    }

    /**
     * Recalculates acceleration for every body from the current positions.
     */
    private void calculateAccelerations() {
        for (CelestialBody body : bodies) {
            body.resetAcceleration();
        }

        for (int i = 0; i < bodies.size(); i++) {
            for (int j = i + 1; j < bodies.size(); j++) {
                GravityEngine.applyGravity(bodies.get(i), bodies.get(j));
            }
        }
    }
}