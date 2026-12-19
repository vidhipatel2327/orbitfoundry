package com.orbitfoundry.physics;

import com.orbitfoundry.math.Vector2D;
import com.orbitfoundry.model.CelestialBody;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GravityEngineTest {

        private static final double EARTH_MASS = 5.972e24;
        private static final double EARTH_RADIUS = 6.371e6;
        private static final double SUN_MASS = 1.989e30;
        private static final double SUN_RADIUS = 6.9634e8;
        private static final double AU = 1.496e11;

        @Test
        void earthAcceleratesTowardSunAtExpectedRate() {
                CelestialBody sun = createSun();
                CelestialBody earth = createEarth();

                Vector2D acceleration = GravityEngine.calculateAcceleration(earth, sun);

                assertTrue(acceleration.getX() < 0.0);
                assertEquals(0.0, acceleration.getY(), 1e-12);
                assertEquals(0.00593, acceleration.magnitude(), 1e-5);
        }

        @Test
        void sunAcceleratesTowardEarth() {
                CelestialBody sun = createSun();
                CelestialBody earth = createEarth();

                Vector2D acceleration = GravityEngine.calculateAcceleration(sun, earth);

                assertTrue(acceleration.getX() > 0.0);
                assertEquals(0.0, acceleration.getY(), 1e-12);
        }

        @Test
        void moreMassiveSourceProducesGreaterAcceleration() {
                CelestialBody target = body(
                                "Target",
                                1.0e10,
                                1.0,
                                0.0,
                                0.0,
                                0.0,
                                0.0);

                CelestialBody smallSource = body(
                                "Small",
                                1.0e20,
                                1.0,
                                1000.0,
                                0.0,
                                0.0,
                                0.0);

                CelestialBody largeSource = body(
                                "Large",
                                2.0e20,
                                1.0,
                                1000.0,
                                0.0,
                                0.0,
                                0.0);

                double smallAcceleration = GravityEngine.calculateAcceleration(
                                target,
                                smallSource).magnitude();

                double largeAcceleration = GravityEngine.calculateAcceleration(
                                target,
                                largeSource).magnitude();

                assertEquals(
                                smallAcceleration * 2.0,
                                largeAcceleration,
                                1e-9);
        }

        @Test
        void doublingDistanceReducesAccelerationByFactorOfFour() {
                CelestialBody target = body(
                                "Target",
                                1.0e10,
                                1.0,
                                0.0,
                                0.0,
                                0.0,
                                0.0);

                CelestialBody nearSource = body(
                                "Near",
                                1.0e20,
                                1.0,
                                1000.0,
                                0.0,
                                0.0,
                                0.0);

                CelestialBody farSource = body(
                                "Far",
                                1.0e20,
                                1.0,
                                2000.0,
                                0.0,
                                0.0,
                                0.0);

                double nearAcceleration = GravityEngine.calculateAcceleration(
                                target,
                                nearSource).magnitude();

                double farAcceleration = GravityEngine.calculateAcceleration(
                                target,
                                farSource).magnitude();

                assertEquals(
                                nearAcceleration / 4.0,
                                farAcceleration,
                                1e-9);
        }

        @Test
        void gravityIsAppliedToBothBodiesInOppositeDirections() {
                CelestialBody sun = createSun();
                CelestialBody earth = createEarth();

                GravityEngine.applyGravity(sun, earth);

                assertTrue(sun.getAcceleration().getX() > 0.0);
                assertTrue(earth.getAcceleration().getX() < 0.0);

                assertEquals(
                                0.0,
                                sun.getAcceleration().getY(),
                                1e-12);

                assertEquals(
                                0.0,
                                earth.getAcceleration().getY(),
                                1e-12);
        }

        @Test
        void overlappingBodiesDoNotProduceUndefinedAcceleration() {
                CelestialBody first = body(
                                "First",
                                1.0e20,
                                1.0,
                                0.0,
                                0.0,
                                0.0,
                                0.0);

                CelestialBody second = body(
                                "Second",
                                1.0e20,
                                1.0,
                                0.0,
                                0.0,
                                0.0,
                                0.0);

                Vector2D acceleration = GravityEngine.calculateAcceleration(
                                first,
                                second);

                assertEquals(0.0, acceleration.getX());
                assertEquals(0.0, acceleration.getY());
        }

        @Test
        void gravitationalPotentialEnergyIsNegative() {
                CelestialBody sun = createSun();
                CelestialBody earth = createEarth();

                double energy = GravityEngine.calculatePotentialEnergy(
                                sun,
                                earth);

                assertTrue(energy < 0.0);
        }

        @Test
        void potentialEnergyMatchesNewtonianFormula() {
                CelestialBody first = body(
                                "First",
                                2.0e10,
                                1.0,
                                0.0,
                                0.0,
                                0.0,
                                0.0);

                CelestialBody second = body(
                                "Second",
                                3.0e10,
                                1.0,
                                100.0,
                                0.0,
                                0.0,
                                0.0);

                double expected = -GravityEngine.G
                                * first.getMass()
                                * second.getMass()
                                / 100.0;

                double actual = GravityEngine.calculatePotentialEnergy(
                                first,
                                second);

                assertEquals(
                                expected,
                                actual,
                                Math.abs(expected) * 1e-12);
        }

        @Test
        void overlappingBodiesHaveZeroPotentialEnergy() {
                CelestialBody first = body(
                                "First",
                                10.0,
                                1.0,
                                0.0,
                                0.0,
                                0.0,
                                0.0);

                CelestialBody second = body(
                                "Second",
                                20.0,
                                1.0,
                                0.0,
                                0.0,
                                0.0,
                                0.0);

                assertEquals(
                                0.0,
                                GravityEngine.calculatePotentialEnergy(
                                                first,
                                                second));
        }

        @Test
        void totalPotentialEnergyCountsEachPairOnce() {
                CelestialBody first = body(
                                "First",
                                10.0,
                                1.0,
                                0.0,
                                0.0,
                                0.0,
                                0.0);

                CelestialBody second = body(
                                "Second",
                                20.0,
                                1.0,
                                10.0,
                                0.0,
                                0.0,
                                0.0);

                CelestialBody third = body(
                                "Third",
                                30.0,
                                1.0,
                                0.0,
                                20.0,
                                0.0,
                                0.0);

                double expected = GravityEngine.calculatePotentialEnergy(first, second)
                                + GravityEngine.calculatePotentialEnergy(first, third)
                                + GravityEngine.calculatePotentialEnergy(second, third);

                double actual = GravityEngine.calculateTotalPotentialEnergy(
                                List.of(
                                                first,
                                                second,
                                                third));

                assertEquals(
                                expected,
                                actual,
                                Math.abs(expected) * 1e-12);
        }

        @Test
        void kineticEnergyMatchesClassicalFormula() {
                CelestialBody body = body(
                                "Traveler",
                                10.0,
                                1.0,
                                0.0,
                                0.0,
                                3.0,
                                4.0);

                // Speed = 5 m/s.
                // KE = 0.5 * 10 * 25 = 125 J.
                double energy = GravityEngine.calculateTotalKineticEnergy(
                                List.of(body));

                assertEquals(
                                125.0,
                                energy,
                                1e-9);
        }

        @Test
        void totalKineticEnergyAddsEnergyOfEveryBody() {
                CelestialBody first = body(
                                "First",
                                2.0,
                                1.0,
                                0.0,
                                0.0,
                                3.0,
                                4.0);

                CelestialBody second = body(
                                "Second",
                                4.0,
                                1.0,
                                0.0,
                                0.0,
                                0.0,
                                2.0);

                // First: 0.5 * 2 * 25 = 25 J
                // Second: 0.5 * 4 * 4 = 8 J
                assertEquals(
                                33.0,
                                GravityEngine.calculateTotalKineticEnergy(
                                                List.of(
                                                                first,
                                                                second)),
                                1e-9);
        }

        @Test
        void stationaryBodiesHaveZeroKineticEnergy() {
                CelestialBody body = body(
                                "Stationary",
                                100.0,
                                1.0,
                                0.0,
                                0.0,
                                0.0,
                                0.0);

                assertEquals(
                                0.0,
                                GravityEngine.calculateTotalKineticEnergy(
                                                List.of(body)));
        }

        @Test
        void mechanicalEnergyEqualsKineticPlusPotentialEnergy() {
                CelestialBody sun = createSun();
                CelestialBody earth = createEarth();

                List<CelestialBody> bodies = List.of(
                                sun,
                                earth);

                double kinetic = GravityEngine.calculateTotalKineticEnergy(
                                bodies);

                double potential = GravityEngine.calculateTotalPotentialEnergy(
                                bodies);

                double mechanical = GravityEngine.calculateTotalMechanicalEnergy(
                                bodies);

                assertEquals(
                                kinetic + potential,
                                mechanical,
                                Math.abs(mechanical) * 1e-12);
        }

        @Test
        void emptySystemHasZeroEnergy() {
                List<CelestialBody> bodies = List.of();

                assertEquals(
                                0.0,
                                GravityEngine.calculateTotalKineticEnergy(
                                                bodies));

                assertEquals(
                                0.0,
                                GravityEngine.calculateTotalPotentialEnergy(
                                                bodies));

                assertEquals(
                                0.0,
                                GravityEngine.calculateTotalMechanicalEnergy(
                                                bodies));
        }

        @Test
        void nullEnergyListsAreRejected() {
                assertThrows(
                                IllegalArgumentException.class,
                                () -> GravityEngine.calculateTotalKineticEnergy(
                                                null));

                assertThrows(
                                IllegalArgumentException.class,
                                () -> GravityEngine.calculateTotalPotentialEnergy(
                                                null));

                assertThrows(
                                IllegalArgumentException.class,
                                () -> GravityEngine.calculateTotalMechanicalEnergy(
                                                null));
        }

        @Test
        void nullBodiesAreRejected() {
                CelestialBody earth = createEarth();

                assertThrows(
                                IllegalArgumentException.class,
                                () -> GravityEngine.calculateAcceleration(
                                                null,
                                                earth));

                assertThrows(
                                IllegalArgumentException.class,
                                () -> GravityEngine.calculateAcceleration(
                                                earth,
                                                null));

                assertThrows(
                                IllegalArgumentException.class,
                                () -> GravityEngine.calculatePotentialEnergy(
                                                null,
                                                earth));

                assertThrows(
                                IllegalArgumentException.class,
                                () -> GravityEngine.calculatePotentialEnergy(
                                                earth,
                                                null));

                assertThrows(
                                IllegalArgumentException.class,
                                () -> GravityEngine.applyGravity(
                                                null,
                                                earth));

                assertThrows(
                                IllegalArgumentException.class,
                                () -> GravityEngine.applyGravity(
                                                earth,
                                                null));
        }

        private CelestialBody createSun() {
                return new CelestialBody(
                                "Sun",
                                SUN_MASS,
                                SUN_RADIUS,
                                new Vector2D(0.0, 0.0),
                                new Vector2D(0.0, 0.0));
        }

        private CelestialBody createEarth() {
                return new CelestialBody(
                                "Earth",
                                EARTH_MASS,
                                EARTH_RADIUS,
                                new Vector2D(AU, 0.0),
                                new Vector2D(0.0, 29_780.0));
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
                                new Vector2D(vx, vy));
        }
}