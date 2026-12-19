package com.orbitfoundry.physics;

import com.orbitfoundry.math.Vector2D;
import com.orbitfoundry.model.CelestialBody;

import java.util.List;

/**
 * Newtonian gravitational calculations used by OrbitFoundry.
 */
public final class GravityEngine {

    public static final double G = 6.67430e-11;

    private GravityEngine() {
    }

    public static Vector2D calculateAcceleration(
            CelestialBody target,
            CelestialBody source) {

        if (target == null || source == null) {
            throw new IllegalArgumentException("Bodies cannot be null.");
        }

        Vector2D displacement = source.getPosition().subtract(target.getPosition());

        double distanceSquared =
                displacement.getX() * displacement.getX()
                + displacement.getY() * displacement.getY();

        if (distanceSquared == 0.0) {
            return new Vector2D(0.0, 0.0);
        }

        double accelerationMagnitude = G * source.getMass() / distanceSquared;
        Vector2D direction = displacement.normalize();

        return direction.multiply(accelerationMagnitude);
    }

    public static void applyGravity(
            CelestialBody first,
            CelestialBody second) {

        if (first == null || second == null) {
            throw new IllegalArgumentException("Bodies cannot be null.");
        }

        first.addAcceleration(calculateAcceleration(first, second));
        second.addAcceleration(calculateAcceleration(second, first));
    }

    /**
     * Gravitational potential energy between two bodies:
     *
     * U = -G(m1*m2)/r
     */
    public static double calculatePotentialEnergy(
            CelestialBody first,
            CelestialBody second) {

        if (first == null || second == null) {
            throw new IllegalArgumentException("Bodies cannot be null.");
        }

        Vector2D displacement = second.getPosition().subtract(first.getPosition());
        double distance = displacement.magnitude();

        if (distance == 0.0) {
            return 0.0;
        }

        return -G * first.getMass() * second.getMass() / distance;
    }

    /**
     * Total gravitational potential energy of an N-body system.
     * Each pair is counted exactly once.
     */
    public static double calculateTotalPotentialEnergy(List<CelestialBody> bodies) {
        if (bodies == null) {
            throw new IllegalArgumentException("Bodies cannot be null.");
        }

        double total = 0.0;

        for (int i = 0; i < bodies.size(); i++) {
            for (int j = i + 1; j < bodies.size(); j++) {
                total += calculatePotentialEnergy(bodies.get(i), bodies.get(j));
            }
        }

        return total;
    }

    public static double calculateTotalKineticEnergy(List<CelestialBody> bodies) {
        if (bodies == null) {
            throw new IllegalArgumentException("Bodies cannot be null.");
        }

        double total = 0.0;

        for (CelestialBody body : bodies) {
            double speed = body.getVelocity().magnitude();
            total += 0.5 * body.getMass() * speed * speed;
        }

        return total;
    }

    public static double calculateTotalMechanicalEnergy(List<CelestialBody> bodies) {
        return calculateTotalKineticEnergy(bodies)
                + calculateTotalPotentialEnergy(bodies);
    }
}