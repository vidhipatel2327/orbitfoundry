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
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * OrbitFoundry desktop gravitational physics laboratory.
 */
public class OrbitFoundryApp extends Application {

    private static final double WIDTH = 1200.0;
    private static final double HEIGHT = 800.0;

    private static final double AU = 1.496e11;
    private static final double BASE_TIME_STEP = 3_600.0;
    private static final double MOON_DISTANCE = 3.844e8;

    private SimulationEngine simulation =
            new SimulationEngine();

    private final Map<CelestialBody, Trajectory> trajectories =
            new HashMap<>();

    private Canvas canvas;

    private Label timeLabel;
    private Label statusLabel;
    private Label zoomLabel;
    private Label scenarioLabel;

    private BodyListPanel bodyListPanel;
    private BodyInspector bodyInspector;

    private Button speed1Button;
    private Button speed10Button;
    private Button speed100Button;
    private Button speed1000Button;
    private Button trailsButton;

    private CelestialBody selectedBody;

    private CelestialBody sun;
    private CelestialBody earth;
    private CelestialBody moon;
    private CelestialBody jupiter;

    private String currentScenario =
            "Solar System";

    private double cameraZoom = 1.0;
    private double cameraOffsetX = 0.0;
    private double cameraOffsetY = 0.0;

    private double dragStartX;
    private double dragStartY;
    private double dragStartOffsetX;
    private double dragStartOffsetY;

    private boolean cameraDragging = false;
    private boolean suppressNextClick = false;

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

        bodyListPanel =
                new BodyListPanel();

        bodyInspector =
                new BodyInspector();

        HBox topBar =
                createTopBar();

        HBox bottomBar =
                createBottomBar();

        BorderPane root =
                new BorderPane();

        root.setTop(topBar);
        root.setLeft(bodyListPanel);
        root.setCenter(simulationPane);
        root.setRight(bodyInspector);
        root.setBottom(bottomBar);

        root.setStyle(
                "-fx-background-color: #050812;"
        );

        Scene scene =
                new Scene(
                        root,
                        WIDTH,
                        HEIGHT
                );

        stage.setTitle(
                "OrbitFoundry"
        );

        stage.setScene(scene);

        stage.setMinWidth(1000);
        stage.setMinHeight(680);

        loadScenario(
                currentScenario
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

    /**
     * Main application toolbar.
     */
    private HBox createTopBar() {

        Label title =
                new Label("ORBITFOUNDRY");

        title.setStyle(
                "-fx-text-fill: #F8FAFC;" +
                "-fx-font-size: 15px;" +
                "-fx-font-weight: bold;"
        );

        scenarioLabel =
                new Label();

        scenarioLabel.setStyle(
                "-fx-text-fill: #64748B;" +
                "-fx-font-size: 11px;" +
                "-fx-font-weight: bold;"
        );

        Button addBody =
                new Button("+ ADD BODY");

        Button removeBody =
                new Button("REMOVE");

        Button startOver =
                new Button("START OVER");

        MenuButton scenarios =
                new MenuButton("SCENARIOS");

        MenuItem solarSystem =
                new MenuItem(
                        "Solar System"
                );

        MenuItem earthMoon =
                new MenuItem(
                        "Earth - Moon"
                );

        MenuItem binaryStars =
                new MenuItem(
                        "Binary Stars"
                );

        MenuItem threeBody =
                new MenuItem(
                        "Three-Body Chaos"
                );

        scenarios
                .getItems()
                .addAll(
                        solarSystem,
                        earthMoon,
                        binaryStars,
                        threeBody
                );

        solarSystem.setOnAction(
                event ->
                        loadScenario(
                                "Solar System"
                        )
        );

        earthMoon.setOnAction(
                event ->
                        loadScenario(
                                "Earth - Moon"
                        )
        );

        binaryStars.setOnAction(
                event ->
                        loadScenario(
                                "Binary Stars"
                        )
        );

        threeBody.setOnAction(
                event ->
                        loadScenario(
                                "Three-Body Chaos"
                        )
        );

        addBody.setOnAction(
                event ->
                        showAddBodyDialog()
        );

        removeBody.setOnAction(
                event ->
                        removeSelectedBody()
        );

        startOver.setOnAction(
                event ->
                        loadScenario(
                                currentScenario
                        )
        );

        styleControlButton(
                addBody
        );

        styleControlButton(
                removeBody
        );

        styleControlButton(
                startOver
        );

        scenarios.setStyle(
                "-fx-background-color: #111827;" +
                "-fx-text-fill: #CBD5E1;" +
                "-fx-border-color: #334155;" +
                "-fx-border-radius: 4;" +
                "-fx-background-radius: 4;" +
                "-fx-font-size: 11px;" +
                "-fx-font-weight: bold;"
        );

        Region spacer =
                new Region();

        HBox.setHgrow(
                spacer,
                Priority.ALWAYS
        );

        HBox top =
                new HBox(
                        12,
                        title,
                        scenarioLabel,
                        spacer,
                        scenarios,
                        addBody,
                        removeBody,
                        startOver
                );

        top.setAlignment(
                Pos.CENTER_LEFT
        );

        top.setPadding(
                new Insets(
                        12,
                        18,
                        12,
                        18
                )
        );

        top.setStyle(
                "-fx-background-color: #080D18;" +
                "-fx-border-color: #1E293B;" +
                "-fx-border-width: 0 0 1 0;"
        );

        return top;
    }

    /**
     * Simulation and camera controls.
     */
    private HBox createBottomBar() {

        Button playPause =
                new Button("PAUSE");

        Button resetView =
                new Button("RESET VIEW");

        Button focus =
                new Button("FOCUS");

        Button zoomOut =
                new Button("-");

        Button zoomIn =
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

        playPause.setOnAction(event -> {

            paused = !paused;

            if (paused) {

                playPause.setText(
                        "PLAY"
                );

                statusLabel.setText(
                        "PAUSED"
                );

            } else {

                playPause.setText(
                        "PAUSE"
                );

                updateStatusLabel();
            }
        });

        resetView.setOnAction(
                event ->
                        resetCamera()
        );

        focus.setOnAction(
                event ->
                        focusSelectedBody()
        );

        zoomOut.setOnAction(
                event ->
                        changeZoom(
                                cameraZoom / 1.25
                        )
        );

        zoomIn.setOnAction(
                event ->
                        changeZoom(
                                cameraZoom * 1.25
                        )
        );

        trailsButton.setOnAction(event -> {

            trailsVisible =
                    !trailsVisible;

            trailsButton.setText(
                    trailsVisible
                            ? "TRAILS ON"
                            : "TRAILS OFF"
            );

            updateTrailsButtonStyle();
        });

        speed1Button.setOnAction(
                event ->
                        setSimulationSpeed(1)
        );

        speed10Button.setOnAction(
                event ->
                        setSimulationSpeed(10)
        );

        speed100Button.setOnAction(
                event ->
                        setSimulationSpeed(100)
        );

        speed1000Button.setOnAction(
                event ->
                        setSimulationSpeed(1000)
        );

        styleControlButton(playPause);
        styleControlButton(resetView);
        styleControlButton(focus);
        styleControlButton(zoomOut);
        styleControlButton(zoomIn);
        styleControlButton(trailsButton);

        styleControlButton(speed1Button);
        styleControlButton(speed10Button);
        styleControlButton(speed100Button);
        styleControlButton(speed1000Button);

        updateSpeedButtonStyles();
        updateTrailsButtonStyle();

        Label camera =
                new Label("CAMERA");

        Label speed =
                new Label("SPEED");

        styleSmallLabel(camera);
        styleSmallLabel(speed);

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

        HBox bottom =
                new HBox(
                        9,
                        playPause,
                        resetView,
                        focus,
                        camera,
                        zoomOut,
                        zoomIn,
                        zoomLabel,
                        trailsButton,
                        speed,
                        speed1Button,
                        speed10Button,
                        speed100Button,
                        speed1000Button,
                        statusLabel,
                        timeLabel
                );

        bottom.setAlignment(
                Pos.CENTER_LEFT
        );

        bottom.setPadding(
                new Insets(
                        12,
                        18,
                        12,
                        18
                )
        );

        bottom.setStyle(
                "-fx-background-color: #0B1120;" +
                "-fx-border-color: #1E293B;" +
                "-fx-border-width: 1 0 0 0;"
        );

        return bottom;
    }

    /**
     * Loads one of OrbitFoundry's predefined experiments.
     */
    private void loadScenario(
            String scenario) {

        currentScenario =
                scenario;

        simulation =
                new SimulationEngine();

        trajectories.clear();

        selectedBody = null;

        sun = null;
        earth = null;
        moon = null;
        jupiter = null;

        switch (scenario) {

            case "Earth - Moon":
                createEarthMoonScenario();
                break;

            case "Binary Stars":
                createBinaryStarScenario();
                break;

            case "Three-Body Chaos":
                createThreeBodyScenario();
                break;

            case "Solar System":
            default:
                createSolarSystemScenario();
                break;
        }

        bodyListPanel.setBodies(
                simulation.getBodies()
        );

        bodyListPanel.clearSelection();

        bodyInspector.setSelectedBody(
                null
        );

        scenarioLabel.setText(
                "SCENARIO • "
                        + currentScenario.toUpperCase()
        );

        paused = false;

        resetCamera();

        updateTimeLabel();
    }

    private void createSolarSystemScenario() {

        sun =
                createBody(
                        "Sun",
                        1.989e30,
                        6.9634e8,
                        0.0,
                        0.0,
                        0.0,
                        0.0
                );

        earth =
                createBody(
                        "Earth",
                        5.972e24,
                        6.371e6,
                        AU,
                        0.0,
                        0.0,
                        29_780.0
                );

        moon =
                createBody(
                        "Moon",
                        7.342e22,
                        1.7374e6,
                        AU + MOON_DISTANCE,
                        0.0,
                        0.0,
                        30_802.0
                );

        jupiter =
                createBody(
                        "Jupiter",
                        1.898e27,
                        6.9911e7,
                        5.204 * AU,
                        0.0,
                        0.0,
                        13_070.0
                );
    }

    private void createEarthMoonScenario() {

        earth =
                createBody(
                        "Earth",
                        5.972e24,
                        6.371e6,
                        0.0,
                        0.0,
                        0.0,
                        -12.5
                );

        moon =
                createBody(
                        "Moon",
                        7.342e22,
                        1.7374e6,
                        MOON_DISTANCE,
                        0.0,
                        0.0,
                        1_009.5
                );

        cameraZoom =
                55.0;
    }

    private void createBinaryStarScenario() {

        double separation =
                1.5e11;

        createBody(
                "Star A",
                1.3e30,
                5.0e8,
                -separation / 2.0,
                0.0,
                0.0,
                -17_000.0
        );

        createBody(
                "Star B",
                1.3e30,
                5.0e8,
                separation / 2.0,
                0.0,
                0.0,
                17_000.0
        );
    }

    private void createThreeBodyScenario() {

        createBody(
                "Star Alpha",
                1.0e30,
                5.0e8,
                -8.0e10,
                0.0,
                0.0,
                -14_000.0
        );

        createBody(
                "Star Beta",
                1.0e30,
                5.0e8,
                8.0e10,
                0.0,
                0.0,
                14_000.0
        );

        createBody(
                "Wanderer",
                5.0e29,
                4.0e8,
                0.0,
                1.2e11,
                17_000.0,
                0.0
        );
    }

    /**
     * Central creation path for scenario and custom bodies.
     */
    private CelestialBody createBody(
            String name,
            double mass,
            double radius,
            double x,
            double y,
            double vx,
            double vy) {

        CelestialBody body =
                new CelestialBody(
                        name,
                        mass,
                        radius,
                        new Vector2D(x, y),
                        new Vector2D(vx, vy)
                );

        simulation.addBody(body);

        registerTrajectory(
                body,
                5000
        );

        return body;
    }

    /**
     * Custom-body editor.
     */
    private void showAddBodyDialog() {

        Dialog<CelestialBody> dialog =
                new Dialog<>();

        dialog.setTitle(
                "Create Celestial Body"
        );

        dialog.setHeaderText(
                "Add a body to the current simulation"
        );

        ButtonType add =
                new ButtonType(
                        "Add Body",
                        ButtonBar.ButtonData.OK_DONE
                );

        dialog
                .getDialogPane()
                .getButtonTypes()
                .addAll(
                        add,
                        ButtonType.CANCEL
                );

        TextField name =
                new TextField(
                        "New Body"
                );

        TextField mass =
                new TextField(
                        "5.972e24"
                );

        TextField radius =
                new TextField(
                        "6.371e6"
                );

        TextField x =
                new TextField(
                        "1.496e11"
                );

        TextField y =
                new TextField(
                        "0"
                );

        TextField vx =
                new TextField(
                        "0"
                );

        TextField vy =
                new TextField(
                        "29780"
                );

        GridPane grid =
                new GridPane();

        grid.setHgap(10);
        grid.setVgap(10);

        grid.setPadding(
                new Insets(20)
        );

        addField(
                grid,
                0,
                "Name",
                name
        );

        addField(
                grid,
                1,
                "Mass (kg)",
                mass
        );

        addField(
                grid,
                2,
                "Radius (m)",
                radius
        );

        addField(
                grid,
                3,
                "Position X (m)",
                x
        );

        addField(
                grid,
                4,
                "Position Y (m)",
                y
        );

        addField(
                grid,
                5,
                "Velocity X (m/s)",
                vx
        );

        addField(
                grid,
                6,
                "Velocity Y (m/s)",
                vy
        );

        dialog
                .getDialogPane()
                .setContent(grid);

        dialog.setResultConverter(
                button -> {

                    if (button != add) {
                        return null;
                    }

                    try {

                        return new CelestialBody(
                                name.getText(),
                                Double.parseDouble(
                                        mass.getText()
                                ),
                                Double.parseDouble(
                                        radius.getText()
                                ),
                                new Vector2D(
                                        Double.parseDouble(
                                                x.getText()
                                        ),
                                        Double.parseDouble(
                                                y.getText()
                                        )
                                ),
                                new Vector2D(
                                        Double.parseDouble(
                                                vx.getText()
                                        ),
                                        Double.parseDouble(
                                                vy.getText()
                                        )
                                )
                        );

                    } catch (RuntimeException exception) {

                        return null;
                    }
                }
        );

        Optional<CelestialBody> result =
                dialog.showAndWait();

        if (result.isEmpty()) {
            return;
        }

        CelestialBody body =
                result.get();

        simulation.addBody(body);

        registerTrajectory(
                body,
                5000
        );

        bodyListPanel.setBodies(
                simulation.getBodies()
        );

        selectBody(body);
    }

    private void addField(
            GridPane grid,
            int row,
            String label,
            TextField field) {

        grid.add(
                new Label(label),
                0,
                row
        );

        grid.add(
                field,
                1,
                row
        );
    }

    /**
     * Removes the selected body.
     */
    private void removeSelectedBody() {

        if (selectedBody == null) {
            return;
        }

        simulation.removeBody(
                selectedBody
        );

        trajectories.remove(
                selectedBody
        );

        selectedBody = null;

        bodyInspector.setSelectedBody(
                null
        );

        bodyListPanel.setBodies(
                simulation.getBodies()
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

                            int interval =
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

                                if (i % interval == 0) {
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

            entry
                    .getValue()
                    .addPoint(
                            entry
                                    .getKey()
                                    .getPosition()
                    );
        }
    }

    private void configureCanvasInteraction() {

        canvas.setOnMouseClicked(event -> {

            if (suppressNextClick) {

                suppressNextClick = false;
                return;
            }

            CelestialBody body =
                    findBodyAtScreenPosition(
                            event.getX(),
                            event.getY()
                    );

            if (body != null) {
                selectBody(body);
            }
        });

        canvas.setOnScroll(event -> {

            double delta =
                    event.getDeltaY();

            if (delta == 0.0) {
                delta =
                        event.getDeltaX();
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

            dragStartX =
                    event.getX();

            dragStartY =
                    event.getY();

            dragStartOffsetX =
                    cameraOffsetX;

            dragStartOffsetY =
                    cameraOffsetY;

            cameraDragging = false;
        });

        canvas.setOnMouseDragged(event -> {

            double dx =
                    event.getX()
                            - dragStartX;

            double dy =
                    event.getY()
                            - dragStartY;

            if (Math.abs(dx) > 3
                    || Math.abs(dy) > 3) {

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
                0,
                0,
                width,
                height
        );

        if (trailsVisible) {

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

    private void drawTrajectory(
            GraphicsContext graphics,
            CelestialBody body,
            Trajectory trajectory,
            double width,
            double height) {

        if (trajectory.size() < 2) {
            return;
        }

        graphics.setStroke(
                getBodyColor(body)
                        .deriveColor(
                                0,
                                1,
                                1,
                                0.75
                        )
        );

        graphics.setLineWidth(1);

        graphics.beginPath();

        boolean first = true;

        for (Vector2D position
                : trajectory.getPoints()) {

            ScreenPoint point =
                    toScreen(
                            position,
                            width,
                            height
                    );

            if (first) {

                graphics.moveTo(
                        point.x,
                        point.y
                );

                first = false;

            } else {

                graphics.lineTo(
                        point.x,
                        point.y
                );
            }
        }

        graphics.stroke();
    }

    private void drawSelectionGuide(
            GraphicsContext graphics,
            double width,
            double height) {

        if (selectedBody == null
                || simulation
                .getBodies()
                .isEmpty()) {

            return;
        }

        CelestialBody origin =
                sun != null
                        ? sun
                        : simulation
                        .getBodies()
                        .get(0);

        if (selectedBody == origin) {
            return;
        }

        ScreenPoint start =
                getBodyScreenPoint(
                        origin,
                        width,
                        height
                );

        ScreenPoint end =
                getBodyScreenPoint(
                        selectedBody,
                        width,
                        height
                );

        graphics.setStroke(
                Color.web("#475569")
        );

        graphics.setLineWidth(0.8);

        graphics.setLineDashes(
                5,
                5
        );

        graphics.strokeLine(
                start.x,
                start.y,
                end.x,
                end.y
        );

        graphics.setLineDashes();
    }

    private void drawBody(
            GraphicsContext graphics,
            CelestialBody body,
            double width,
            double height) {

        ScreenPoint point =
                getBodyScreenPoint(
                        body,
                        width,
                        height
                );

        double radius =
                getVisualRadius(body);

        if (body == selectedBody) {

            graphics.setStroke(
                    Color.web("#FACC15")
            );

            graphics.setLineWidth(2);

            double ring =
                    radius + 7;

            graphics.strokeOval(
                    point.x - ring,
                    point.y - ring,
                    ring * 2,
                    ring * 2
            );
        }

        graphics.setFill(
                getBodyColor(body)
        );

        graphics.fillOval(
                point.x - radius,
                point.y - radius,
                radius * 2,
                radius * 2
        );

        graphics.setFill(
                Color.web("#CBD5E1")
        );

        double labelX =
                point.x
                        + radius
                        + 6;

        double labelY =
                point.y
                        - radius;

        if (body == moon) {
            labelY =
                    point.y
                            + radius
                            + 12;
        }

        graphics.fillText(
                body.getName(),
                labelX,
                labelY
        );
    }

    private ScreenPoint getBodyScreenPoint(
            CelestialBody body,
            double width,
            double height) {

        ScreenPoint actual =
                toScreen(
                        body.getPosition(),
                        width,
                        height
                );

        /*
         * Maintain visible separation between Earth and Moon
         * when the physical scale collapses them onto the same
         * screen pixels.
         */
        if (body == moon
                && earth != null) {

            ScreenPoint earthPoint =
                    toScreen(
                            earth.getPosition(),
                            width,
                            height
                    );

            double dx =
                    actual.x - earthPoint.x;

            double dy =
                    actual.y - earthPoint.y;

            double distance =
                    Math.sqrt(
                            dx * dx + dy * dy
                    );

            if (distance < 20.0) {

                if (distance < 0.001) {

                    dx = 1;
                    dy = -0.6;

                    distance =
                            Math.sqrt(
                                    dx * dx
                                            + dy * dy
                            );
                }

                double scale =
                        20.0 / distance;

                return new ScreenPoint(
                        earthPoint.x
                                + dx * scale,
                        earthPoint.y
                                + dy * scale
                );
            }
        }

        return actual;
    }

    private ScreenPoint toScreen(
            Vector2D position,
            double width,
            double height) {

        double scale =
                getPixelsPerAU();

        return new ScreenPoint(
                width / 2.0
                        + cameraOffsetX
                        + position.getX()
                        / AU
                        * scale,

                height / 2.0
                        + cameraOffsetY
                        + position.getY()
                        / AU
                        * scale
        );
    }

    private CelestialBody findBodyAtScreenPosition(
            double mouseX,
            double mouseY) {

        CelestialBody closest =
                null;

        double closestDistance =
                Double.MAX_VALUE;

        for (CelestialBody body
                : simulation.getBodies()) {

            ScreenPoint point =
                    getBodyScreenPoint(
                            body,
                            canvas.getWidth(),
                            canvas.getHeight()
                    );

            double dx =
                    mouseX - point.x;

            double dy =
                    mouseY - point.y;

            double distance =
                    Math.sqrt(
                            dx * dx + dy * dy
                    );

            if (distance <= 20
                    && distance
                    < closestDistance) {

                closest = body;
                closestDistance = distance;
            }
        }

        return closest;
    }

    private void selectBody(
            CelestialBody body) {

        selectedBody =
                body;

        bodyInspector.setSelectedBody(
                body
        );

        bodyListPanel.selectBody(
                body
        );
    }

    private void focusSelectedBody() {

        if (selectedBody == null) {
            return;
        }

        if (selectedBody == moon) {
            cameraZoom = 55;
        } else if (selectedBody == earth) {
            cameraZoom = 8;
        } else if (selectedBody == jupiter) {
            cameraZoom = 0.45;
        } else {
            cameraZoom = 2;
        }

        double scale =
                getPixelsPerAU();

        cameraOffsetX =
                -selectedBody
                        .getPosition()
                        .getX()
                        / AU
                        * scale;

        cameraOffsetY =
                -selectedBody
                        .getPosition()
                        .getY()
                        / AU
                        * scale;

        updateZoomLabel();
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

        String name =
                body.getName()
                        .toLowerCase();

        if (name.contains("star")) {
            return Color.web("#FBBF24");
        }

        return Color.web("#A78BFA");
    }

    private double getVisualRadius(
            CelestialBody body) {

        if (body == sun) {
            return 14;
        }

        if (body == jupiter) {
            return 10;
        }

        if (body == earth) {
            return 7;
        }

        if (body == moon) {
            return 4.5;
        }

        if (body.getMass() >= 1e29) {
            return 12;
        }

        return 6;
    }

    private void changeZoom(
            double requested) {

        cameraZoom =
                Math.max(
                        0.10,
                        Math.min(
                                requested,
                                100
                        )
                );

        updateZoomLabel();
    }

    private void resetCamera() {

        cameraZoom = 1;

        cameraOffsetX = 0;
        cameraOffsetY = 0;

        updateZoomLabel();
    }

    private double getPixelsPerAU() {

        double dimension =
                Math.min(
                        canvas.getWidth(),
                        canvas.getHeight()
                );

        return dimension
                * 0.38
                * cameraZoom;
    }

    private void updateZoomLabel() {

        if (zoomLabel != null) {

            zoomLabel.setText(
                    String.format(
                            "ZOOM %.0f%%",
                            cameraZoom * 100
                    )
            );
        }
    }

    private void updateTimeLabel() {

        if (timeLabel != null) {

            timeLabel.setText(
                    String.format(
                            "DAY %.1f",
                            simulation
                                    .getElapsedTime()
                                    / 86_400.0
                    )
            );
        }
    }

    private void setSimulationSpeed(
            int multiplier) {

        speedMultiplier =
                multiplier;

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

    private void updateSpeedButtonStyles() {

        styleControlButton(speed1Button);
        styleControlButton(speed10Button);
        styleControlButton(speed100Button);
        styleControlButton(speed1000Button);

        Button active;

        if (speedMultiplier == 1) {
            active = speed1Button;
        } else if (speedMultiplier == 100) {
            active = speed100Button;
        } else if (speedMultiplier == 1000) {
            active = speed1000Button;
        } else {
            active = speed10Button;
        }

        active.setStyle(
                "-fx-background-color: #0EA5E9;" +
                "-fx-text-fill: white;" +
                "-fx-border-color: #38BDF8;" +
                "-fx-border-radius: 4;" +
                "-fx-background-radius: 4;" +
                "-fx-font-size: 11px;" +
                "-fx-font-weight: bold;"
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
                    "-fx-font-weight: bold;"
            );

        } else {

            styleControlButton(
                    trailsButton
            );
        }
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
                "-fx-font-weight: bold;"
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