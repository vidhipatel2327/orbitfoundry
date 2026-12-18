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
 * OrbitFoundry desktop gravitational physics laboratory.
 */
public class OrbitFoundryApp extends Application {

    private static final double WIDTH = 1400.0;
    private static final double HEIGHT = 850.0;

    private static final double AU = 1.496e11;
    private static final double BASE_TIME_STEP = 3_600.0;
    private static final double MOON_DISTANCE = 3.844e8;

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

        systemPanel =
                new SystemPanel();

        addBodyPanel =
                createAddBodyPanel();

        rightContent =
                new VBox(
                        0,
                        bodyInspector,
                        systemPanel
                );

        rightContent.setFillWidth(true);

        rightScroll =
                new ScrollPane(
                        rightContent
                );

        rightScroll.setFitToWidth(true);
        rightScroll.setFitToHeight(false);

        rightScroll.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );

        rightScroll.setVbarPolicy(
                ScrollPane.ScrollBarPolicy.AS_NEEDED
        );

        rightScroll.setPrefWidth(285);
        rightScroll.setMinWidth(230);
        rightScroll.setMaxWidth(330);

        rightScroll.setStyle(
                "-fx-background: #0B1120;" +
                "-fx-background-color: #0B1120;" +
                "-fx-border-color: #1E293B;" +
                "-fx-border-width: 0 0 0 1;"
        );

        HBox topBar =
                createTopBar();

        HBox bottomBar =
                createBottomBar();

        BorderPane root =
                new BorderPane();

        root.setTop(topBar);
        root.setLeft(bodyListPanel);
        root.setCenter(simulationPane);
        root.setRight(rightScroll);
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

        Button addBody =
                new Button("+ ADD BODY");

        Button removeBody =
                new Button("REMOVE");

        Button startOver =
                new Button("START OVER");

        MenuButton scenarios =
                new MenuButton("SCENARIOS");

        MenuItem solarSystem =
                new MenuItem("Solar System");

        MenuItem earthMoon =
                new MenuItem("Earth - Moon");

        MenuItem binaryStars =
                new MenuItem("Binary Stars");

        MenuItem threeBody =
                new MenuItem("Three-Body Chaos");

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
                        showAddBodyPanel()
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

        styleControlButton(addBody);
        styleControlButton(removeBody);
        styleControlButton(startOver);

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
                statusLabel.setText("PAUSED");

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
     * Creates the in-app custom-body editor.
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
                createEditorField(
                        "0"
                );

        addVxField =
                createEditorField(
                        "0"
                );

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
                        9,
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

        /*
         * Pause while editing so users do not lose the
         * body they are trying to position.
         */
        paused = true;
        statusLabel.setText("PAUSED • EDITING BODY");
    }

    private void hideAddBodyPanel() {

        rightContent
                .getChildren()
                .remove(addBodyPanel);

        addBodyErrorLabel.setText("");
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
                    || mass <= 0) {

                throw new IllegalArgumentException(
                        "Mass must be greater than zero."
                );
            }

            if (!Double.isFinite(radius)
                    || radius <= 0) {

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

            registerTrajectory(
                    body,
                    5000
            );

            refreshBodyList();

            selectBody(body);

            systemPanel.addEvent(
                    "Created body: "
                            + body.getName()
            );

            hideAddBodyPanel();

            paused = false;

            updateStatusLabel();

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

    private void loadScenario(
            String scenario) {

        currentScenario =
                scenario;

        simulation =
                new SimulationEngine();

        trajectories.clear();
        bodyColors.clear();

        nextCustomColorIndex = 0;

        selectedBody = null;

        sun = null;
        earth = null;
        moon = null;
        jupiter = null;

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

        paused = false;

        resetCamera();

        updateTimeLabel();

        if (systemPanel != null) {

            systemPanel.addEvent(
                    "Loaded scenario: "
                            + currentScenario
            );
        }
    }

    private void createSolarSystemScenario() {

        sun =
                createScenarioBody(
                        "Sun",
                        1.989e30,
                        6.9634e8,
                        0,
                        0,
                        0,
                        0,
                        "#FDB813"
                );

        earth =
                createScenarioBody(
                        "Earth",
                        5.972e24,
                        6.371e6,
                        AU,
                        0,
                        0,
                        29_780,
                        "#38BDF8"
                );

        moon =
                createScenarioBody(
                        "Moon",
                        7.342e22,
                        1.7374e6,
                        AU + MOON_DISTANCE,
                        0,
                        0,
                        30_802,
                        "#E5E7EB"
                );

        jupiter =
                createScenarioBody(
                        "Jupiter",
                        1.898e27,
                        6.9911e7,
                        5.204 * AU,
                        0,
                        0,
                        13_070,
                        "#FB923C"
                );
    }

    private void createEarthMoonScenario() {

        earth =
                createScenarioBody(
                        "Earth",
                        5.972e24,
                        6.371e6,
                        0,
                        0,
                        0,
                        -12.5,
                        "#38BDF8"
                );

        moon =
                createScenarioBody(
                        "Moon",
                        7.342e22,
                        1.7374e6,
                        MOON_DISTANCE,
                        0,
                        0,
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
                5e8,
                -separation / 2,
                0,
                0,
                -17_000,
                "#FBBF24"
        );

        createScenarioBody(
                "Star B",
                1.3e30,
                5e8,
                separation / 2,
                0,
                0,
                17_000,
                "#F97316"
        );
    }

    private void createThreeBodyScenario() {

        createScenarioBody(
                "Star Alpha",
                1e30,
                5e8,
                -8e10,
                0,
                0,
                -14_000,
                "#FBBF24"
        );

        createScenarioBody(
                "Star Beta",
                1e30,
                5e8,
                8e10,
                0,
                0,
                14_000,
                "#F97316"
        );

        createScenarioBody(
                "Wanderer",
                5e29,
                4e8,
                0,
                1.2e11,
                17_000,
                0,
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
                body,
                5000
        );

        return body;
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

    private void removeSelectedBody() {

        if (selectedBody == null) {
            return;
        }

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

        selectedBody = null;

        bodyInspector.setSelectedBody(
                null
        );

        refreshBodyList();

        systemPanel.addEvent(
                "Removed body: "
                        + name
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

                                processCollisions();

                                if (i % interval == 0) {
                                    recordTrajectories();
                                }
                            }
                        }

                        render();

                        updateTimeLabel();

                        bodyInspector.update();

                        systemPanel.update(
                                simulation.getBodies(),
                                simulation.getElapsedTime()
                        );
                    }
                };

        timer.start();
    }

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
                merged,
                5000
        );

        updateSpecialBodyReferences(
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

    private void updateSpecialBodyReferences(
            CelestialBody first,
            CelestialBody second,
            CelestialBody merged) {

        if (first == sun
                || second == sun) {

            sun = merged;
        }

        if (first == earth
                || second == earth) {

            earth = merged;
        }

        if (first == moon
                || second == moon) {

            moon = null;
        }

        if (first == jupiter
                || second == jupiter) {

            jupiter = merged;
        }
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

    private void refreshBodyList() {

        bodyListPanel.setBodies(
                simulation.getBodies()
        );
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

            if (delta == 0) {
                delta =
                        event.getDeltaX();
            }

            if (delta > 0) {

                changeZoom(
                        cameraZoom * 1.10
                );

            } else if (delta < 0) {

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
                                0.72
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

            if (distance < 20) {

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
                        20 / distance;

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
                width / 2
                        + cameraOffsetX
                        + position.getX()
                        / AU
                        * scale,

                height / 2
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

        return bodyColors.getOrDefault(
                body,
                Color.web("#A78BFA")
        );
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