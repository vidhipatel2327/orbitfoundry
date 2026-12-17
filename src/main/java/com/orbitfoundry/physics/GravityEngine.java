package com.orbitfoundry.physics;

import com.orbitfoundry.math.Vector2D;
import com.orbitfoundry.model.CelestialBody;

/**
 * Performs gravitational calculations between celestial bodies.
 *
 * All calculations use SI units:
 * mass         -> kilograms
 * distance     -> meters
 * acceleration -> meters per second squared
 */
public final class GravityEngine {

    /**
     * Newtonian gravitational constant in m^3 kg^-1 s^-2.
     */
    public static final double G = 6.67430e-11;

    private GravityEngine() {
        // Utility class - prevent instantiation.
    }

    /**
     * Calculates the gravitational acceleration experienced by one body
     * because of another body.
     *
     * @param target the body experiencing the acceleration
     * @param source the body producing the gravitational field
     * @return acceleration vector acting on the target
     */
    public static Vector2D calculateAcceleration(
            CelestialBody target,
            CelestialBody source) {

        if (target == null || source == null) {
            throw new IllegalArgumentException("Bodies cannot be null.");
        }

        Vector2D displacement =
                source.getPosition().subtract(target.getPosition());

        double distanceSquared =
                displacement.getX() * displacement.getX()
                + displacement.getY() * displacement.getY();

        if (distanceSquared == 0.0) {
            return new Vector2D(0.0, 0.0);
        }

        double accelerationMagnitude =
                G * source.getMass() / distanceSquared;

        Vector2D direction = displacement.normalize();

        return direction.multiply(accelerationMagnitude);
    }

    /**
     * Applies the gravitational interaction between two bodies.
     *
     * Each body receives the acceleration caused by the other.
     */
    public static void applyGravity(
            CelestialBody first,
            CelestialBody second) {

        if (first == null || second == null) {
            throw new IllegalArgumentException("Bodies cannot be null.");
        }

        Vector2D accelerationOnFirst =
                calculateAcceleration(first, second);

        Vector2D accelerationOnSecond =
                calculateAcceleration(second, first);

        first.addAcceleration(accelerationOnFirst);
        second.addAcceleration(accelerationOnSecond);
    }
}