package com.orbitfoundry.persistence;

import com.orbitfoundry.math.Vector2D;
import com.orbitfoundry.model.CelestialBody;
import com.orbitfoundry.simulation.SimulationEngine;

import javafx.scene.paint.Color;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SimulationPersistenceTest {

    @TempDir
    Path tempDirectory;

    @Test
    void simulationCanBeSavedAndLoaded() throws IOException {
        SimulationEngine simulation = new SimulationEngine();

        simulation.setIntegrator(
                SimulationEngine.Integrator.VELOCITY_VERLET
        );

        simulation.setElapsedTime(123456.0);

        CelestialBody earth = new CelestialBody(
                "Earth",
                5.972e24,
                6.371e6,
                new Vector2D(1.496e11, 200.0),
                new Vector2D(-10.0, 29_780.0)
        );

        simulation.addBody(earth);

        Map<CelestialBody, Color> colors = new HashMap<>();
        colors.put(earth, Color.web("#38BDF8"));

        File file = tempDirectory
                .resolve("simulation.orbit")
                .toFile();

        SimulationPersistence.save(
                file,
                simulation,
                colors,
                1800.0,
                false,
                true
        );

        SimulationPersistence.LoadedSimulation loaded =
                SimulationPersistence.load(file);

        assertEquals(123456.0, loaded.getElapsedTime(), 1e-9);

        assertEquals(
                SimulationEngine.Integrator.VELOCITY_VERLET,
                loaded.getIntegrator()
        );

        assertEquals(1800.0, loaded.getTimeStep(), 1e-9);
        assertFalse(loaded.isCollisionsEnabled());
        assertTrue(loaded.isTrailsVisible());
        assertEquals(1, loaded.getBodies().size());
    }

    @Test
    void bodyPropertiesSurviveRoundTrip() throws IOException {
        SimulationEngine simulation = new SimulationEngine();

        CelestialBody body = new CelestialBody(
                "Test Planet",
                8.25e24,
                7.5e6,
                new Vector2D(100.5, -250.25),
                new Vector2D(-15.75, 30.125)
        );

        simulation.addBody(body);

        Map<CelestialBody, Color> colors = new HashMap<>();
        colors.put(body, Color.web("#EC4899"));

        File file = tempDirectory
                .resolve("body.orbit")
                .toFile();

        SimulationPersistence.save(
                file,
                simulation,
                colors,
                3600.0,
                true,
                true
        );

        SimulationPersistence.BodyState state =
                SimulationPersistence
                        .load(file)
                        .getBodies()
                        .get(0);

        CelestialBody restored = state.createBody();

        assertEquals("Test Planet", restored.getName());
        assertEquals(8.25e24, restored.getMass(), 1.0e10);
        assertEquals(7.5e6, restored.getRadius(), 1e-9);

        assertEquals(
                100.5,
                restored.getPosition().getX(),
                1e-9
        );

        assertEquals(
                -250.25,
                restored.getPosition().getY(),
                1e-9
        );

        assertEquals(
                -15.75,
                restored.getVelocity().getX(),
                1e-9
        );

        assertEquals(
                30.125,
                restored.getVelocity().getY(),
                1e-9
        );

        assertEquals("#EC4899", state.getColor());
    }

    @Test
    void multipleBodiesSurviveRoundTrip() throws IOException {
        SimulationEngine simulation = new SimulationEngine();

        CelestialBody first = new CelestialBody(
                "First",
                1.0e20,
                1000.0,
                new Vector2D(-100.0, 0.0),
                new Vector2D(0.0, -5.0)
        );

        CelestialBody second = new CelestialBody(
                "Second",
                2.0e20,
                2000.0,
                new Vector2D(100.0, 0.0),
                new Vector2D(0.0, 5.0)
        );

        simulation.addBody(first);
        simulation.addBody(second);

        Map<CelestialBody, Color> colors = new HashMap<>();
        colors.put(first, Color.web("#22C55E"));
        colors.put(second, Color.web("#F97316"));

        File file = tempDirectory
                .resolve("multiple.orbit")
                .toFile();

        SimulationPersistence.save(
                file,
                simulation,
                colors,
                60.0,
                true,
                false
        );

        SimulationPersistence.LoadedSimulation loaded =
                SimulationPersistence.load(file);

        assertEquals(2, loaded.getBodies().size());
        assertEquals("First", loaded.getBodies().get(0).getName());
        assertEquals("Second", loaded.getBodies().get(1).getName());
        assertFalse(loaded.isTrailsVisible());
    }

    @Test
    void specialCharactersInBodyNameSurviveRoundTrip() throws IOException {
        SimulationEngine simulation = new SimulationEngine();

        CelestialBody body = new CelestialBody(
                "Alpha|Beta\\Test",
                1.0,
                1.0,
                new Vector2D(0.0, 0.0),
                new Vector2D(0.0, 0.0)
        );

        simulation.addBody(body);

        Map<CelestialBody, Color> colors = new HashMap<>();
        colors.put(body, Color.web("#A78BFA"));

        File file = tempDirectory
                .resolve("escaped.orbit")
                .toFile();

        SimulationPersistence.save(
                file,
                simulation,
                colors,
                1.0,
                true,
                true
        );

        SimulationPersistence.BodyState state =
                SimulationPersistence
                        .load(file)
                        .getBodies()
                        .get(0);

        assertEquals(
                "Alpha|Beta\\Test",
                state.getName()
        );
    }

    @Test
    void invalidHeaderIsRejected() throws IOException {
        Path file = tempDirectory.resolve("invalid.orbit");

        Files.writeString(
                file,
                "NOT_AN_ORBITFOUNDRY_FILE\n"
        );

        IOException exception = assertThrows(
                IOException.class,
                () -> SimulationPersistence.load(file.toFile())
        );

        assertTrue(
                exception.getMessage()
                        .contains("valid OrbitFoundry")
        );
    }

    @Test
    void malformedNumericValueIsRejected() throws IOException {
        Path file = tempDirectory.resolve("bad-number.orbit");

        Files.writeString(
                file,
                "ORBITFOUNDRY_PROJECT_V1\n"
                        + "elapsedTime=not-a-number\n"
        );

        assertThrows(
                IOException.class,
                () -> SimulationPersistence.load(file.toFile())
        );
    }

    @Test
    void invalidIntegratorIsRejected() throws IOException {
        Path file = tempDirectory.resolve("bad-integrator.orbit");

        Files.writeString(
                file,
                "ORBITFOUNDRY_PROJECT_V1\n"
                        + "integrator=NOT_REAL\n"
        );

        assertThrows(
                IOException.class,
                () -> SimulationPersistence.load(file.toFile())
        );
    }

    @Test
    void malformedBodyRecordIsRejected() throws IOException {
        Path file = tempDirectory.resolve("bad-body.orbit");

        Files.writeString(
                file,
                "ORBITFOUNDRY_PROJECT_V1\n"
                        + "body=Earth|5.972e24|broken\n"
        );

        assertThrows(
                IOException.class,
                () -> SimulationPersistence.load(file.toFile())
        );
    }

    @Test
    void nullSaveArgumentsAreRejected() {
        SimulationEngine simulation = new SimulationEngine();
        Map<CelestialBody, Color> colors = new HashMap<>();

        File file = tempDirectory
                .resolve("test.orbit")
                .toFile();

        assertThrows(
                IllegalArgumentException.class,
                () -> SimulationPersistence.save(
                        null,
                        simulation,
                        colors,
                        3600.0,
                        true,
                        true
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> SimulationPersistence.save(
                        file,
                        null,
                        colors,
                        3600.0,
                        true,
                        true
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> SimulationPersistence.save(
                        file,
                        simulation,
                        null,
                        3600.0,
                        true,
                        true
                )
        );
    }

    @Test
    void nullLoadFileIsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> SimulationPersistence.load(null)
        );
    }
}