package com.orbitfoundry;

import com.orbitfoundry.math.Vector2D;
import com.orbitfoundry.model.CelestialBody;
import com.orbitfoundry.physics.CollisionEngine;
import com.orbitfoundry.simulation.SimulationEngine;
import com.orbitfoundry.ui.BodyInspector;
import com.orbitfoundry.ui.BodyListPanel;
import com.orbitfoundry.ui.SystemPanel;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * OrbitFoundry desktop N-body gravitational physics laboratory.
 */
public class OrbitFoundryApp extends Application {

    private static final double WIDTH = 1400.0;
    private static final double HEIGHT = 850.0;

    private static final double AU = 1.495978707e11;
    private static final double BASE_TIME_STEP = 3_600.0;
    private static final double MOON_DISTANCE = 3.844e8;

    /*
     * UI updates do not need to occur at physics frequency.
     */
    private static final long TELEMETRY_INTERVAL_NS =
            150_000_000L;

    private static final int TRAJECTORY_CAPACITY =
            2500;

    private static final String[] CUSTOM_COLORS = {
            "#A78BFA",
            "#22C55E",
            "#EC4899",
            "#EF4444",
            "#14B8A6",
            "#EAB308",
            "#8B5CF6",
            "#F43F5E",
            "#10B981",
            "#F59E0B",
            "#06B6D4",
            "#D946EF"
    };

    private SimulationEngine simulation =
            new SimulationEngine();

    private final Map<CelestialBody, Trajectory> trajectories =
            new HashMap<>();

    private final Map<CelestialBody, Color> bodyColors =
            new HashMap<>();

    private int nextCustomColorIndex = 0;

    private Canvas canvas;

    private Label timeLabel;
    private Label statusLabel;
    private Label zoomLabel;
    private Label scenarioLabel;
    private MenuButton scenarioMenu;

    private BodyListPanel bodyListPanel;
    private BodyInspector bodyInspector;
    private SystemPanel systemPanel;

    private VBox rightContent;
    private ScrollPane rightScroll;
    private VBox addBodyPanel;

    private TextField addNameField;
    private TextField addMassField;
    private TextField addRadiusField;
    private TextField addXField;
    private TextField addYField;
    private TextField addVxField;
    private TextField addVyField;

    private Label addBodyErrorLabel;

    private Button speed1Button;
    private Button speed10Button;
    private Button speed100Button;
    private Button speed1000Button;
    private Button trailsButton;

    private CelestialBody selectedBody;

    private CelestialBody sun;
    private CelestialBody mercury;
    private CelestialBody venus;
    private CelestialBody earth;
    private CelestialBody moon;
    private CelestialBody mars;
    private CelestialBody jupiter;
    private CelestialBody saturn;
    private CelestialBody uranus;
    private CelestialBody neptune;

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
    private boolean trackingFocus = false;

    private int speedMultiplier = 10;

    private long lastTelemetryUpdate = 0L;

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

        systemPanel =
                new SystemPanel();

        addBodyPanel =
                createAddBodyPanel();

        rightContent =
                new VBox(
                        bodyInspector,
                        systemPanel
                );

        rightContent.setFillWidth(true);

        rightScroll =
                new ScrollPane(
                        rightContent
                );

        rightScroll.setFitToWidth(true);

        rightScroll.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );

        rightScroll.setVbarPolicy(
                ScrollPane.ScrollBarPolicy.AS_NEEDED
        );

        rightScroll.setPrefWidth(285);
        rightScroll.setMinWidth(225);
        rightScroll.setMaxWidth(330);

        rightScroll.setStyle(
                "-fx-background: #0B1120;" +
                "-fx-background-color: #0B1120;" +
                "-fx-border-color: #1E293B;" +
                "-fx-border-width: 0 0 0 1;"
        );

        BorderPane root =
                new BorderPane();

        root.setTop(
                createTopBar()
        );

        root.setLeft(
                bodyListPanel
        );

        root.setCenter(
                simulationPane
        );

        root.setRight(
                rightScroll
        );

        root.setBottom(
                createBottomBar()
        );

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

        stage.setMinWidth(950);
        stage.setMinHeight(650);

        bodyListPanel.setOnBodySelected(
                this::selectBody
        );

        loadScenario(
                currentScenario
        );

        stage.show();

        canvas.widthProperty().bind(
                simulationPane.widthProperty()
        );

        canvas.heightProperty().bind(
                simulationPane.heightProperty()
        );

        configureCanvasInteraction();

        /*
         * Once the canvas has real dimensions,
         * frame the entire initial Solar System.
         */
        javafx.application.Platform.runLater(
                this::fitSystem
        );

        startSimulation();
    }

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

        Button fitSystemButton =
                new Button("FIT SYSTEM");

        Button addBodyButton =
                new Button("+ ADD BODY");

        Button removeBodyButton =
                new Button("REMOVE");

        Button startOverButton =
                new Button("START OVER");

        scenarioMenu = new MenuButton("SOLAR SYSTEM");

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

        scenarioMenu
                .getItems()
                .addAll(
                        solarSystem,
                        earthMoon,
                        binaryStars,
                        threeBody
                );

        solarSystem.setOnAction(
                event ->
                        loadScenarioAndFit(
                                "Solar System"
                        )
        );

        earthMoon.setOnAction(
                event ->
                        loadScenarioAndFit(
                                "Earth - Moon"
                        )
        );

        binaryStars.setOnAction(
                event ->
                        loadScenarioAndFit(
                                "Binary Stars"
                        )
        );

        threeBody.setOnAction(
                event ->
                        loadScenarioAndFit(
                                "Three-Body Chaos"
                        )
        );

        fitSystemButton.setOnAction(
                event ->
                        fitSystem()
        );

        addBodyButton.setOnAction(
                event ->
                        showAddBodyPanel()
        );

        removeBodyButton.setOnAction(
                event ->
                        removeSelectedBody()
        );

        startOverButton.setOnAction(
                event ->
                        loadScenarioAndFit(
                                currentScenario
                        )
        );

        styleControlButton(
                fitSystemButton
        );

        styleControlButton(
                addBodyButton
        );

        styleControlButton(
                removeBodyButton
        );

        styleControlButton(
                startOverButton
        );

        scenarioMenu.setStyle(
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
                        10,
                        title,
                        scenarioLabel,
                        spacer,
                        fitSystemButton,
                        scenarioMenu,
                        addBodyButton,
                        removeBodyButton,
                        startOverButton
                );

        top.setAlignment(
                Pos.CENTER_LEFT
        );

        top.setPadding(
                new Insets(
                        11,
                        16,
                        11,
                        16
                )
        );

        top.setStyle(
                "-fx-background-color: #080D18;" +
                "-fx-border-color: #1E293B;" +
                "-fx-border-width: 0 0 1 0;"
        );

        return top;
    }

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

                playPause.setText("PLAY");

                statusLabel.setText(
                        "PAUSED"
                );

            } else {

                playPause.setText("PAUSE");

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
                "-fx-font-size: 12px;" +
                "-fx-font-weight: bold;"
        );

        statusLabel.setStyle(
                "-fx-text-fill: #38BDF8;" +
                "-fx-font-size: 11px;" +
                "-fx-font-weight: bold;"
        );

        zoomLabel.setStyle(
                "-fx-text-fill: #94A3B8;" +
                "-fx-font-size: 10px;" +
                "-fx-font-weight: bold;"
        );

        HBox bottom =
                new HBox(
                        8,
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
                        11,
                        16,
                        11,
                        16
                )
        );

        bottom.setStyle(
                "-fx-background-color: #0B1120;" +
                "-fx-border-color: #1E293B;" +
                "-fx-border-width: 1 0 0 0;"
        );

        return bottom;
    }

    /*
     * -------------------------------------------------------
     * SCENARIOS
     * -------------------------------------------------------
     */

    private void loadScenarioAndFit(
            String scenario) {

        loadScenario(scenario);

        javafx.application.Platform.runLater(
                this::fitSystem
        );
    }

    private void loadScenario(
            String scenario) {

        currentScenario =
                scenario;
        trackingFocus = false;

        simulation =
                new SimulationEngine();

        trajectories.clear();
        bodyColors.clear();

        nextCustomColorIndex = 0;

        selectedBody = null;

        clearPlanetReferences();

        hideAddBodyPanel();

        if (systemPanel != null) {
            systemPanel.clearEvents();
        }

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

        refreshBodyList();

        bodyListPanel.clearSelection();

        bodyInspector.setSelectedBody(
                null
        );

        scenarioLabel.setText(
                "SCENARIO • "
                        + currentScenario.toUpperCase()
        );

        if (scenarioMenu != null) {
            scenarioMenu.setText(currentScenario.toUpperCase());
        }

        paused = false;

        resetCamera();

        updateTimeLabel();

        updateTelemetryImmediately();

        if (systemPanel != null) {

            systemPanel.addEvent(
                    "Loaded scenario: "
                            + currentScenario
            );
        }
    }

    private void clearPlanetReferences() {

        sun = null;
        mercury = null;
        venus = null;
        earth = null;
        moon = null;
        mars = null;
        jupiter = null;
        saturn = null;
        uranus = null;
        neptune = null;
    }

    /**
     * Complete major-planet Solar System.
     *
     * Distances and velocities are approximate mean values.
     * Bodies begin along the +X axis with tangential +Y velocity.
     */
    private void createSolarSystemScenario() {

        sun =
                createScenarioBody(
                        "Sun",
                        1.9885e30,
                        6.9634e8,
                        0.0,
                        0.0,
                        0.0,
                        0.0,
                        "#FDB813"
                );

        mercury =
                createScenarioBody(
                        "Mercury",
                        3.3011e23,
                        2.4397e6,
                        0.3871 * AU,
                        0.0,
                        0.0,
                        47_360.0,
                        "#9CA3AF"
                );

        venus =
                createScenarioBody(
                        "Venus",
                        4.8675e24,
                        6.0518e6,
                        0.7233 * AU,
                        0.0,
                        0.0,
                        35_020.0,
                        "#F4D06F"
                );

        earth =
                createScenarioBody(
                        "Earth",
                        5.97237e24,
                        6.371e6,
                        1.0 * AU,
                        0.0,
                        0.0,
                        29_780.0,
                        "#38BDF8"
                );

        moon =
                createScenarioBody(
                        "Moon",
                        7.342e22,
                        1.7374e6,
                        AU + MOON_DISTANCE,
                        0.0,
                        0.0,
                        30_802.0,
                        "#E5E7EB"
                );

        mars =
                createScenarioBody(
                        "Mars",
                        6.4171e23,
                        3.3895e6,
                        1.5237 * AU,
                        0.0,
                        0.0,
                        24_070.0,
                        "#EF6C45"
                );

        jupiter =
                createScenarioBody(
                        "Jupiter",
                        1.8982e27,
                        6.9911e7,
                        5.2028 * AU,
                        0.0,
                        0.0,
                        13_070.0,
                        "#FB923C"
                );

        saturn =
                createScenarioBody(
                        "Saturn",
                        5.6834e26,
                        5.8232e7,
                        9.5388 * AU,
                        0.0,
                        0.0,
                        9_680.0,
                        "#E9C46A"
                );

        uranus =
                createScenarioBody(
                        "Uranus",
                        8.6810e25,
                        2.5362e7,
                        19.1914 * AU,
                        0.0,
                        0.0,
                        6_800.0,
                        "#67E8F9"
                );

        neptune =
                createScenarioBody(
                        "Neptune",
                        1.02413e26,
                        2.4622e7,
                        30.0611 * AU,
                        0.0,
                        0.0,
                        5_430.0,
                        "#3B82F6"
                );
    }

    private void createEarthMoonScenario() {

        earth =
                createScenarioBody(
                        "Earth",
                        5.97237e24,
                        6.371e6,
                        0.0,
                        0.0,
                        0.0,
                        -12.5,
                        "#38BDF8"
                );

        moon =
                createScenarioBody(
                        "Moon",
                        7.342e22,
                        1.7374e6,
                        MOON_DISTANCE,
                        0.0,
                        0.0,
                        1_009.5,
                        "#E5E7EB"
                );
    }

    private void createBinaryStarScenario() {

        double separation =
                1.5e11;

        createScenarioBody(
                "Star A",
                1.3e30,
                5.0e8,
                -separation / 2.0,
                0.0,
                0.0,
                -17_000.0,
                "#FBBF24"
        );

        createScenarioBody(
                "Star B",
                1.3e30,
                5.0e8,
                separation / 2.0,
                0.0,
                0.0,
                17_000.0,
                "#F97316"
        );
    }

    private void createThreeBodyScenario() {

        createScenarioBody(
                "Star Alpha",
                1.0e30,
                5.0e8,
                -8.0e10,
                0.0,
                0.0,
                -14_000.0,
                "#FBBF24"
        );

        createScenarioBody(
                "Star Beta",
                1.0e30,
                5.0e8,
                8.0e10,
                0.0,
                0.0,
                14_000.0,
                "#F97316"
        );

        createScenarioBody(
                "Wanderer",
                5.0e29,
                4.0e8,
                0.0,
                1.2e11,
                17_000.0,
                0.0,
                "#A78BFA"
        );
    }

    private CelestialBody createScenarioBody(
            String name,
            double mass,
            double radius,
            double x,
            double y,
            double vx,
            double vy,
            String color) {

        CelestialBody body =
                new CelestialBody(
                        name,
                        mass,
                        radius,
                        new Vector2D(
                                x,
                                y
                        ),
                        new Vector2D(
                                vx,
                                vy
                        )
                );

        simulation.addBody(body);

        bodyColors.put(
                body,
                Color.web(color)
        );

        registerTrajectory(
                body
        );

        return body;
    }

    /*
     * -------------------------------------------------------
     * PERFORMANCE-OPTIMIZED SIMULATION LOOP
     * -------------------------------------------------------
     */

    private void startSimulation() {

        AnimationTimer timer =
                new AnimationTimer() {

                    @Override
                    public void handle(
                            long now) {

                        if (!paused) {

                            int trajectoryInterval =
                                    getTrajectorySampleInterval();

                            for (int i = 0;
                                 i < speedMultiplier;
                                 i++) {

                                simulation.step(
                                        BASE_TIME_STEP
                                );

                                /*
                                 * Collision detection is much cheaper
                                 * than rendering thousands of lines,
                                 * but at high speed it still does not
                                 * need to run on every substep.
                                 */
                                if (i % getCollisionCheckInterval()
                                        == 0) {

                                    processCollisions();
                                }

                                if (i % trajectoryInterval
                                        == 0) {

                                    recordTrajectories();
                                }
                            }
                        }

                        if (trackingFocus) {
                            updateTrackingCamera();
                        }

                        /*
                         * Canvas remains visually responsive.
                         */
                        render();

                        /*
                         * Expensive labels/statistics update at a
                         * lower frequency than canvas rendering.
                         */
                        if (now - lastTelemetryUpdate
                                >= TELEMETRY_INTERVAL_NS) {

                            updateTimeLabel();

                            bodyInspector.update();

                            systemPanel.update(
                                    simulation.getBodies(),
                                    simulation.getElapsedTime()
                            );

                            lastTelemetryUpdate = now;
                        }
                    }
                };

        timer.start();
    }

    private int getTrajectorySampleInterval() {

        if (speedMultiplier >= 1000) {
            return 40;
        }

        if (speedMultiplier >= 100) {
            return 8;
        }

        if (speedMultiplier >= 10) {
            return 2;
        }

        return 1;
    }

    private int getCollisionCheckInterval() {

        if (speedMultiplier >= 1000) {
            return 10;
        }

        if (speedMultiplier >= 100) {
            return 4;
        }

        return 1;
    }

    private void registerTrajectory(
            CelestialBody body) {

        Trajectory trajectory =
                new Trajectory(
                        TRAJECTORY_CAPACITY
                );

        trajectory.addPoint(
                body.getPosition()
        );

        trajectories.put(
                body,
                trajectory
        );
    }

    private void recordTrajectories() {

        for (Map.Entry<CelestialBody, Trajectory> entry
                : trajectories.entrySet()) {

            entry.getValue().addPoint(
                    entry.getKey()
                            .getPosition()
            );
        }
    }

    /*
     * -------------------------------------------------------
     * COLLISIONS
     * -------------------------------------------------------
     */

    private void processCollisions() {

        List<CelestialBody> bodies =
                new ArrayList<>(
                        simulation.getBodies()
                );

        for (int i = 0;
             i < bodies.size();
             i++) {

            for (int j = i + 1;
                 j < bodies.size();
                 j++) {

                CelestialBody first =
                        bodies.get(i);

                CelestialBody second =
                        bodies.get(j);

                if (!simulation
                        .getBodies()
                        .contains(first)
                        ||
                        !simulation
                                .getBodies()
                                .contains(second)) {

                    continue;
                }

                if (CollisionEngine.areColliding(
                        first,
                        second)) {

                    mergeCollision(
                            first,
                            second
                    );

                    return;
                }
            }
        }
    }

    private void mergeCollision(
            CelestialBody first,
            CelestialBody second) {

        String mergedName =
                first.getName()
                        + "+"
                        + second.getName();

        CelestialBody merged =
                CollisionEngine.merge(
                        first,
                        second,
                        mergedName
                );

        Color mergedColor =
                chooseMergedColor(
                        first,
                        second
                );

        boolean selectionAffected =
                selectedBody == first
                        || selectedBody == second;

        simulation.removeBody(first);
        simulation.removeBody(second);

        trajectories.remove(first);
        trajectories.remove(second);

        bodyColors.remove(first);
        bodyColors.remove(second);

        simulation.addBody(merged);

        bodyColors.put(
                merged,
                mergedColor
        );

        registerTrajectory(
                merged
        );

        updatePlanetReferencesAfterCollision(
                first,
                second,
                merged
        );

        refreshBodyList();

        if (selectionAffected) {
            selectBody(merged);
        }

        systemPanel.addEvent(
                "Collision: "
                        + first.getName()
                        + " + "
                        + second.getName()
                        + " → "
                        + merged.getName()
        );
    }

    private Color chooseMergedColor(
            CelestialBody first,
            CelestialBody second) {

        CelestialBody dominant =
                first.getMass()
                        >= second.getMass()
                        ? first
                        : second;

        return bodyColors.getOrDefault(
                dominant,
                Color.web("#A78BFA")
        );
    }

    private void updatePlanetReferencesAfterCollision(
            CelestialBody first,
            CelestialBody second,
            CelestialBody merged) {

        if (first == sun || second == sun) {
            sun = merged;
        }

        if (first == mercury || second == mercury) {
            mercury = merged;
        }

        if (first == venus || second == venus) {
            venus = merged;
        }

        if (first == earth || second == earth) {
            earth = merged;
        }

        if (first == moon || second == moon) {
            moon = null;
        }

        if (first == mars || second == mars) {
            mars = merged;
        }

        if (first == jupiter || second == jupiter) {
            jupiter = merged;
        }

        if (first == saturn || second == saturn) {
            saturn = merged;
        }

        if (first == uranus || second == uranus) {
            uranus = merged;
        }

        if (first == neptune || second == neptune) {
            neptune = merged;
        }
    }

    /*
     * -------------------------------------------------------
     * CAMERA
     * -------------------------------------------------------
     */

    private void fitSystem() {

        trackingFocus = false;
        List<CelestialBody> bodies =
                simulation.getBodies();

        if (bodies.isEmpty()
                || canvas.getWidth() <= 0
                || canvas.getHeight() <= 0) {

            return;
        }

        double minX =
                Double.POSITIVE_INFINITY;

        double maxX =
                Double.NEGATIVE_INFINITY;

        double minY =
                Double.POSITIVE_INFINITY;

        double maxY =
                Double.NEGATIVE_INFINITY;

        for (CelestialBody body : bodies) {

            double x =
                    body.getPosition()
                            .getX();

            double y =
                    body.getPosition()
                            .getY();

            minX = Math.min(
                    minX,
                    x
            );

            maxX = Math.max(
                    maxX,
                    x
            );

            minY = Math.min(
                    minY,
                    y
            );

            maxY = Math.max(
                    maxY,
                    y
            );
        }

        double physicalWidth =
                Math.max(
                        maxX - minX,
                        0.1 * AU
                );

        double physicalHeight =
                Math.max(
                        maxY - minY,
                        0.1 * AU
                );

        double centerPhysicalX =
                (minX + maxX) / 2.0;

        double centerPhysicalY =
                (minY + maxY) / 2.0;

        double availableWidth =
                Math.max(
                        100,
                        canvas.getWidth() * 0.78
                );

        double availableHeight =
                Math.max(
                        100,
                        canvas.getHeight() * 0.78
                );

        double pixelsPerMeter =
                Math.min(
                        availableWidth
                                / physicalWidth,
                        availableHeight
                                / physicalHeight
                );

        double basePixelsPerAU =
                Math.min(
                        canvas.getWidth(),
                        canvas.getHeight()
                )
                * 0.38;

        cameraZoom =
                (pixelsPerMeter * AU)
                        / basePixelsPerAU;

        cameraZoom =
                Math.max(
                        0.01,
                        Math.min(
                                cameraZoom,
                                100.0
                        )
                );

        double scale =
                getPixelsPerAU();

        cameraOffsetX =
                -(centerPhysicalX / AU)
                        * scale;

        cameraOffsetY =
                -(centerPhysicalY / AU)
                        * scale;

        updateZoomLabel();
    }

    private void focusSelectedBody() {

        if (selectedBody == null) {
            return;
        }

        if (selectedBody == moon) {

            cameraZoom = 55.0;

        } else if (selectedBody == earth) {

            cameraZoom = 8.0;

        } else if (selectedBody == mercury
                || selectedBody == venus
                || selectedBody == mars) {

            cameraZoom = 3.0;

        } else if (selectedBody == jupiter
                || selectedBody == saturn) {

            cameraZoom = 0.6;

        } else if (selectedBody == uranus
                || selectedBody == neptune) {

            cameraZoom = 0.25;

        } else {

            cameraZoom = 2.0;
        }

        trackingFocus = true;
        updateTrackingCamera();
        updateZoomLabel();
    }

    private void updateTrackingCamera() {
        if (!trackingFocus || selectedBody == null || !simulation.getBodies().contains(selectedBody)) {
            trackingFocus = false;
            return;
        }

        double scale = getPixelsPerAU();
        cameraOffsetX = -(selectedBody.getPosition().getX() / AU) * scale;
        cameraOffsetY = -(selectedBody.getPosition().getY() / AU) * scale;
    }

    private void resetCamera() {

        trackingFocus = false;
        cameraZoom = 1.0;

        cameraOffsetX = 0.0;
        cameraOffsetY = 0.0;

        updateZoomLabel();
    }

    private void changeZoom(
            double requested) {

        trackingFocus = false;
        cameraZoom =
                Math.max(
                        0.01,
                        Math.min(
                                requested,
                                100.0
                        )
                );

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

    /*
     * -------------------------------------------------------
     * CANVAS INTERACTION
     * -------------------------------------------------------
     */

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

            if (Math.abs(dx) > 3.0
                    || Math.abs(dy) > 3.0) {

                cameraDragging = true;
            }

            if (cameraDragging) {

                trackingFocus = false;
                cameraOffsetX =
                        dragStartOffsetX
                                + dx;

                cameraOffsetY =
                        dragStartOffsetY
                                + dy;
            }
        });

        canvas.setOnMouseReleased(event -> {

            if (cameraDragging) {
                suppressNextClick = true;
            }

            cameraDragging = false;
        });
    }

    /*
     * -------------------------------------------------------
     * RENDERING
     * -------------------------------------------------------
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
                                0.68
                        )
        );

        graphics.setLineWidth(
                0.9
        );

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
                        && simulation
                        .getBodies()
                        .contains(sun)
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

        graphics.setLineWidth(
                0.7
        );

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

            graphics.setLineWidth(
                    2.0
            );

            double ring =
                    radius + 6.0;

            graphics.strokeOval(
                    point.x - ring,
                    point.y - ring,
                    ring * 2.0,
                    ring * 2.0
            );
        }

        graphics.setFill(
                getBodyColor(body)
        );

        graphics.fillOval(
                point.x - radius,
                point.y - radius,
                radius * 2.0,
                radius * 2.0
        );

        /*
         * At very wide Solar System views, labels would
         * otherwise overlap heavily. Always label selected
         * bodies, and label all bodies once sufficiently zoomed.
         */
        if (cameraZoom >= 0.18
                || body == selectedBody
                || body == sun) {

            graphics.setFill(
                    Color.web("#CBD5E1")
            );

            double labelX =
                    point.x
                            + radius
                            + 5.0;

            double labelY =
                    point.y
                            - radius;

            if (body == moon) {
                labelY =
                        point.y
                                + radius
                                + 11.0;
            }

            graphics.fillText(
                    body.getName(),
                    labelX,
                    labelY
            );
        }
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
         * Earth/Moon visual separation only affects display,
         * never the physical simulation.
         */
        if (body == moon
                && earth != null
                && simulation
                .getBodies()
                .contains(earth)) {

            ScreenPoint earthPoint =
                    toScreen(
                            earth.getPosition(),
                            width,
                            height
                    );

            double dx =
                    actual.x
                            - earthPoint.x;

            double dy =
                    actual.y
                            - earthPoint.y;

            double distance =
                    Math.sqrt(
                            dx * dx
                                    + dy * dy
                    );

            if (distance < 18.0) {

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
                        18.0 / distance;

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
                            dx * dx
                                    + dy * dy
                    );

            double hitRadius =
                    Math.max(
                            15.0,
                            getVisualRadius(body)
                                    + 6.0
                    );

            if (distance <= hitRadius
                    && distance
                    < closestDistance) {

                closest = body;
                closestDistance = distance;
            }
        }

        return closest;
    }

    /*
     * -------------------------------------------------------
     * BODY APPEARANCE
     * -------------------------------------------------------
     */

    private Color getBodyColor(
            CelestialBody body) {

        return bodyColors.getOrDefault(
                body,
                Color.web("#A78BFA")
        );
    }

    private double getVisualRadius(
            CelestialBody body) {

        if (body == sun) {
            return 12.0;
        }

        if (body == jupiter) {
            return 8.0;
        }

        if (body == saturn) {
            return 7.5;
        }

        if (body == uranus
                || body == neptune) {

            return 6.5;
        }

        if (body == earth
                || body == venus) {

            return 5.5;
        }

        if (body == mars) {
            return 5.0;
        }

        if (body == mercury) {
            return 4.5;
        }

        if (body == moon) {
            return 3.5;
        }

        if (body.getMass() >= 1e29) {
            return 10.0;
        }

        return 5.5;
    }

    /*
     * -------------------------------------------------------
     * CUSTOM BODY EDITOR
     * -------------------------------------------------------
     */

    private VBox createAddBodyPanel() {

        Label heading =
                new Label("CREATE BODY");

        heading.setStyle(
                "-fx-text-fill: #F8FAFC;" +
                "-fx-font-size: 13px;" +
                "-fx-font-weight: bold;"
        );

        Label subtitle =
                new Label(
                        "Add a celestial body without leaving the simulation."
                );

        subtitle.setWrapText(true);

        subtitle.setStyle(
                "-fx-text-fill: #64748B;" +
                "-fx-font-size: 10px;"
        );

        addNameField =
                createEditorField(
                        "New Body"
                );

        addMassField =
                createEditorField(
                        "5.972e24"
                );

        addRadiusField =
                createEditorField(
                        "6.371e6"
                );

        addXField =
                createEditorField(
                        "1.496e11"
                );

        addYField =
                createEditorField("0");

        addVxField =
                createEditorField("0");

        addVyField =
                createEditorField(
                        "29780"
                );

        addBodyErrorLabel =
                new Label();

        addBodyErrorLabel.setWrapText(true);

        addBodyErrorLabel.setStyle(
                "-fx-text-fill: #F87171;" +
                "-fx-font-size: 10px;"
        );

        Button create =
                new Button("CREATE");

        Button cancel =
                new Button("CANCEL");

        styleControlButton(create);
        styleControlButton(cancel);

        create.setOnAction(
                event ->
                        createCustomBodyFromPanel()
        );

        cancel.setOnAction(
                event ->
                        hideAddBodyPanel()
        );

        HBox actions =
                new HBox(
                        8,
                        create,
                        cancel
                );

        VBox panel =
                new VBox(
                        8,
                        heading,
                        subtitle,
                        createEditorRow(
                                "NAME",
                                addNameField
                        ),
                        createEditorRow(
                                "MASS (KG)",
                                addMassField
                        ),
                        createEditorRow(
                                "RADIUS (M)",
                                addRadiusField
                        ),
                        createEditorRow(
                                "POSITION X (M)",
                                addXField
                        ),
                        createEditorRow(
                                "POSITION Y (M)",
                                addYField
                        ),
                        createEditorRow(
                                "VELOCITY X (M/S)",
                                addVxField
                        ),
                        createEditorRow(
                                "VELOCITY Y (M/S)",
                                addVyField
                        ),
                        addBodyErrorLabel,
                        actions
                );

        panel.setPadding(
                new Insets(16)
        );

        panel.setStyle(
                "-fx-background-color: #0F172A;" +
                "-fx-border-color: #334155;" +
                "-fx-border-width: 0 0 1 0;"
        );

        return panel;
    }

    private TextField createEditorField(
            String value) {

        TextField field =
                new TextField(value);

        field.setMaxWidth(
                Double.MAX_VALUE
        );

        field.setStyle(
                "-fx-background-color: #111827;" +
                "-fx-text-fill: #E2E8F0;" +
                "-fx-border-color: #334155;" +
                "-fx-border-radius: 4;" +
                "-fx-background-radius: 4;"
        );

        return field;
    }

    private VBox createEditorRow(
            String title,
            TextField field) {

        Label label =
                new Label(title);

        label.setStyle(
                "-fx-text-fill: #64748B;" +
                "-fx-font-size: 9px;" +
                "-fx-font-weight: bold;"
        );

        return new VBox(
                3,
                label,
                field
        );
    }

    private void showAddBodyPanel() {

        if (!rightContent
                .getChildren()
                .contains(addBodyPanel)) {

            rightContent
                    .getChildren()
                    .add(
                            0,
                            addBodyPanel
                    );
        }

        addBodyErrorLabel.setText("");

        rightScroll.setVvalue(0.0);

        paused = true;

        statusLabel.setText(
                "PAUSED • EDITING BODY"
        );
    }

    private void hideAddBodyPanel() {

        if (rightContent != null
                && addBodyPanel != null) {

            rightContent
                    .getChildren()
                    .remove(addBodyPanel);
        }

        if (addBodyErrorLabel != null) {
            addBodyErrorLabel.setText("");
        }
    }

    private void createCustomBodyFromPanel() {

        try {

            String name =
                    addNameField
                            .getText()
                            .trim();

            if (name.isBlank()) {

                throw new IllegalArgumentException(
                        "Name cannot be blank."
                );
            }

            double mass =
                    Double.parseDouble(
                            addMassField.getText()
                    );

            double radius =
                    Double.parseDouble(
                            addRadiusField.getText()
                    );

            double x =
                    Double.parseDouble(
                            addXField.getText()
                    );

            double y =
                    Double.parseDouble(
                            addYField.getText()
                    );

            double vx =
                    Double.parseDouble(
                            addVxField.getText()
                    );

            double vy =
                    Double.parseDouble(
                            addVyField.getText()
                    );

            if (!Double.isFinite(mass)
                    || mass <= 0.0) {

                throw new IllegalArgumentException(
                        "Mass must be greater than zero."
                );
            }

            if (!Double.isFinite(radius)
                    || radius <= 0.0) {

                throw new IllegalArgumentException(
                        "Radius must be greater than zero."
                );
            }

            if (!Double.isFinite(x)
                    || !Double.isFinite(y)
                    || !Double.isFinite(vx)
                    || !Double.isFinite(vy)) {

                throw new IllegalArgumentException(
                        "Position and velocity must be finite numbers."
                );
            }

            CelestialBody body =
                    new CelestialBody(
                            name,
                            mass,
                            radius,
                            new Vector2D(
                                    x,
                                    y
                            ),
                            new Vector2D(
                                    vx,
                                    vy
                            )
                    );

            simulation.addBody(body);

            assignCustomColor(body);

            registerTrajectory(body);

            refreshBodyList();

            selectBody(body);

            systemPanel.addEvent(
                    "Created body: "
                            + body.getName()
            );

            hideAddBodyPanel();

            paused = false;

            updateStatusLabel();

            updateTelemetryImmediately();

        } catch (NumberFormatException exception) {

            addBodyErrorLabel.setText(
                    "Enter valid numbers. Scientific notation such as 5.972e24 is supported."
            );

        } catch (IllegalArgumentException exception) {

            addBodyErrorLabel.setText(
                    exception.getMessage()
            );
        }
    }

    private void assignCustomColor(
            CelestialBody body) {

        String color =
                CUSTOM_COLORS[
                        nextCustomColorIndex
                                % CUSTOM_COLORS.length
                ];

        nextCustomColorIndex++;

        bodyColors.put(
                body,
                Color.web(color)
        );
    }

    /*
     * -------------------------------------------------------
     * SELECTION / REMOVAL / UI
     * -------------------------------------------------------
     */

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

    private void removeSelectedBody() {

        if (selectedBody == null) {
            return;
        }

        trackingFocus = false;

        String name =
                selectedBody.getName();

        simulation.removeBody(
                selectedBody
        );

        trajectories.remove(
                selectedBody
        );

        bodyColors.remove(
                selectedBody
        );

        clearReferenceIfMatching(
                selectedBody
        );

        selectedBody = null;

        bodyInspector.setSelectedBody(
                null
        );

        refreshBodyList();

        systemPanel.addEvent(
                "Removed body: "
                        + name
        );

        updateTelemetryImmediately();
    }

    private void clearReferenceIfMatching(
            CelestialBody body) {

        if (body == sun) sun = null;
        if (body == mercury) mercury = null;
        if (body == venus) venus = null;
        if (body == earth) earth = null;
        if (body == moon) moon = null;
        if (body == mars) mars = null;
        if (body == jupiter) jupiter = null;
        if (body == saturn) saturn = null;
        if (body == uranus) uranus = null;
        if (body == neptune) neptune = null;
    }

    private void refreshBodyList() {

        bodyListPanel.setBodies(
                simulation.getBodies()
        );
    }

    private void updateTelemetryImmediately() {

        if (systemPanel != null) {

            systemPanel.update(
                    simulation.getBodies(),
                    simulation.getElapsedTime()
            );
        }

        if (bodyInspector != null) {
            bodyInspector.update();
        }

        updateTimeLabel();
    }

    /*
     * -------------------------------------------------------
     * CONTROL STYLING
     * -------------------------------------------------------
     */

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

    private void updateZoomLabel() {

        if (zoomLabel != null) {

            zoomLabel.setText(
                    String.format(
                            "ZOOM %.1f%%",
                            cameraZoom * 100.0
                    )
            );
        }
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