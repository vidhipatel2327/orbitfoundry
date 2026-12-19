package com.orbitfoundry.model;

import com.orbitfoundry.math.Vector2D;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CelestialBodyTest {

        private static final double EPSILON = 1e-9;

        @Test
        void constructorStoresBodyProperties() {
                Vector2D position = new Vector2D(100.0, 200.0);
                Vector2D velocity = new Vector2D(5.0, -3.0);

                CelestialBody body = new CelestialBody(
                                "Test Planet",
                                5.0e24,
                                6.0e6,
                                position,
                                velocity);

                assertEquals("Test Planet", body.getName());
                assertEquals(5.0e24, body.getMass());
                assertEquals(6.0e6, body.getRadius());
                assertSame(position, body.getPosition());
                assertSame(velocity, body.getVelocity());
        }

        @Test
        void newBodyStartsWithZeroAcceleration() {
                CelestialBody body = createBody();

                assertEquals(0.0, body.getAcceleration().getX(), EPSILON);
                assertEquals(0.0, body.getAcceleration().getY(), EPSILON);
        }

        @Test
        void positionCanBeUpdated() {
                CelestialBody body = createBody();

                body.setPosition(new Vector2D(500.0, 750.0));

                assertEquals(500.0, body.getPosition().getX(), EPSILON);
                assertEquals(750.0, body.getPosition().getY(), EPSILON);
        }

        @Test
        void velocityCanBeUpdated() {
                CelestialBody body = createBody();

                body.setVelocity(new Vector2D(10.0, 20.0));

                assertEquals(10.0, body.getVelocity().getX(), EPSILON);
                assertEquals(20.0, body.getVelocity().getY(), EPSILON);
        }

        @Test
        void accelerationCanBeAccumulated() {
                CelestialBody body = createBody();

                body.addAcceleration(new Vector2D(2.0, 3.0));
                body.addAcceleration(new Vector2D(-1.0, 4.0));

                assertEquals(1.0, body.getAcceleration().getX(), EPSILON);
                assertEquals(7.0, body.getAcceleration().getY(), EPSILON);
        }

        @Test
        void resetAccelerationReturnsAccelerationToZero() {
                CelestialBody body = createBody();

                body.addAcceleration(new Vector2D(5.0, -8.0));
                body.resetAcceleration();

                assertEquals(0.0, body.getAcceleration().getX(), EPSILON);
                assertEquals(0.0, body.getAcceleration().getY(), EPSILON);
        }

        @Test
        void blankNameIsRejected() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> new CelestialBody(
                                                " ",
                                                1.0,
                                                1.0,
                                                new Vector2D(0.0, 0.0),
                                                new Vector2D(0.0, 0.0)));
        }

        @Test
        void zeroOrNegativeMassIsRejected() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> new CelestialBody(
                                                "Invalid",
                                                0.0,
                                                1.0,
                                                new Vector2D(0.0, 0.0),
                                                new Vector2D(0.0, 0.0)));

                assertThrows(
                                IllegalArgumentException.class,
                                () -> new CelestialBody(
                                                "Invalid",
                                                -10.0,
                                                1.0,
                                                new Vector2D(0.0, 0.0),
                                                new Vector2D(0.0, 0.0)));
        }

        @Test
        void zeroOrNegativeRadiusIsRejected() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> new CelestialBody(
                                                "Invalid",
                                                1.0,
                                                0.0,
                                                new Vector2D(0.0, 0.0),
                                                new Vector2D(0.0, 0.0)));

                assertThrows(
                                IllegalArgumentException.class,
                                () -> new CelestialBody(
                                                "Invalid",
                                                1.0,
                                                -10.0,
                                                new Vector2D(0.0, 0.0),
                                                new Vector2D(0.0, 0.0)));
        }

        @Test
        void nullVectorsAreRejected() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> new CelestialBody(
                                                "Invalid",
                                                1.0,
                                                1.0,
                                                null,
                                                new Vector2D(0.0, 0.0)));

                assertThrows(
                                IllegalArgumentException.class,
                                () -> new CelestialBody(
                                                "Invalid",
                                                1.0,
                                                1.0,
                                                new Vector2D(0.0, 0.0),
                                                null));
        }

        private CelestialBody createBody() {
                return new CelestialBody(
                                "Test Body",
                                1.0e20,
                                1.0e6,
                                new Vector2D(0.0, 0.0),
                                new Vector2D(0.0, 0.0));
        }
}