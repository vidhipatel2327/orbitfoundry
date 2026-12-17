package com.orbitfoundry;

import com.orbitfoundry.math.Vector2D;
import com.orbitfoundry.model.CelestialBody;
import com.orbitfoundry.simulation.SimulationEngine;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/**
 * Main JavaFX application for OrbitFoundry.
 *
 * Displays a live Sun-Earth simulation powered by the
 * OrbitFoundry N-body physics engine.
 */
public class OrbitFoundryApp extends Application {

    private static final double WIDTH = 1200;
    private static final double HEIGHT = 800;

    private static final double AU = 1.496e11;

    /*
     * The real Earth-Sun distance is far too large to display directly,
     * so physical coordinates are converted to screen coordinates.
     */
    private static final double PIXELS_PER_AU = 280.0;

    /*
     * Advance the simulation by six hours for each rendered frame.
     * This makes orbital motion visible without waiting a real year.
     */
    private static final double SIMULATION_STEP = 21_600.0;

    private final SimulationEngine simulation = new SimulationEngine();

    private Canvas canvas;

    @Override
    public void start(Stage stage) {

        canvas = new Canvas(WIDTH, HEIGHT);

        StackPane root = new StackPane(canvas);
        root.setStyle("-fx-background-color: #050812;");

        Scene scene = new Scene(root, WIDTH, HEIGHT);

        stage.setTitle("OrbitFoundry");
        stage.setScene(scene);
        stage.setMinWidth(800);
        stage.setMinHeight(600);

        createSolarSystem();

        stage.show();

        startSimulation();
    }

    /**
     * Creates the initial Sun-Earth demonstration system.
     */
    private void createSolarSystem() {

        CelestialBody sun = new CelestialBody(
                "Sun",
                1.989e30,
                6.9634e8,
                new Vector2D(0.0, 0.0),
                new Vector2D(0.0, 0.0)
        );

        CelestialBody earth = new CelestialBody(
                "Earth",
                5.972e24,
                6.371e6,
                new Vector2D(AU, 0.0),
                new Vector2D(0.0, 29_780.0)
        );

        simulation.addBody(sun);
        simulation.addBody(earth);
    }

    /**
     * Starts the JavaFX animation loop.
     */
    private void startSimulation() {

        AnimationTimer timer = new AnimationTimer() {

            @Override
            public void handle(long now) {

                simulation.step(SIMULATION_STEP);

                render();
            }
        };

        timer.start();
    }

    /**
     * Renders the current simulation state.
     */
    private void render() {

        GraphicsContext graphics = canvas.getGraphicsContext2D();

        double width = canvas.getWidth();
        double height = canvas.getHeight();

        graphics.setFill(Color.web("#050812"));
        graphics.fillRect(0, 0, width, height);

        drawReferenceOrbit(graphics, width, height);

        for (CelestialBody body : simulation.getBodies()) {
            drawBody(graphics, body, width, height);
        }

        drawSimulationTime(graphics);
    }

    /**
     * Draws a subtle one-AU reference orbit.
     */
    private void drawReferenceOrbit(
            GraphicsContext graphics,
            double width,
            double height) {

        double centerX = width / 2.0;
        double centerY = height / 2.0;

        graphics.setStroke(Color.web("#1E293B"));
        graphics.setLineWidth(1.0);

        double diameter = PIXELS_PER_AU * 2.0;

        graphics.strokeOval(
                centerX - PIXELS_PER_AU,
                centerY - PIXELS_PER_AU,
                diameter,
                diameter
        );
    }

    /**
     * Converts a body's physical position into screen coordinates
     * and draws it on the simulation canvas.
     */
    private void drawBody(
            GraphicsContext graphics,
            CelestialBody body,
            double width,
            double height) {

        double centerX = width / 2.0;
        double centerY = height / 2.0;

        double screenX =
                centerX
                + (body.getPosition().getX() / AU) * PIXELS_PER_AU;

        double screenY =
                centerY
                + (body.getPosition().getY() / AU) * PIXELS_PER_AU;

        double visualRadius;

        if ("Sun".equals(body.getName())) {
            graphics.setFill(Color.web("#FDB813"));
            visualRadius = 14.0;
        } else {
            graphics.setFill(Color.web("#4DA6FF"));
            visualRadius = 7.0;
        }

        graphics.fillOval(
                screenX - visualRadius,
                screenY - visualRadius,
                visualRadius * 2.0,
                visualRadius * 2.0
        );

        graphics.setFill(Color.web("#CBD5E1"));

        graphics.fillText(
                body.getName(),
                screenX + visualRadius + 5,
                screenY - visualRadius
        );
    }

    /**
     * Displays elapsed simulated time.
     */
    private void drawSimulationTime(GraphicsContext graphics) {

        double days =
                simulation.getElapsedTime() / 86_400.0;

        graphics.setFill(Color.web("#94A3B8"));

        graphics.fillText(
                String.format("Simulation Time: %.1f days", days),
                20,
                30
        );
    }

    public static void main(String[] args) {
        launch(args);
    }
}