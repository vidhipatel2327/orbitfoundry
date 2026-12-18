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

import java.util.HashMap;
import java.util.Map;

public class OrbitFoundryApp extends Application {

    private static final double WIDTH = 1200.0;
    private static final double HEIGHT = 800.0;

    private static final double AU = 1.496e11;
    private static final double BASE_TIME_STEP = 3_600.0;

    private static final double MOON_DISTANCE = 3.844e8;

    private final SimulationEngine simulation =
            new SimulationEngine();

    private final Map<CelestialBody, Trajectory> trajectories =
            new HashMap<>();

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
    private Button trailsButton;
    private Button focusButton;

    private CelestialBody sun;
    private CelestialBody earth;
    private CelestialBody moon;
    private CelestialBody jupiter;

    private CelestialBody selectedBody;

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
    private boolean trailsVisible = true;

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

        HBox controlBar =
                createControlBar();

        bodyListPanel =
                new BodyListPanel();

        bodyInspector =
                new BodyInspector();

        BorderPane root =
                new BorderPane();

        root.setLeft(bodyListPanel);
        root.setCenter(simulationPane);
        root.setRight(bodyInspector);
        root.setBottom(controlBar);

        root.setStyle(
                "-fx-background-color: #050812;"
        );

        Scene scene =
                new Scene(
                        root,
                        WIDTH,
                        HEIGHT
                );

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

        canvas.widthProperty().bind(
                simulationPane.widthProperty()
        );

        canvas.heightProperty().bind(
                simulationPane.heightProperty()
        );

        configureCanvasInteraction();

        startSimulation();
    }

    private void configureCanvasInteraction() {

        canvas.setOnMouseClicked(event -> {

            if (suppressNextClick) {
                suppressNextClick = false;
                return;
            }

            CelestialBody clicked =
                    findBodyAtScreenPosition(
                            event.getX(),
                            event.getY()
                    );

            if (clicked != null) {
                selectBody(clicked);
            }
        });

        canvas.setOnScroll(event -> {

            double delta = event.getDeltaY();

            if (delta == 0.0) {
                delta = event.getDeltaX();
            }

            if (delta > 0.0) {

                changeZoom(
                        cameraZoom * 1.10
                );

            } else if (delta < 0.0) {

                changeZoom(
                        cameraZoom / 1.10
                );
            }

            event.consume();
        });

        canvas.setOnMousePressed(event -> {

            dragStartX = event.getX();
            dragStartY = event.getY();

            dragStartOffsetX = cameraOffsetX;
            dragStartOffsetY = cameraOffsetY;

            cameraDragging = false;
        });

        canvas.setOnMouseDragged(event -> {

            double dx =
                    event.getX() - dragStartX;

            double dy =
                    event.getY() - dragStartY;

            if (Math.abs(dx) > 3.0
                    || Math.abs(dy) > 3.0) {

                cameraDragging = true;
            }

            if (cameraDragging) {

                cameraOffsetX =
                        dragStartOffsetX + dx;

                cameraOffsetY =
                        dragStartOffsetY + dy;
            }
        });

        canvas.setOnMouseReleased(event -> {

            if (cameraDragging) {
                suppressNextClick = true;
            }

            cameraDragging = false;
        });
    }

    private HBox createControlBar() {

        Button playPauseButton =
                new Button("PAUSE");

        Button resetViewButton =
                new Button("RESET VIEW");

        focusButton =
                new Button("FOCUS");

        Button zoomOutButton =
                new Button("-");

        Button zoomInButton =
                new Button("+");

        trailsButton =
                new Button("TRAILS ON");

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

        resetViewButton.setOnAction(
                event -> resetCamera()
        );

        focusButton.setOnAction(
                event -> focusSelectedBody()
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

        trailsButton.setOnAction(event -> {

            trailsVisible = !trailsVisible;

            trailsButton.setText(
                    trailsVisible
                            ? "TRAILS ON"
                            : "TRAILS OFF"
            );

            updateTrailsButtonStyle();
        });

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
        styleControlButton(focusButton);

        styleControlButton(zoomOutButton);
        styleControlButton(zoomInButton);

        styleControlButton(trailsButton);

        styleControlButton(speed1Button);
        styleControlButton(speed10Button);
        styleControlButton(speed100Button);
        styleControlButton(speed1000Button);

        updateSpeedButtonStyles();
        updateTrailsButtonStyle();

        Label cameraLabel =
                new Label("CAMERA");

        Label speedLabel =
                new Label("SPEED");

        styleSmallLabel(cameraLabel);
        styleSmallLabel(speedLabel);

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
                        9,
                        playPauseButton,
                        resetViewButton,
                        focusButton,
                        cameraLabel,
                        zoomOutButton,
                        zoomInButton,
                        zoomLabel,
                        trailsButton,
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
                new Insets(
                        14,
                        20,
                        14,
                        20
                )
        );

        controls.setStyle(
                "-fx-background-color: #0B1120;" +
                "-fx-border-color: #1E293B;" +
                "-fx-border-width: 1 0 0 0;"
        );

        return controls;
    }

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

    private void styleSmallLabel(
            Label label) {

        label.setStyle(
                "-fx-text-fill: #64748B;" +
                "-fx-font-size: 10px;" +
                "-fx-font-weight: bold;"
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

    private void updateTrailsButtonStyle() {

        if (trailsVisible) {

            trailsButton.setStyle(
                    "-fx-background-color: #164E63;" +
                    "-fx-text-fill: #67E8F9;" +
                    "-fx-border-color: #0891B2;" +
                    "-fx-border-radius: 4;" +
                    "-fx-background-radius: 4;" +
                    "-fx-font-size: 11px;" +
                    "-fx-font-weight: bold;" +
                    "-fx-cursor: hand;"
            );

        } else {

            styleControlButton(
                    trailsButton
            );
        }
    }

    private void setSimulationSpeed(
            int multiplier) {

        speedMultiplier = multiplier;

        updateSpeedButtonStyles();

        if (!paused) {
            updateStatusLabel();
        }
    }

    private void updateStatusLabel() {

        statusLabel.setText(
                "RUNNING • "
                        + speedMultiplier
                        + "x"
        );
    }

    private void changeZoom(
            double requestedZoom) {

        cameraZoom =
                Math.max(
                        0.10,
                        Math.min(
                                requestedZoom,
                                100.0
                        )
                );

        updateZoomLabel();
    }

    private void updateZoomLabel() {

        zoomLabel.setText(
                String.format(
                        "ZOOM %.0f%%",
                        cameraZoom * 100.0
                )
        );
    }

    /**
     * Creates the initial four-body N-body scenario.
     */
    private void createSolarSystem() {

        sun =
                new CelestialBody(
                        "Sun",
                        1.989e30,
                        6.9634e8,
                        new Vector2D(0.0, 0.0),
                        new Vector2D(0.0, 0.0)
                );

        earth =
                new CelestialBody(
                        "Earth",
                        5.972e24,
                        6.371e6,
                        new Vector2D(AU, 0.0),
                        new Vector2D(
                                0.0,
                                29_780.0
                        )
                );

        moon =
                new CelestialBody(
                        "Moon",
                        7.342e22,
                        1.7374e6,
                        new Vector2D(
                                AU + MOON_DISTANCE,
                                0.0
                        ),
                        new Vector2D(
                                0.0,
                                30_802.0
                        )
                );

        jupiter =
                new CelestialBody(
                        "Jupiter",
                        1.898e27,
                        6.9911e7,
                        new Vector2D(
                                5.204 * AU,
                                0.0
                        ),
                        new Vector2D(
                                0.0,
                                13_070.0
                        )
                );

        simulation.addBody(sun);
        simulation.addBody(earth);
        simulation.addBody(moon);
        simulation.addBody(jupiter);

        registerTrajectory(
                earth,
                5000
        );

        registerTrajectory(
                moon,
                5000
        );

        registerTrajectory(
                jupiter,
                5000
        );
    }

    private void registerTrajectory(
            CelestialBody body,
            int capacity) {

        Trajectory trajectory =
                new Trajectory(capacity);

        trajectory.addPoint(
                body.getPosition()
        );

        trajectories.put(
                body,
                trajectory
        );
    }

    private void startSimulation() {

        AnimationTimer timer =
                new AnimationTimer() {

                    @Override
                    public void handle(
                            long now) {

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

                                if (i % sampleInterval
                                        == 0) {

                                    recordTrajectories();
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

    private void recordTrajectories() {

        for (Map.Entry<CelestialBody, Trajectory> entry
                : trajectories.entrySet()) {

            entry.getValue().addPoint(
                    entry.getKey().getPosition()
            );
        }
    }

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

        if (trailsVisible) {

            drawAllTrajectories(
                    graphics,
                    width,
                    height
            );
        }

        drawSelectionGuide(
                graphics,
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

    private void drawAllTrajectories(
            GraphicsContext graphics,
            double width,
            double height) {

        for (Map.Entry<CelestialBody, Trajectory> entry
                : trajectories.entrySet()) {

            drawTrajectory(
                    graphics,
                    entry.getKey(),
                    entry.getValue(),
                    width,
                    height
            );
        }
    }

    private void drawTrajectory(
            GraphicsContext graphics,
            CelestialBody body,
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
                getTrailColor(body)
        );

        graphics.setLineWidth(1.0);

        boolean firstPoint = true;

        graphics.beginPath();

        for (Vector2D position
                : trajectory.getPoints()) {

            double screenX =
                    centerX
                            + (position.getX() / AU)
                            * pixelsPerAU;

            double screenY =
                    centerY
                            + (position.getY() / AU)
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

    private Color getTrailColor(
            CelestialBody body) {

        if (body == earth) {
            return Color.web("#0EA5E9");
        }

        if (body == moon) {
            return Color.web("#E2E8F0");
        }

        if (body == jupiter) {
            return Color.web("#F97316");
        }

        return Color.web("#64748B");
    }

    /**
     * Draws a subtle distance line from the Sun to the
     * selected body.
     */
    private void drawSelectionGuide(
            GraphicsContext graphics,
            double width,
            double height) {

        if (selectedBody == null
                || selectedBody == sun) {

            return;
        }

        ScreenPoint sunPoint =
                getScreenPoint(
                        sun,
                        width,
                        height,
                        false
                );

        ScreenPoint selectedPoint =
                getScreenPoint(
                        selectedBody,
                        width,
                        height,
                        false
                );

        graphics.setStroke(
                Color.web("#475569")
        );

        graphics.setLineWidth(0.8);

        graphics.setLineDashes(
                5.0,
                5.0
        );

        graphics.strokeLine(
                sunPoint.x,
                sunPoint.y,
                selectedPoint.x,
                selectedPoint.y
        );

        graphics.setLineDashes();
    }

    private void drawBody(
            GraphicsContext graphics,
            CelestialBody body,
            double width,
            double height) {

        ScreenPoint point =
                getScreenPoint(
                        body,
                        width,
                        height,
                        true
                );

        double visualRadius =
                getVisualRadius(body);

        graphics.setFill(
                getBodyColor(body)
        );

        if (body == selectedBody) {

            double ringRadius =
                    visualRadius + 7.0;

            graphics.setStroke(
                    Color.web("#FACC15")
            );

            graphics.setLineWidth(2.0);

            graphics.strokeOval(
                    point.x - ringRadius,
                    point.y - ringRadius,
                    ringRadius * 2.0,
                    ringRadius * 2.0
            );

            graphics.setFill(
                    getBodyColor(body)
            );
        }

        graphics.fillOval(
                point.x - visualRadius,
                point.y - visualRadius,
                visualRadius * 2.0,
                visualRadius * 2.0
        );

        drawSmartLabel(
                graphics,
                body,
                point,
                visualRadius
        );
    }

    /**
     * Keeps labels readable when nearby bodies occupy
     * almost the same screen location.
     */
    private void drawSmartLabel(
            GraphicsContext graphics,
            CelestialBody body,
            ScreenPoint point,
            double visualRadius) {

        graphics.setFill(
                Color.web("#CBD5E1")
        );

        double labelX =
                point.x + visualRadius + 6.0;

        double labelY =
                point.y - visualRadius;

        if (body == earth) {

            labelY =
                    point.y - visualRadius - 8.0;
        }

        if (body == moon) {

            labelX =
                    point.x + visualRadius + 8.0;

            labelY =
                    point.y + visualRadius + 13.0;
        }

        if (body == jupiter) {

            labelY =
                    point.y - visualRadius - 4.0;
        }

        graphics.fillText(
                body.getName(),
                labelX,
                labelY
        );
    }

    /**
     * Converts a body's physical position to screen space.
     *
     * At wide solar-system scales, the Moon receives a small
     * visual separation from Earth. This does not change the
     * physics position. It only prevents the two rendered
     * markers from occupying the same pixels.
     */
    private ScreenPoint getScreenPoint(
            CelestialBody body,
            double width,
            double height,
            boolean allowMoonVisualOffset) {

        double centerX =
                getCameraCenterX(width);

        double centerY =
                getCameraCenterY(height);

        double pixelsPerAU =
                getPixelsPerAU();

        double screenX =
                centerX
                        + (body.getPosition().getX() / AU)
                        * pixelsPerAU;

        double screenY =
                centerY
                        + (body.getPosition().getY() / AU)
                        * pixelsPerAU;

        if (allowMoonVisualOffset
                && body == moon) {

            ScreenPoint earthPoint =
                    getScreenPoint(
                            earth,
                            width,
                            height,
                            false
                    );

            double dx =
                    screenX - earthPoint.x;

            double dy =
                    screenY - earthPoint.y;

            double distance =
                    Math.sqrt(
                            dx * dx + dy * dy
                    );

            /*
             * Only apply a visual separation when the
             * physical Earth-Moon distance is too small
             * to distinguish at the current zoom.
             */
            double minimumVisualDistance =
                    18.0;

            if (distance
                    < minimumVisualDistance) {

                if (distance < 0.001) {

                    dx = 1.0;
                    dy = -0.6;
                    distance =
                            Math.sqrt(
                                    dx * dx
                                            + dy * dy
                            );
                }

                double scale =
                        minimumVisualDistance
                                / distance;

                screenX =
                        earthPoint.x
                                + dx * scale;

                screenY =
                        earthPoint.y
                                + dy * scale;
            }
        }

        return new ScreenPoint(
                screenX,
                screenY
        );
    }

    private Color getBodyColor(
            CelestialBody body) {

        if (body == sun) {
            return Color.web("#FDB813");
        }

        if (body == earth) {
            return Color.web("#38BDF8");
        }

        if (body == moon) {
            return Color.web("#E5E7EB");
        }

        if (body == jupiter) {
            return Color.web("#FB923C");
        }

        return Color.web("#A78BFA");
    }

    private double getVisualRadius(
            CelestialBody body) {

        if (body == sun) {
            return 14.0;
        }

        if (body == jupiter) {
            return 10.0;
        }

        if (body == earth) {
            return 7.0;
        }

        if (body == moon) {
            return 4.5;
        }

        return 6.0;
    }

    private CelestialBody findBodyAtScreenPosition(
            double mouseX,
            double mouseY) {

        double width =
                canvas.getWidth();

        double height =
                canvas.getHeight();

        CelestialBody closestBody = null;

        double closestDistance =
                Double.MAX_VALUE;

        for (CelestialBody body
                : simulation.getBodies()) {

            ScreenPoint point =
                    getScreenPoint(
                            body,
                            width,
                            height,
                            true
                    );

            double dx =
                    mouseX - point.x;

            double dy =
                    mouseY - point.y;

            double distance =
                    Math.sqrt(
                            dx * dx + dy * dy
                    );

            double selectionRadius =
                    Math.max(
                            18.0,
                            getVisualRadius(body)
                                    + 8.0
                    );

            if (distance
                    <= selectionRadius
                    && distance
                    < closestDistance) {

                closestBody = body;
                closestDistance = distance;
            }
        }

        return closestBody;
    }

    private void selectBody(
            CelestialBody body) {

        selectedBody = body;

        bodyInspector.setSelectedBody(
                body
        );

        bodyListPanel.selectBody(
                body
        );
    }

    /**
     * Centers the camera on the selected body and chooses
     * a useful scale for inspecting it.
     */
    private void focusSelectedBody() {

        if (selectedBody == null) {
            return;
        }

        double targetZoom;

        if (selectedBody == moon) {

            /*
             * Extremely high zoom is necessary because the
             * Earth-Moon separation is tiny compared with 1 AU.
             */
            targetZoom = 55.0;

        } else if (selectedBody == earth) {

            targetZoom = 8.0;

        } else if (selectedBody == jupiter) {

            targetZoom = 0.45;

        } else {

            targetZoom = 1.0;
        }

        cameraZoom = targetZoom;

        /*
         * Calculate where the selected body would appear with
         * no pan offset, then move it to canvas center.
         */
        double smallestDimension =
                Math.min(
                        canvas.getWidth(),
                        canvas.getHeight()
                );

        double pixelsPerAU =
                smallestDimension
                        * 0.38
                        * cameraZoom;

        double bodyX =
                (selectedBody.getPosition().getX()
                        / AU)
                        * pixelsPerAU;

        double bodyY =
                (selectedBody.getPosition().getY()
                        / AU)
                        * pixelsPerAU;

        cameraOffsetX =
                -bodyX;

        cameraOffsetY =
                -bodyY;

        updateZoomLabel();
    }

    private void resetCamera() {

        cameraZoom = 1.0;

        cameraOffsetX = 0.0;
        cameraOffsetY = 0.0;

        updateZoomLabel();
    }

    private double getCameraCenterX(
            double width) {

        return width / 2.0
                + cameraOffsetX;
    }

    private double getCameraCenterY(
            double height) {

        return height / 2.0
                + cameraOffsetY;
    }

    private double getPixelsPerAU() {

        double smallestDimension =
                Math.min(
                        canvas.getWidth(),
                        canvas.getHeight()
                );

        return smallestDimension
                * 0.38
                * cameraZoom;
    }

    /**
     * Simple immutable screen-coordinate pair.
     */
    private static final class ScreenPoint {

        private final double x;
        private final double y;

        private ScreenPoint(
                double x,
                double y) {

            this.x = x;
            this.y = y;
        }
    }

    public static void main(
            String[] args) {

        launch(args);
    }
}