package com.orbitfoundry.physics;

import com.orbitfoundry.math.Vector2D;
import com.orbitfoundry.model.CelestialBody;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GravityEngineTest {

    private static final double EARTH_MASS = 5.972e24;
    private static final double EARTH_RADIUS = 6.371e6;

    private static final double SUN_MASS = 1.989e30;
    private static final double SUN_RADIUS = 6.9634e8;

    private static final double ASTRONOMICAL_UNIT = 1.496e11;

    @Test
    void earthAcceleratesTowardSunAtExpectedRate() {
        CelestialBody sun = createSun();
        CelestialBody earth = createEarth();

        Vector2D acceleration =
                GravityEngine.calculateAcceleration(earth, sun);

        // Earth is positioned to the right of the Sun,
        // so its acceleration should point left.
        assertTrue(acceleration.getX() < 0.0);
        assertEquals(0.0, acceleration.getY(), 1e-12);

        // Expected solar gravitational acceleration at Earth's orbit:
        // approximately 0.00593 m/s^2.
        assertEquals(0.00593, acceleration.magnitude(), 1e-5);
    }

    @Test
    void sunAcceleratesTowardEarth() {
        CelestialBody sun = createSun();
        CelestialBody earth = createEarth();

        Vector2D acceleration =
                GravityEngine.calculateAcceleration(sun, earth);

        // Earth is to the right of the Sun.
        assertTrue(acceleration.getX() > 0.0);
        assertEquals(0.0, acceleration.getY(), 1e-12);
    }

    @Test
    void moreMassiveSourceProducesGreaterAcceleration() {
        CelestialBody target = new CelestialBody(
                "Target",
                1.0e10,
                1.0,
                new Vector2D(0.0, 0.0),
                new Vector2D(0.0, 0.0)
        );

        CelestialBody smallSource = new CelestialBody(
                "Small",
                1.0e20,
                1.0,
                new Vector2D(1000.0, 0.0),
                new Vector2D(0.0, 0.0)
        );

        CelestialBody largeSource = new CelestialBody(
                "Large",
                2.0e20,
                1.0,
                new Vector2D(1000.0, 0.0),
                new Vector2D(0.0, 0.0)
        );

        double smallAcceleration =
                GravityEngine.calculateAcceleration(
                        target, smallSource).magnitude();

        double largeAcceleration =
                GravityEngine.calculateAcceleration(
                        target, largeSource).magnitude();

        assertEquals(
                smallAcceleration * 2.0,
                largeAcceleration,
                1e-9
        );
    }

    @Test
    void doublingDistanceReducesAccelerationByFactorOfFour() {
        CelestialBody target = new CelestialBody(
                "Target",
                1.0e10,
                1.0,
                new Vector2D(0.0, 0.0),
                new Vector2D(0.0, 0.0)
        );

        CelestialBody nearSource = new CelestialBody(
                "Near",
                1.0e20,
                1.0,
                new Vector2D(1000.0, 0.0),
                new Vector2D(0.0, 0.0)
        );

        CelestialBody farSource = new CelestialBody(
                "Far",
                1.0e20,
                1.0,
                new Vector2D(2000.0, 0.0),
                new Vector2D(0.0, 0.0)
        );

        double nearAcceleration =
                GravityEngine.calculateAcceleration(
                        target, nearSource).magnitude();

        double farAcceleration =
                GravityEngine.calculateAcceleration(
                        target, farSource).magnitude();

        assertEquals(
                nearAcceleration / 4.0,
                farAcceleration,
                1e-9
        );
    }

    @Test
    void gravityIsAppliedToBothBodiesInOppositeDirections() {
        CelestialBody sun = createSun();
        CelestialBody earth = createEarth();

        GravityEngine.applyGravity(sun, earth);

        assertTrue(sun.getAcceleration().getX() > 0.0);
        assertTrue(earth.getAcceleration().getX() < 0.0);

        assertEquals(0.0, sun.getAcceleration().getY(), 1e-12);
        assertEquals(0.0, earth.getAcceleration().getY(), 1e-12);
    }

    @Test
    void overlappingBodiesDoNotProduceUndefinedAcceleration() {
        CelestialBody first = new CelestialBody(
                "First",
                1.0e20,
                1.0,
                new Vector2D(0.0, 0.0),
                new Vector2D(0.0, 0.0)
        );

        CelestialBody second = new CelestialBody(
                "Second",
                1.0e20,
                1.0,
                new Vector2D(0.0, 0.0),
                new Vector2D(0.0, 0.0)
        );

        Vector2D acceleration =
                GravityEngine.calculateAcceleration(first, second);

        assertEquals(0.0, acceleration.getX());
        assertEquals(0.0, acceleration.getY());
    }

    @Test
    void nullBodiesAreRejected() {
        CelestialBody earth = createEarth();

        assertThrows(
                IllegalArgumentException.class,
                () -> GravityEngine.calculateAcceleration(null, earth)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> GravityEngine.calculateAcceleration(earth, null)
        );
    }

    private CelestialBody createSun() {
        return new CelestialBody(
                "Sun",
                SUN_MASS,
                SUN_RADIUS,
                new Vector2D(0.0, 0.0),
                new Vector2D(0.0, 0.0)
        );
    }

    private CelestialBody createEarth() {
        return new CelestialBody(
                "Earth",
                EARTH_MASS,
                EARTH_RADIUS,
                new Vector2D(ASTRONOMICAL_UNIT, 0.0),
                new Vector2D(0.0, 29_780.0)
        );
    }
}