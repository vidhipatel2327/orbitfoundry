package com.orbitfoundry.physics;

import com.orbitfoundry.math.Vector2D;
import com.orbitfoundry.model.CelestialBody;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CollisionEngineTest {

    private static final double EPSILON = 1e-9;

    @Test
    void overlappingBodiesAreDetected() {
        CelestialBody first = body(
                "A", 10.0, 5.0,
                0.0, 0.0,
                0.0, 0.0
        );

        CelestialBody second = body(
                "B", 10.0, 5.0,
                9.0, 0.0,
                0.0, 0.0
        );

        assertTrue(CollisionEngine.areColliding(first, second));
    }

    @Test
    void touchingBodiesAreConsideredColliding() {
        CelestialBody first = body(
                "A", 10.0, 5.0,
                0.0, 0.0,
                0.0, 0.0
        );

        CelestialBody second = body(
                "B", 10.0, 5.0,
                10.0, 0.0,
                0.0, 0.0
        );

        assertTrue(CollisionEngine.areColliding(first, second));
    }

    @Test
    void separatedBodiesAreNotColliding() {
        CelestialBody first = body(
                "A", 10.0, 5.0,
                0.0, 0.0,
                0.0, 0.0
        );

        CelestialBody second = body(
                "B", 10.0, 5.0,
                10.01, 0.0,
                0.0, 0.0
        );

        assertFalse(CollisionEngine.areColliding(first, second));
    }

    @Test
    void nullBodiesAreRejectedDuringCollisionCheck() {
        CelestialBody body = body(
                "A", 10.0, 1.0,
                0.0, 0.0,
                0.0, 0.0
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> CollisionEngine.areColliding(null, body)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> CollisionEngine.areColliding(body, null)
        );
    }

    @Test
    void mergeAddsMasses() {
        CelestialBody first = body(
                "A", 4.0, 2.0,
                0.0, 0.0,
                0.0, 0.0
        );

        CelestialBody second = body(
                "B", 6.0, 2.0,
                0.0, 0.0,
                0.0, 0.0
        );

        CelestialBody merged = CollisionEngine.merge(
                first,
                second,
                "Merged"
        );

        assertEquals(10.0, merged.getMass(), EPSILON);
        assertEquals("Merged", merged.getName());
    }

    @Test
    void mergeConservesLinearMomentum() {
        CelestialBody first = body(
                "A", 2.0, 1.0,
                0.0, 0.0,
                10.0, 4.0
        );

        CelestialBody second = body(
                "B", 3.0, 1.0,
                0.0, 0.0,
                -2.0, 8.0
        );

        double momentumXBefore =
                first.getMass() * first.getVelocity().getX()
                        + second.getMass() * second.getVelocity().getX();

        double momentumYBefore =
                first.getMass() * first.getVelocity().getY()
                        + second.getMass() * second.getVelocity().getY();

        CelestialBody merged = CollisionEngine.merge(
                first,
                second,
                "Merged"
        );

        double momentumXAfter =
                merged.getMass() * merged.getVelocity().getX();

        double momentumYAfter =
                merged.getMass() * merged.getVelocity().getY();

        assertEquals(momentumXBefore, momentumXAfter, EPSILON);
        assertEquals(momentumYBefore, momentumYAfter, EPSILON);
    }

    @Test
    void mergeUsesCenterOfMassPosition() {
        CelestialBody first = body(
                "A", 1.0, 1.0,
                0.0, 0.0,
                0.0, 0.0
        );

        CelestialBody second = body(
                "B", 3.0, 1.0,
                8.0, 4.0,
                0.0, 0.0
        );

        CelestialBody merged = CollisionEngine.merge(
                first,
                second,
                "Merged"
        );

        assertEquals(6.0, merged.getPosition().getX(), EPSILON);
        assertEquals(3.0, merged.getPosition().getY(), EPSILON);
    }

    @Test
    void mergeConservesCombinedSphericalVolume() {
        CelestialBody first = body(
                "A", 1.0, 2.0,
                0.0, 0.0,
                0.0, 0.0
        );

        CelestialBody second = body(
                "B", 1.0, 3.0,
                0.0, 0.0,
                0.0, 0.0
        );

        CelestialBody merged = CollisionEngine.merge(
                first,
                second,
                "Merged"
        );

        double expectedRadius = Math.cbrt(
                Math.pow(2.0, 3)
                        + Math.pow(3.0, 3)
        );

        assertEquals(
                expectedRadius,
                merged.getRadius(),
                EPSILON
        );
    }

    @Test
    void nullBodiesAreRejectedDuringMerge() {
        CelestialBody body = body(
                "A", 1.0, 1.0,
                0.0, 0.0,
                0.0, 0.0
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> CollisionEngine.merge(null, body, "Merged")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> CollisionEngine.merge(body, null, "Merged")
        );
    }

    private CelestialBody body(
            String name,
            double mass,
            double radius,
            double x,
            double y,
            double vx,
            double vy) {

        return new CelestialBody(
                name,
                mass,
                radius,
                new Vector2D(x, y),
                new Vector2D(vx, vy)
        );
    }
}