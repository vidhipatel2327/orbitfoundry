package com.orbitfoundry.persistence;

import com.orbitfoundry.math.Vector2D;
import com.orbitfoundry.model.CelestialBody;
import com.orbitfoundry.simulation.SimulationEngine;

import javafx.scene.paint.Color;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Reads and writes OrbitFoundry .orbit project files.
 *
 * The format is intentionally simple and human-readable so
 * OrbitFoundry does not require an external JSON dependency.
 */
public final class SimulationPersistence {

    private static final String HEADER = "ORBITFOUNDRY_PROJECT_V1";

    private SimulationPersistence() {
    }

    public static void save(
            File file,
            SimulationEngine simulation,
            Map<CelestialBody, Color> colors,
            double timeStep,
            boolean collisionsEnabled,
            boolean trailsVisible) throws IOException {

        if (file == null || simulation == null || colors == null) {
            throw new IllegalArgumentException("Save arguments cannot be null.");
        }

        try (PrintWriter writer = new PrintWriter(
                new BufferedWriter(new FileWriter(file)))) {

            writer.println(HEADER);
            writer.println("elapsedTime=" + simulation.getElapsedTime());
            writer.println("integrator=" + simulation.getIntegrator().name());
            writer.println("timeStep=" + timeStep);
            writer.println("collisions=" + collisionsEnabled);
            writer.println("trails=" + trailsVisible);

            for (CelestialBody body : simulation.getBodies()) {
                Color color = colors.getOrDefault(body, Color.web("#A78BFA"));

                writer.println(
                        "body="
                        + escape(body.getName()) + "|"
                        + body.getMass() + "|"
                        + body.getRadius() + "|"
                        + body.getPosition().getX() + "|"
                        + body.getPosition().getY() + "|"
                        + body.getVelocity().getX() + "|"
                        + body.getVelocity().getY() + "|"
                        + colorToHex(color)
                );
            }
        }
    }

    public static LoadedSimulation load(File file) throws IOException {
        if (file == null) {
            throw new IllegalArgumentException("File cannot be null.");
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String header = reader.readLine();

            if (!HEADER.equals(header)) {
                throw new IOException("This is not a valid OrbitFoundry project file.");
            }

            double elapsedTime = 0.0;
            double timeStep = 3600.0;

            boolean collisionsEnabled = true;
            boolean trailsVisible = true;

            SimulationEngine.Integrator integrator =
                    SimulationEngine.Integrator.SEMI_IMPLICIT_EULER;

            List<BodyState> bodies = new ArrayList<>();

            String line;

            while ((line = reader.readLine()) != null) {
                if (line.startsWith("elapsedTime=")) {
                    elapsedTime = parseDouble(line.substring("elapsedTime=".length()));

                } else if (line.startsWith("integrator=")) {
                    integrator = SimulationEngine.Integrator.valueOf(
                            line.substring("integrator=".length())
                    );

                } else if (line.startsWith("timeStep=")) {
                    timeStep = parseDouble(line.substring("timeStep=".length()));

                } else if (line.startsWith("collisions=")) {
                    collisionsEnabled = Boolean.parseBoolean(
                            line.substring("collisions=".length())
                    );

                } else if (line.startsWith("trails=")) {
                    trailsVisible = Boolean.parseBoolean(
                            line.substring("trails=".length())
                    );

                } else if (line.startsWith("body=")) {
                    bodies.add(parseBody(line.substring("body=".length())));
                }
            }

            return new LoadedSimulation(
                    elapsedTime,
                    integrator,
                    timeStep,
                    collisionsEnabled,
                    trailsVisible,
                    bodies
            );

        } catch (IllegalArgumentException exception) {
            throw new IOException("OrbitFoundry project contains invalid data.", exception);
        }
    }

    private static BodyState parseBody(String text) throws IOException {
        String[] parts = text.split("\\|", -1);

        if (parts.length != 8) {
            throw new IOException("Invalid body record in OrbitFoundry project.");
        }

        return new BodyState(
                unescape(parts[0]),
                parseDouble(parts[1]),
                parseDouble(parts[2]),
                parseDouble(parts[3]),
                parseDouble(parts[4]),
                parseDouble(parts[5]),
                parseDouble(parts[6]),
                parts[7]
        );
    }

    private static double parseDouble(String value) throws IOException {
        try {
            double number = Double.parseDouble(value);

            if (!Double.isFinite(number)) {
                throw new NumberFormatException();
            }

            return number;

        } catch (NumberFormatException exception) {
            throw new IOException("Invalid numeric value in OrbitFoundry project.");
        }
    }

    private static String escape(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("|", "\\p")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    private static String unescape(String value) {
        StringBuilder result = new StringBuilder();
        boolean escaped = false;

        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);

            if (escaped) {
                if (current == 'p') {
                    result.append('|');
                } else if (current == 'n') {
                    result.append('\n');
                } else {
                    result.append(current);
                }

                escaped = false;

            } else if (current == '\\') {
                escaped = true;

            } else {
                result.append(current);
            }
        }

        if (escaped) {
            result.append('\\');
        }

        return result.toString();
    }

    private static String colorToHex(Color color) {
        return String.format(
                "#%02X%02X%02X",
                (int) Math.round(color.getRed() * 255.0),
                (int) Math.round(color.getGreen() * 255.0),
                (int) Math.round(color.getBlue() * 255.0)
        );
    }

    public static final class BodyState {

        private final String name;
        private final double mass;
        private final double radius;
        private final double x;
        private final double y;
        private final double vx;
        private final double vy;
        private final String color;

        public BodyState(
                String name,
                double mass,
                double radius,
                double x,
                double y,
                double vx,
                double vy,
                String color) {

            this.name = name;
            this.mass = mass;
            this.radius = radius;
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.color = color;
        }

        public CelestialBody createBody() {
            return new CelestialBody(
                    name,
                    mass,
                    radius,
                    new Vector2D(x, y),
                    new Vector2D(vx, vy)
            );
        }

        public String getName() {
            return name;
        }

        public String getColor() {
            return color;
        }
    }

    public static final class LoadedSimulation {

        private final double elapsedTime;
        private final SimulationEngine.Integrator integrator;
        private final double timeStep;
        private final boolean collisionsEnabled;
        private final boolean trailsVisible;
        private final List<BodyState> bodies;

        public LoadedSimulation(
                double elapsedTime,
                SimulationEngine.Integrator integrator,
                double timeStep,
                boolean collisionsEnabled,
                boolean trailsVisible,
                List<BodyState> bodies) {

            this.elapsedTime = elapsedTime;
            this.integrator = integrator;
            this.timeStep = timeStep;
            this.collisionsEnabled = collisionsEnabled;
            this.trailsVisible = trailsVisible;
            this.bodies = List.copyOf(bodies);
        }

        public double getElapsedTime() {
            return elapsedTime;
        }

        public SimulationEngine.Integrator getIntegrator() {
            return integrator;
        }

        public double getTimeStep() {
            return timeStep;
        }

        public boolean isCollisionsEnabled() {
            return collisionsEnabled;
        }

        public boolean isTrailsVisible() {
            return trailsVisible;
        }

        public List<BodyState> getBodies() {
            return bodies;
        }
    }
}