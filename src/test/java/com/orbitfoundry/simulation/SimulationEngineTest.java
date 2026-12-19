package com.orbitfoundry.simulation;

import com.orbitfoundry.math.Vector2D;
import com.orbitfoundry.model.CelestialBody;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SimulationEngineTest {

    private static final double SUN_MASS = 1.989e30;
    private static final double SUN_RADIUS = 6.9634e8;
    private static final double EARTH_MASS = 5.972e24;
    private static final double EARTH_RADIUS = 6.371e6;
    private static final double AU = 1.496e11;

    @Test
    void newSimulationStartsEmptyAtTimeZero() {
        SimulationEngine engine = new SimulationEngine();

        assertTrue(engine.getBodies().isEmpty());
        assertEquals(0.0, engine.getElapsedTime());
        assertEquals(
                SimulationEngine.Integrator.SEMI_IMPLICIT_EULER,
                engine.getIntegrator()
        );
    }

    @Test
    void bodyCanBeAddedAndRemoved() {
        SimulationEngine engine = new SimulationEngine();
        CelestialBody body = createEarth();

        engine.addBody(body);

        assertEquals(1, engine.getBodies().size());
        assertSame(body, engine.getBodies().get(0));

        assertTrue(engine.removeBody(body));
        assertTrue(engine.getBodies().isEmpty());
    }

    @Test
    void nullBodyCannotBeAdded() {
        SimulationEngine engine = new SimulationEngine();

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.addBody(null)
        );
    }

    @Test
    void returnedBodyListCannotBeModified() {
        SimulationEngine engine = new SimulationEngine();
        engine.addBody(createEarth());

        List<CelestialBody> bodies = engine.getBodies();

        assertThrows(
                UnsupportedOperationException.class,
                bodies::clear
        );
    }

    @Test
    void invalidDeltaTimeIsRejected() {
        SimulationEngine engine = new SimulationEngine();

        assertThrows(IllegalArgumentException.class, () -> engine.step(0.0));
        assertThrows(IllegalArgumentException.class, () -> engine.step(-1.0));
        assertThrows(IllegalArgumentException.class, () -> engine.step(Double.NaN));
        assertThrows(
                IllegalArgumentException.class,
                () -> engine.step(Double.POSITIVE_INFINITY)
        );
    }

    @Test
    void elapsedTimeAdvancesWithEachStep() {
        SimulationEngine engine = new SimulationEngine();

        engine.step(10.0);
        engine.step(20.0);

        assertEquals(30.0, engine.getElapsedTime(), 1e-9);
    }

    @Test
    void elapsedTimeCanBeRestored() {
        SimulationEngine engine = new SimulationEngine();

        engine.setElapsedTime(12345.0);

        assertEquals(12345.0, engine.getElapsedTime(), 1e-9);
    }

    @Test
    void invalidElapsedTimeIsRejected() {
        SimulationEngine engine = new SimulationEngine();

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.setElapsedTime(-1.0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.setElapsedTime(Double.NaN)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.setElapsedTime(Double.POSITIVE_INFINITY)
        );
    }

    @Test
    void integratorCanBeChanged() {
        SimulationEngine engine = new SimulationEngine();

        engine.setIntegrator(SimulationEngine.Integrator.VELOCITY_VERLET);

        assertEquals(
                SimulationEngine.Integrator.VELOCITY_VERLET,
                engine.getIntegrator()
        );
    }

    @Test
    void nullIntegratorIsRejected() {
        SimulationEngine engine = new SimulationEngine();

        assertThrows(
                IllegalArgumentException.class,
                () -> engine.setIntegrator(null)
        );
    }

    @Test
    void bodyWithNoGravityMovesAtConstantVelocityUsingEuler() {
        SimulationEngine engine = new SimulationEngine();

        CelestialBody body = new CelestialBody(
                "Traveler",
                1.0,
                1.0,
                new Vector2D(0.0, 0.0),
                new Vector2D(10.0, 5.0)
        );

        engine.addBody(body);
        engine.step(2.0);

        assertEquals(20.0, body.getPosition().getX(), 1e-9);
        assertEquals(10.0, body.getPosition().getY(), 1e-9);
        assertEquals(10.0, body.getVelocity().getX(), 1e-9);
        assertEquals(5.0, body.getVelocity().getY(), 1e-9);
    }

    @Test
    void bodyWithNoGravityMovesAtConstantVelocityUsingVerlet() {
        SimulationEngine engine = new SimulationEngine();
        engine.setIntegrator(SimulationEngine.Integrator.VELOCITY_VERLET);

        CelestialBody body = new CelestialBody(
                "Traveler",
                1.0,
                1.0,
                new Vector2D(0.0, 0.0),
                new Vector2D(10.0, 5.0)
        );

        engine.addBody(body);
        engine.step(2.0);

        assertEquals(20.0, body.getPosition().getX(), 1e-9);
        assertEquals(10.0, body.getPosition().getY(), 1e-9);
        assertEquals(10.0, body.getVelocity().getX(), 1e-9);
        assertEquals(5.0, body.getVelocity().getY(), 1e-9);
    }

    @Test
    void twoBodiesAccelerateTowardEachOther() {
        SimulationEngine engine = new SimulationEngine();

        CelestialBody left = new CelestialBody(
                "Left",
                1.0e20,
                1.0,
                new Vector2D(-1000.0, 0.0),
                new Vector2D(0.0, 0.0)
        );

        CelestialBody right = new CelestialBody(
                "Right",
                1.0e20,
                1.0,
                new Vector2D(1000.0, 0.0),
                new Vector2D(0.0, 0.0)
        );

        engine.addBody(left);
        engine.addBody(right);
        engine.step(1.0);

        assertTrue(left.getVelocity().getX() > 0.0);
        assertTrue(right.getVelocity().getX() < 0.0);
    }

    @Test
    void velocityVerletAcceleratesBodiesTowardEachOther() {
        SimulationEngine engine = new SimulationEngine();
        engine.setIntegrator(SimulationEngine.Integrator.VELOCITY_VERLET);

        CelestialBody left = new CelestialBody(
                "Left",
                1.0e20,
                1.0,
                new Vector2D(-1000.0, 0.0),
                new Vector2D(0.0, 0.0)
        );

        CelestialBody right = new CelestialBody(
                "Right",
                1.0e20,
                1.0,
                new Vector2D(1000.0, 0.0),
                new Vector2D(0.0, 0.0)
        );

        engine.addBody(left);
        engine.addBody(right);
        engine.step(0.1);

        assertTrue(left.getVelocity().getX() > 0.0);
        assertTrue(right.getVelocity().getX() < 0.0);
    }

    @Test
    void earthRemainsNearSolarOrbitAfterOneYearUsingEuler() {
        SimulationEngine engine = createSolarSystemPair();

        CelestialBody sun = engine.getBodies().get(0);
        CelestialBody earth = engine.getBodies().get(1);

        for (int day = 0; day < 365; day++) {
            engine.step(86_400.0);
        }

        double distance = earth.getPosition()
                .subtract(sun.getPosition())
                .magnitude();

        assertEquals(AU, distance, AU * 0.05);
    }

    @Test
    void earthRemainsNearSolarOrbitAfterOneYearUsingVelocityVerlet() {
        SimulationEngine engine = createSolarSystemPair();
        engine.setIntegrator(SimulationEngine.Integrator.VELOCITY_VERLET);

        CelestialBody sun = engine.getBodies().get(0);
        CelestialBody earth = engine.getBodies().get(1);

        for (int day = 0; day < 365; day++) {
            engine.step(86_400.0);
        }

        double distance = earth.getPosition()
                .subtract(sun.getPosition())
                .magnitude();

        assertEquals(AU, distance, AU * 0.02);
    }

    @Test
    void velocityVerletAdvancesElapsedTimeNormally() {
        SimulationEngine engine = new SimulationEngine();
        engine.setIntegrator(SimulationEngine.Integrator.VELOCITY_VERLET);

        engine.step(100.0);
        engine.step(250.0);

        assertEquals(350.0, engine.getElapsedTime(), 1e-9);
    }

    private SimulationEngine createSolarSystemPair() {
        SimulationEngine engine = new SimulationEngine();
        engine.addBody(createSun());
        engine.addBody(createEarth());
        return engine;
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
                new Vector2D(AU, 0.0),
                new Vector2D(0.0, 29_780.0)
        );
    }
}