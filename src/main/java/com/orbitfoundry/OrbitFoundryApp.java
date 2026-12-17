package com.orbitfoundry;

import com.orbitfoundry.math.Vector2D;
import com.orbitfoundry.model.CelestialBody;
import com.orbitfoundry.simulation.SimulationEngine;
import com.orbitfoundry.ui.BodyInspector;
import com.orbitfoundry.ui.BodyListPanel;
import com.orbitfoundry.visualization.Trajectory;


import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/**
 * Main JavaFX application for OrbitFoundry.
 */
public class OrbitFoundryApp extends Application {

    private static final double WIDTH = 1200;
    private static final double HEIGHT = 800;

    private static final double AU = 1.496e11;

    /*
     * Base physics step of one hour.
     * Simulation speed determines how many of these steps occur per frame.
     */
    private static final double BASE_TIME_STEP = 3_600.0;

    private final SimulationEngine simulation = new SimulationEngine();

    private Canvas canvas;
private Label timeLabel;
private Label statusLabel;

private BodyListPanel bodyListPanel;
private BodyInspector bodyInspector;

private CelestialBody earth;
private Trajectory earthTrajectory;

    private Button speed1Button;
    private Button speed10Button;
    private Button speed100Button;
    private Button speed1000Button;

    private boolean paused = false;
    private int speedMultiplier = 10;

    @Override
    public void start(Stage stage) {

        canvas = new Canvas();

        StackPane simulationPane = new StackPane(canvas);
        simulationPane.setMinSize(0, 0);
        simulationPane.setStyle("-fx-background-color: #050812;");

        HBox controlBar = createControlBar();

bodyListPanel = new BodyListPanel();
bodyInspector = new BodyInspector();

BorderPane root = new BorderPane();
root.setLeft(bodyListPanel);
root.setCenter(simulationPane);
root.setRight(bodyInspector);
root.setBottom(controlBar);

        Scene scene = new Scene(root, WIDTH, HEIGHT);

        stage.setTitle("OrbitFoundry");
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(650);

        createSolarSystem();

bodyListPanel.setBodies(simulation.getBodies());

bodyListPanel.setOnBodySelected(body -> {
    bodyInspector.setSelectedBody(body);
});

stage.show();

        canvas.widthProperty().bind(simulationPane.widthProperty());
        canvas.heightProperty().bind(simulationPane.heightProperty());

        startSimulation();
    }

    /**
     * Creates the bottom simulation control bar.
     */
    private HBox createControlBar() {

        Button playPauseButton = new Button("PAUSE");

        speed1Button = new Button("1x");
        speed10Button = new Button("10x");
        speed100Button = new Button("100x");
        speed1000Button = new Button("1000x");

        timeLabel = new Label("DAY 0.0");
        statusLabel = new Label("RUNNING • 10x");

        playPauseButton.setOnAction(event -> {

            paused = !paused;

            if (paused) {
                playPauseButton.setText("PLAY");
                statusLabel.setText("PAUSED");
            } else {
                playPauseButton.setText("PAUSE");
                updateStatusLabel();
            }
        });

        speed1Button.setOnAction(event -> setSimulationSpeed(1));
        speed10Button.setOnAction(event -> setSimulationSpeed(10));
        speed100Button.setOnAction(event -> setSimulationSpeed(100));
        speed1000Button.setOnAction(event -> setSimulationSpeed(1000));

        styleControlButton(playPauseButton);
        styleControlButton(speed1Button);
        styleControlButton(speed10Button);
        styleControlButton(speed100Button);
        styleControlButton(speed1000Button);

        updateSpeedButtonStyles();

        timeLabel.setStyle(
                "-fx-text-fill: #E2E8F0;" +
                "-fx-font-size: 13px;" +
                "-fx-font-weight: bold;"
        );

        statusLabel.setStyle(
                "-fx-text-fill: #38BDF8;" +
                "-fx-font-size: 12px;" +
                "-fx-font-weight: bold;"
        );

        HBox controls = new HBox(
                12,
                playPauseButton,
                new Label("SPEED"),
                speed1Button,
                speed10Button,
                speed100Button,
                speed1000Button,
                statusLabel,
                timeLabel
        );

        controls.setAlignment(Pos.CENTER_LEFT);
        controls.setPadding(new Insets(14, 20, 14, 20));

        controls.setStyle(
                "-fx-background-color: #0B1120;" +
                "-fx-border-color: #1E293B;" +
                "-fx-border-width: 1 0 0 0;"
        );

        Label speedLabel = (Label) controls.getChildren().get(1);

        speedLabel.setStyle(
                "-fx-text-fill: #64748B;" +
                "-fx-font-size: 11px;" +
                "-fx-font-weight: bold;"
        );

        HBox.setMargin(statusLabel, new Insets(0, 0, 0, 20));
        HBox.setMargin(timeLabel, new Insets(0, 0, 0, 20));

        return controls;
    }

    private void styleControlButton(Button button) {

        button.setStyle(
                "-fx-background-color: #111827;" +
                "-fx-text-fill: #CBD5E1;" +
                "-fx-border-color: #334155;" +
                "-fx-border-radius: 4;" +
                "-fx-background-radius: 4;" +
                "-fx-font-size: 11px;" +
                "-fx-font-weight: bold;" +
                "-fx-cursor: hand;"
        );
    }

    private void updateSpeedButtonStyles() {

    styleControlButton(speed1Button);
    styleControlButton(speed10Button);
    styleControlButton(speed100Button);
    styleControlButton(speed1000Button);

    Button activeButton;

    switch (speedMultiplier) {
        case 1:
            activeButton = speed1Button;
            break;

        case 100:
            activeButton = speed100Button;
            break;

        case 1000:
            activeButton = speed1000Button;
            break;

        case 10:
        default:
            activeButton = speed10Button;
            break;
    }

    activeButton.setStyle(
            "-fx-background-color: #0EA5E9;" +
            "-fx-text-fill: #FFFFFF;" +
            "-fx-border-color: #38BDF8;" +
            "-fx-border-radius: 4;" +
            "-fx-background-radius: 4;" +
            "-fx-font-size: 11px;" +
            "-fx-font-weight: bold;" +
            "-fx-cursor: hand;"
    );
}

    private void setSimulationSpeed(int multiplier) {
        speedMultiplier = multiplier;
        
        updateSpeedButtonStyles();

        if (!paused) {
        updateStatusLabel();
        }
    }

    private void updateStatusLabel() {
        statusLabel.setText(
                "RUNNING • " + speedMultiplier + "x"
        );
    }

    /**
     * Creates the initial demonstration system.
     */
    private void createSolarSystem() {

        CelestialBody sun = new CelestialBody(
                "Sun",
                1.989e30,
                6.9634e8,
                new Vector2D(0.0, 0.0),
                new Vector2D(0.0, 0.0)
        );

        earth = new CelestialBody(
                "Earth",
                5.972e24,
                6.371e6,
                new Vector2D(AU, 0.0),
                new Vector2D(0.0, 29_780.0)
        );

        simulation.addBody(sun);
        simulation.addBody(earth);
        earthTrajectory = new Trajectory(5000);
earthTrajectory.addPoint(earth.getPosition());
    }

    private void startSimulation() {

        AnimationTimer timer = new AnimationTimer() {

            @Override
            public void handle(long now) {

               if (!paused) {

    for (int i = 0; i < speedMultiplier; i++) {

        simulation.step(BASE_TIME_STEP);

        /*
         * Record trajectory samples from the actual physics steps.
         * At high simulation speeds we sample periodically so the
         * trail remains smooth without storing every single step.
         */
        int sampleInterval = Math.max(1, speedMultiplier / 100);

        if (i % sampleInterval == 0) {
            earthTrajectory.addPoint(earth.getPosition());
        }
    }
}

render();
updateTimeLabel();
bodyInspector.update();
            }
        };

        timer.start();
    }

    private void updateTimeLabel() {

        double days =
                simulation.getElapsedTime() / 86_400.0;

        timeLabel.setText(
                String.format("DAY %.1f", days)
        );
    }

    private void render() {

        GraphicsContext graphics =
                canvas.getGraphicsContext2D();

        double width = canvas.getWidth();
        double height = canvas.getHeight();

       graphics.setFill(Color.web("#050812"));
graphics.fillRect(0, 0, width, height);

drawReferenceOrbit(graphics, width, height);
drawTrajectory(
        graphics,
        earthTrajectory,
        width,
        height
);

for (CelestialBody body : simulation.getBodies()) {
    drawBody(graphics, body, width, height);
}
    }

    private void drawReferenceOrbit(
            GraphicsContext graphics,
            double width,
            double height) {

        double centerX = width / 2.0;
double centerY = height / 2.0;

double pixelsPerAU = getPixelsPerAU();

graphics.setStroke(Color.web("#1E293B"));
graphics.setLineWidth(1.0);

double diameter = pixelsPerAU * 2.0;

graphics.strokeOval(
        centerX - pixelsPerAU,
        centerY - pixelsPerAU,
        diameter,
        diameter
);
    }

    private void drawBody(
            GraphicsContext graphics,
            CelestialBody body,
            double width,
            double height) {

        double centerX = width / 2.0;
double centerY = height / 2.0;

double pixelsPerAU = getPixelsPerAU();

double screenX =
        centerX
        + (body.getPosition().getX() / AU)
        * pixelsPerAU;

double screenY =
        centerY
        + (body.getPosition().getY() / AU)
        * pixelsPerAU;

        double visualRadius;

        if ("Sun".equals(body.getName())) {
            graphics.setFill(Color.web("#FDB813"));
            visualRadius = 14.0;
        } else {
            graphics.setFill(Color.web("#38BDF8"));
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
                screenX + visualRadius + 6,
                screenY - visualRadius
        );
    }

/**
 * Draws a trajectory using physical simulation coordinates.
 */
private void drawTrajectory(
        GraphicsContext graphics,
        Trajectory trajectory,
        double width,
        double height) {

    if (trajectory == null || trajectory.size() < 2) {
        return;
    }

    double centerX = width / 2.0;
    double centerY = height / 2.0;

    double pixelsPerAU = getPixelsPerAU();

    graphics.setStroke(Color.web("#0EA5E9"));
    graphics.setLineWidth(1.0);

    boolean firstPoint = true;

    graphics.beginPath();

    for (Vector2D position : trajectory.getPoints()) {

        double screenX =
                centerX
                + (position.getX() / AU)
                * pixelsPerAU;

        double screenY =
                centerY
                + (position.getY() / AU)
                * pixelsPerAU;

        if (firstPoint) {
            graphics.moveTo(screenX, screenY);
            firstPoint = false;
        } else {
            graphics.lineTo(screenX, screenY);
        }
    }

    graphics.stroke();
}

    /**
 * Calculates a responsive simulation scale so that one astronomical
 * unit remains visible even when the application window is resized.
 */
private double getPixelsPerAU() {

    double availableWidth = canvas.getWidth();
    double availableHeight = canvas.getHeight();

    double smallestDimension =
            Math.min(availableWidth, availableHeight);

    /*
     * One AU is represented by 38% of the smallest canvas dimension.
     * This leaves space around the orbit for labels and future trails.
     */
    return smallestDimension * 0.38;
}
    public static void main(String[] args) {
        launch(args);
    }
}