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
 *
 * Provides an interactive visualization of the OrbitFoundry
 * gravitational simulation.
 */
public class OrbitFoundryApp extends Application {

    private static final double WIDTH = 1200.0;
    private static final double HEIGHT = 800.0;

    private static final double AU = 1.496e11;
    private static final double BASE_TIME_STEP = 3_600.0;

    private final SimulationEngine simulation =
            new SimulationEngine();

    private Canvas canvas;

    private Label timeLabel;
    private Label statusLabel;
    private Label zoomLabel;

    private BodyListPanel bodyListPanel;
    private BodyInspector bodyInspector;

    private Button speed1Button;
    private Button speed10Button;
    private Button speed100Button;
    private Button speed1000Button;

    private CelestialBody earth;
    private CelestialBody selectedBody;

    private Trajectory earthTrajectory;

    /*
     * Camera state.
     */
    private double cameraZoom = 1.0;

    private double cameraOffsetX = 0.0;
    private double cameraOffsetY = 0.0;

    private double dragStartX;
    private double dragStartY;

    private double dragStartOffsetX;
    private double dragStartOffsetY;

    private boolean cameraDragging = false;
    private boolean suppressNextClick = false;

    /*
     * Simulation state.
     */
    private boolean paused = false;
    private int speedMultiplier = 10;

    @Override
    public void start(Stage stage) {

        canvas = new Canvas();

        StackPane simulationPane =
                new StackPane(canvas);

        simulationPane.setMinSize(0, 0);

        simulationPane.setStyle(
                "-fx-background-color: #050812;"
        );

        HBox controlBar = createControlBar();

        bodyListPanel = new BodyListPanel();
        bodyInspector = new BodyInspector();

        BorderPane root = new BorderPane();

        root.setLeft(bodyListPanel);
        root.setCenter(simulationPane);
        root.setRight(bodyInspector);
        root.setBottom(controlBar);

        root.setStyle(
                "-fx-background-color: #050812;"
        );

        Scene scene =
                new Scene(root, WIDTH, HEIGHT);

        stage.setTitle("OrbitFoundry");
        stage.setScene(scene);

        stage.setMinWidth(900);
        stage.setMinHeight(650);

        createSolarSystem();

        bodyListPanel.setBodies(
                simulation.getBodies()
        );

        bodyListPanel.setOnBodySelected(
                this::selectBody
        );

        stage.show();

        /*
         * Keep the canvas synchronized with the available
         * center-pane dimensions.
         */
        canvas.widthProperty().bind(
                simulationPane.widthProperty()
        );

        canvas.heightProperty().bind(
                simulationPane.heightProperty()
        );

        configureCanvasInteraction();

        startSimulation();
    }

    /**
     * Configures direct body selection and camera navigation.
     */
    private void configureCanvasInteraction() {

        /*
         * Select bodies directly from the simulation canvas.
         */
        canvas.setOnMouseClicked(event -> {

            if (suppressNextClick) {
                suppressNextClick = false;
                return;
            }

            CelestialBody clickedBody =
                    findBodyAtScreenPosition(
                            event.getX(),
                            event.getY()
                    );

            if (clickedBody != null) {
                selectBody(clickedBody);
            }
        });

        /*
         * Trackpad / mouse-wheel zoom.
         */
        canvas.setOnScroll(event -> {

            double delta = event.getDeltaY();

            /*
             * Some input devices report horizontal scrolling
             * instead of vertical scrolling.
             */
            if (delta == 0.0) {
                delta = event.getDeltaX();
            }

            if (delta > 0.0) {
                changeZoom(cameraZoom * 1.10);
            } else if (delta < 0.0) {
                changeZoom(cameraZoom / 1.10);
            }

            event.consume();
        });

        /*
         * Begin camera panning.
         */
        canvas.setOnMousePressed(event -> {

            dragStartX = event.getX();
            dragStartY = event.getY();

            dragStartOffsetX = cameraOffsetX;
            dragStartOffsetY = cameraOffsetY;

            cameraDragging = false;
        });

        /*
         * Pan the universe by dragging the canvas.
         */
        canvas.setOnMouseDragged(event -> {

            double deltaX =
                    event.getX() - dragStartX;

            double deltaY =
                    event.getY() - dragStartY;

            if (Math.abs(deltaX) > 3.0
                    || Math.abs(deltaY) > 3.0) {

                cameraDragging = true;
            }

            if (cameraDragging) {

                cameraOffsetX =
                        dragStartOffsetX + deltaX;

                cameraOffsetY =
                        dragStartOffsetY + deltaY;
            }
        });

        /*
         * Prevent a completed pan from also triggering
         * body selection.
         */
        canvas.setOnMouseReleased(event -> {

            if (cameraDragging) {
                suppressNextClick = true;
            }

            cameraDragging = false;
        });
    }

    /**
     * Creates the bottom control bar.
     */
    private HBox createControlBar() {

        Button playPauseButton =
                new Button("PAUSE");

        Button resetViewButton =
                new Button("RESET VIEW");

        Button zoomOutButton =
                new Button("−");

        Button zoomInButton =
                new Button("+");

        speed1Button =
                new Button("1x");

        speed10Button =
                new Button("10x");

        speed100Button =
                new Button("100x");

        speed1000Button =
                new Button("1000x");

        timeLabel =
                new Label("DAY 0.0");

        statusLabel =
                new Label("RUNNING • 10x");

        zoomLabel =
                new Label("ZOOM 100%");

        /*
         * Pause / resume.
         */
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

        /*
         * Camera controls.
         */
        resetViewButton.setOnAction(
                event -> resetCamera()
        );

        zoomOutButton.setOnAction(
                event -> changeZoom(
                        cameraZoom / 1.25
                )
        );

        zoomInButton.setOnAction(
                event -> changeZoom(
                        cameraZoom * 1.25
                )
        );

        /*
         * Simulation speed controls.
         */
        speed1Button.setOnAction(
                event -> setSimulationSpeed(1)
        );

        speed10Button.setOnAction(
                event -> setSimulationSpeed(10)
        );

        speed100Button.setOnAction(
                event -> setSimulationSpeed(100)
        );

        speed1000Button.setOnAction(
                event -> setSimulationSpeed(1000)
        );

        styleControlButton(playPauseButton);
        styleControlButton(resetViewButton);

        styleControlButton(zoomOutButton);
        styleControlButton(zoomInButton);

        styleControlButton(speed1Button);
        styleControlButton(speed10Button);
        styleControlButton(speed100Button);
        styleControlButton(speed1000Button);

        updateSpeedButtonStyles();

        Label speedLabel =
                new Label("SPEED");

        Label cameraLabel =
                new Label("CAMERA");

        styleSmallLabel(speedLabel);
        styleSmallLabel(cameraLabel);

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

        zoomLabel.setStyle(
                "-fx-text-fill: #94A3B8;" +
                "-fx-font-size: 11px;" +
                "-fx-font-weight: bold;"
        );

        HBox controls =
                new HBox(
                        10,
                        playPauseButton,
                        resetViewButton,
                        cameraLabel,
                        zoomOutButton,
                        zoomInButton,
                        zoomLabel,
                        speedLabel,
                        speed1Button,
                        speed10Button,
                        speed100Button,
                        speed1000Button,
                        statusLabel,
                        timeLabel
                );

        controls.setAlignment(
                Pos.CENTER_LEFT
        );

        controls.setPadding(
                new Insets(14, 20, 14, 20)
        );

        controls.setStyle(
                "-fx-background-color: #0B1120;" +
                "-fx-border-color: #1E293B;" +
                "-fx-border-width: 1 0 0 0;"
        );

        HBox.setMargin(
                speedLabel,
                new Insets(0, 0, 0, 8)
        );

        HBox.setMargin(
                statusLabel,
                new Insets(0, 0, 0, 16)
        );

        HBox.setMargin(
                timeLabel,
                new Insets(0, 0, 0, 12)
        );

        return controls;
    }

    /**
     * Styles a standard control button.
     */
    private void styleControlButton(
            Button button) {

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

    /**
     * Styles small labels in the control bar.
     */
    private void styleSmallLabel(
            Label label) {

        label.setStyle(
                "-fx-text-fill: #64748B;" +
                "-fx-font-size: 10px;" +
                "-fx-font-weight: bold;"
        );
    }

    /**
     * Highlights the active simulation speed.
     */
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

    /**
     * Changes simulation speed.
     */
    private void setSimulationSpeed(
            int multiplier) {

        speedMultiplier = multiplier;

        updateSpeedButtonStyles();

        if (!paused) {
            updateStatusLabel();
        }
    }

    /**
     * Updates the running-state label.
     */
    private void updateStatusLabel() {

        statusLabel.setText(
                "RUNNING • "
                        + speedMultiplier
                        + "x"
        );
    }

    /**
     * Changes camera zoom while enforcing safe limits.
     */
    private void changeZoom(
            double requestedZoom) {

        cameraZoom = Math.max(
                0.25,
                Math.min(requestedZoom, 8.0)
        );

        updateZoomLabel();
    }

    /**
     * Updates the visible camera zoom percentage.
     */
    private void updateZoomLabel() {

        zoomLabel.setText(
                String.format(
                        "ZOOM %.0f%%",
                        cameraZoom * 100.0
                )
        );
    }

    /**
     * Creates the initial Sun-Earth simulation.
     */
    private void createSolarSystem() {

        CelestialBody sun =
                new CelestialBody(
                        "Sun",
                        1.989e30,
                        6.9634e8,
                        new Vector2D(
                                0.0,
                                0.0
                        ),
                        new Vector2D(
                                0.0,
                                0.0
                        )
                );

        earth =
                new CelestialBody(
                        "Earth",
                        5.972e24,
                        6.371e6,
                        new Vector2D(
                                AU,
                                0.0
                        ),
                        new Vector2D(
                                0.0,
                                29_780.0
                        )
                );

        simulation.addBody(sun);
        simulation.addBody(earth);

        earthTrajectory =
                new Trajectory(5000);

        earthTrajectory.addPoint(
                earth.getPosition()
        );
    }

    /**
     * Starts the live simulation loop.
     */
    private void startSimulation() {

        AnimationTimer timer =
                new AnimationTimer() {

                    @Override
                    public void handle(long now) {

                        if (!paused) {

                            int sampleInterval =
                                    Math.max(
                                            1,
                                            speedMultiplier / 100
                                    );

                            for (int i = 0;
                                 i < speedMultiplier;
                                 i++) {

                                simulation.step(
                                        BASE_TIME_STEP
                                );

                                if (i % sampleInterval == 0) {

                                    earthTrajectory.addPoint(
                                            earth.getPosition()
                                    );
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

    /**
     * Updates elapsed simulation time.
     */
    private void updateTimeLabel() {

        double days =
                simulation.getElapsedTime()
                        / 86_400.0;

        timeLabel.setText(
                String.format(
                        "DAY %.1f",
                        days
                )
        );
    }

    /**
     * Renders the complete simulation.
     */
    private void render() {

        GraphicsContext graphics =
                canvas.getGraphicsContext2D();

        double width =
                canvas.getWidth();

        double height =
                canvas.getHeight();

        graphics.setFill(
                Color.web("#050812")
        );

        graphics.fillRect(
                0.0,
                0.0,
                width,
                height
        );

        drawReferenceOrbit(
                graphics,
                width,
                height
        );

        drawTrajectory(
                graphics,
                earthTrajectory,
                width,
                height
        );

        for (CelestialBody body
                : simulation.getBodies()) {

            drawBody(
                    graphics,
                    body,
                    width,
                    height
            );
        }
    }

    /**
     * Draws the one-AU reference orbit.
     */
    private void drawReferenceOrbit(
            GraphicsContext graphics,
            double width,
            double height) {

        double centerX =
                getCameraCenterX(width);

        double centerY =
                getCameraCenterY(height);

        double pixelsPerAU =
                getPixelsPerAU();

        graphics.setStroke(
                Color.web("#1E293B")
        );

        graphics.setLineWidth(1.0);

        double diameter =
                pixelsPerAU * 2.0;

        graphics.strokeOval(
                centerX - pixelsPerAU,
                centerY - pixelsPerAU,
                diameter,
                diameter
        );
    }

    /**
     * Draws one celestial body.
     */
    private void drawBody(
            GraphicsContext graphics,
            CelestialBody body,
            double width,
            double height) {

        double centerX =
                getCameraCenterX(width);

        double centerY =
                getCameraCenterY(height);

        double pixelsPerAU =
                getPixelsPerAU();

        double screenX =
                centerX
                        + (body.getPosition().getX()
                        / AU)
                        * pixelsPerAU;

        double screenY =
                centerY
                        + (body.getPosition().getY()
                        / AU)
                        * pixelsPerAU;

        double visualRadius;

        if ("Sun".equals(body.getName())) {

            graphics.setFill(
                    Color.web("#FDB813")
            );

            visualRadius = 14.0;

        } else {

            graphics.setFill(
                    Color.web("#38BDF8")
            );

            visualRadius = 7.0;
        }

        /*
         * High-contrast gold selection ring.
         */
        if (body == selectedBody) {

            double ringRadius =
                    visualRadius + 7.0;

            graphics.setStroke(
                    Color.web("#FACC15")
            );

            graphics.setLineWidth(2.0);

            graphics.strokeOval(
                    screenX - ringRadius,
                    screenY - ringRadius,
                    ringRadius * 2.0,
                    ringRadius * 2.0
            );

            /*
             * Restore body fill after configuring
             * the selection-ring stroke.
             */
            if ("Sun".equals(body.getName())) {

                graphics.setFill(
                        Color.web("#FDB813")
                );

            } else {

                graphics.setFill(
                        Color.web("#38BDF8")
                );
            }
        }

        graphics.fillOval(
                screenX - visualRadius,
                screenY - visualRadius,
                visualRadius * 2.0,
                visualRadius * 2.0
        );

        graphics.setFill(
                Color.web("#CBD5E1")
        );

        graphics.fillText(
                body.getName(),
                screenX
                        + visualRadius
                        + 6.0,
                screenY
                        - visualRadius
        );
    }

    /**
     * Draws the physics-generated Earth trajectory.
     */
    private void drawTrajectory(
            GraphicsContext graphics,
            Trajectory trajectory,
            double width,
            double height) {

        if (trajectory == null
                || trajectory.size() < 2) {

            return;
        }

        double centerX =
                getCameraCenterX(width);

        double centerY =
                getCameraCenterY(height);

        double pixelsPerAU =
                getPixelsPerAU();

        graphics.setStroke(
                Color.web("#0EA5E9")
        );

        graphics.setLineWidth(1.0);

        boolean firstPoint = true;

        graphics.beginPath();

        for (Vector2D position
                : trajectory.getPoints()) {

            double screenX =
                    centerX
                            + (position.getX()
                            / AU)
                            * pixelsPerAU;

            double screenY =
                    centerY
                            + (position.getY()
                            / AU)
                            * pixelsPerAU;

            if (firstPoint) {

                graphics.moveTo(
                        screenX,
                        screenY
                );

                firstPoint = false;

            } else {

                graphics.lineTo(
                        screenX,
                        screenY
                );
            }
        }

        graphics.stroke();
    }

    /**
     * Finds a celestial body beneath a screen coordinate.
     */
    private CelestialBody findBodyAtScreenPosition(
            double mouseX,
            double mouseY) {

        double width =
                canvas.getWidth();

        double height =
                canvas.getHeight();

        double centerX =
                getCameraCenterX(width);

        double centerY =
                getCameraCenterY(height);

        double pixelsPerAU =
                getPixelsPerAU();

        CelestialBody closestBody = null;

        double closestDistance =
                Double.MAX_VALUE;

        for (CelestialBody body
                : simulation.getBodies()) {

            double screenX =
                    centerX
                            + (body.getPosition().getX()
                            / AU)
                            * pixelsPerAU;

            double screenY =
                    centerY
                            + (body.getPosition().getY()
                            / AU)
                            * pixelsPerAU;

            double dx =
                    mouseX - screenX;

            double dy =
                    mouseY - screenY;

            double distance =
                    Math.sqrt(
                            dx * dx
                                    + dy * dy
                    );

            double selectionRadius =
                    18.0;

            if (distance <= selectionRadius
                    && distance < closestDistance) {

                closestBody = body;
                closestDistance = distance;
            }
        }

        return closestBody;
    }

    /**
     * Synchronizes selected-body state across the
     * canvas, sidebar, and inspector.
     */
    private void selectBody(
            CelestialBody body) {

        selectedBody = body;

        bodyInspector.setSelectedBody(body);
        bodyListPanel.selectBody(body);
    }

    /**
     * Restores the default camera position and zoom.
     */
    private void resetCamera() {

        cameraZoom = 1.0;

        cameraOffsetX = 0.0;
        cameraOffsetY = 0.0;

        updateZoomLabel();
    }

    /**
     * Returns the current horizontal simulation origin.
     */
    private double getCameraCenterX(
            double width) {

        return width / 2.0
                + cameraOffsetX;
    }

    /**
     * Returns the current vertical simulation origin.
     */
    private double getCameraCenterY(
            double height) {

        return height / 2.0
                + cameraOffsetY;
    }

    /**
     * Calculates the responsive physical-to-screen scale.
     */
    private double getPixelsPerAU() {

        double availableWidth =
                canvas.getWidth();

        double availableHeight =
                canvas.getHeight();

        double smallestDimension =
                Math.min(
                        availableWidth,
                        availableHeight
                );

        return smallestDimension
                * 0.38
                * cameraZoom;
    }

    public static void main(String[] args) {
        launch(args);
    }
}