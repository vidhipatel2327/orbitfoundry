package com.orbitfoundry.model;

import com.orbitfoundry.math.Vector2D;

/**
 * Represents a celestial body within an OrbitFoundry simulation.
 *
 * A body has physical properties such as mass and radius, along with
 * position, velocity, and acceleration vectors that change as the
 * simulation evolves.
 */
public class CelestialBody {

    private final String name;
    private final double mass;
    private final double radius;

    private Vector2D position;
    private Vector2D velocity;
    private Vector2D acceleration;

    /**
     * Creates a celestial body.
     *
     * @param name     the body's display name
     * @param mass     mass in kilograms
     * @param radius   radius in meters
     * @param position initial position in meters
     * @param velocity initial velocity in meters per second
     */
    public CelestialBody(
            String name,
            double mass,
            double radius,
            Vector2D position,
            Vector2D velocity) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Body name cannot be blank.");
        }

        if (mass <= 0.0) {
            throw new IllegalArgumentException("Mass must be greater than zero.");
        }

        if (radius <= 0.0) {
            throw new IllegalArgumentException("Radius must be greater than zero.");
        }

        if (position == null) {
            throw new IllegalArgumentException("Position cannot be null.");
        }

        if (velocity == null) {
            throw new IllegalArgumentException("Velocity cannot be null.");
        }

        this.name = name;
        this.mass = mass;
        this.radius = radius;
        this.position = position;
        this.velocity = velocity;
        this.acceleration = new Vector2D(0.0, 0.0);
    }

    public String getName() {
        return name;
    }

    public double getMass() {
        return mass;
    }

    public double getRadius() {
        return radius;
    }

    public Vector2D getPosition() {
        return position;
    }

    public Vector2D getVelocity() {
        return velocity;
    }

    public Vector2D getAcceleration() {
        return acceleration;
    }

    public void setPosition(Vector2D position) {
        if (position == null) {
            throw new IllegalArgumentException("Position cannot be null.");
        }

        this.position = position;
    }

    public void setVelocity(Vector2D velocity) {
        if (velocity == null) {
            throw new IllegalArgumentException("Velocity cannot be null.");
        }

        this.velocity = velocity;
    }

    public void setAcceleration(Vector2D acceleration) {
        if (acceleration == null) {
            throw new IllegalArgumentException("Acceleration cannot be null.");
        }

        this.acceleration = acceleration;
    }

    /**
     * Resets acceleration before the next force calculation.
     */
    public void resetAcceleration() {
        acceleration = new Vector2D(0.0, 0.0);
    }

    /**
     * Adds an acceleration vector to the body's current acceleration.
     */
    public void addAcceleration(Vector2D additionalAcceleration) {
        if (additionalAcceleration == null) {
            throw new IllegalArgumentException("Acceleration cannot be null.");
        }

        acceleration = acceleration.add(additionalAcceleration);
    }

    @Override
    public String toString() {
        return String.format(
                "CelestialBody{name='%s', mass=%e, radius=%e, position=%s, velocity=%s}",
                name,
                mass,
                radius,
                position,
                velocity
        );
    }
}