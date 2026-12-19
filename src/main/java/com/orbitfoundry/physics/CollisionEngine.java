package com.orbitfoundry.physics;

import com.orbitfoundry.math.Vector2D;
import com.orbitfoundry.model.CelestialBody;

/**
 * Handles collision detection and collision merging.
 */
public final class CollisionEngine {

        private CollisionEngine() {
        }

        /**
         * Returns true when the physical radii of two bodies overlap.
         */
        public static boolean areColliding(
                        CelestialBody first,
                        CelestialBody second) {

                if (first == null || second == null) {
                        throw new IllegalArgumentException(
                                        "Bodies cannot be null.");
                }

                double distance = first.getPosition()
                                .distanceTo(
                                                second.getPosition());

                return distance <= first.getRadius()
                                + second.getRadius();
        }

        /**
         * Merges two bodies while conserving linear momentum.
         *
         * Mass:
         * m = m1 + m2
         *
         * Velocity:
         * v = (m1*v1 + m2*v2) / (m1+m2)
         *
         * Radius is estimated by conserving spherical volume.
         */
        public static CelestialBody merge(
                        CelestialBody first,
                        CelestialBody second,
                        String mergedName) {

                if (first == null || second == null) {
                        throw new IllegalArgumentException(
                                        "Bodies cannot be null.");
                }

                double totalMass = first.getMass()
                                + second.getMass();

                Vector2D momentumFirst = first.getVelocity()
                                .multiply(
                                                first.getMass());

                Vector2D momentumSecond = second.getVelocity()
                                .multiply(
                                                second.getMass());

                Vector2D mergedVelocity = momentumFirst
                                .add(momentumSecond)
                                .divide(totalMass);

                Vector2D weightedPosition = first.getPosition()
                                .multiply(
                                                first.getMass())
                                .add(
                                                second.getPosition()
                                                                .multiply(
                                                                                second.getMass()))
                                .divide(totalMass);

                double mergedRadius = Math.cbrt(
                                Math.pow(
                                                first.getRadius(),
                                                3)
                                                +
                                                Math.pow(
                                                                second.getRadius(),
                                                                3));

                return new CelestialBody(
                                mergedName,
                                totalMass,
                                mergedRadius,
                                weightedPosition,
                                mergedVelocity);
        }
}