package com.orbitfoundry;

import com.orbitfoundry.math.Vector2D;
import com.orbitfoundry.model.CelestialBody;
import com.orbitfoundry.persistence.SimulationPersistence;
import com.orbitfoundry.physics.CollisionEngine;
import com.orbitfoundry.simulation.SimulationEngine;
import com.orbitfoundry.ui.BodyInspector;
import com.orbitfoundry.ui.BodyListPanel;
import com.orbitfoundry.ui.SystemPanel;
import com.orbitfoundry.visualization.Trajectory;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class OrbitFoundryApp extends Application {

        private static final double WIDTH = 1400.0;
        private static final double HEIGHT = 850.0;
        private static final double AU = 1.495978707e11;
        private static final double MOON_DISTANCE = 3.844e8;

        private static final long TELEMETRY_INTERVAL_NS = 150_000_000L;
        private static final int TRAJECTORY_CAPACITY = 2500;
        private static final int STAR_COUNT = 320;

        private static final String[] CUSTOM_COLORS = {
                        "#A78BFA", "#22C55E", "#EC4899", "#EF4444",
                        "#14B8A6", "#EAB308", "#8B5CF6", "#F43F5E",
                        "#10B981", "#F59E0B", "#06B6D4", "#D946EF"
        };

        private SimulationEngine simulation = new SimulationEngine();

        private final Map<CelestialBody, Trajectory> trajectories = new HashMap<>();
        private final Map<CelestialBody, Color> bodyColors = new HashMap<>();
        private final List<BackgroundStar> backgroundStars = new ArrayList<>();

        private Stage primaryStage;
        private Canvas canvas;

        private BodyListPanel bodyListPanel;
        private BodyInspector bodyInspector;
        private SystemPanel systemPanel;

        private VBox rightContent;
        private ScrollPane rightScroll;
        private VBox addBodyPanel;
        private VBox settingsPanel;
        private VBox helpPanel;

        private Label timeLabel;
        private Label statusLabel;
        private Label zoomLabel;
        private Label scenarioLabel;
        private Label scenarioDescriptionLabel;
        private Label addBodyErrorLabel;
        private Label settingsErrorLabel;

        private MenuButton scenarioMenu;

        private Button speed1Button;
        private Button speed10Button;
        private Button speed100Button;
        private Button speed1000Button;
        private Button trailsButton;

        private TextField addNameField;
        private TextField addMassField;
        private TextField addRadiusField;
        private TextField addXField;
        private TextField addYField;
        private TextField addVxField;
        private TextField addVyField;

        private ComboBox<SimulationEngine.Integrator> integratorBox;
        private TextField timeStepField;
        private CheckBox collisionsCheckBox;
        private CheckBox settingsTrailsCheckBox;

        private CelestialBody selectedBody;
        private CelestialBody trackedBody;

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

        private String currentScenario = "Solar System";

        private double physicsTimeStep = 3600.0;
        private double cameraZoom = 1.0;
        private double cameraOffsetX;
        private double cameraOffsetY;

        private double dragStartX;
        private double dragStartY;
        private double dragStartOffsetX;
        private double dragStartOffsetY;

        private boolean cameraDragging;
        private boolean suppressNextClick;
        private boolean trackingFocus;
        private boolean paused;
        private boolean trailsVisible = true;
        private boolean collisionsEnabled = true;

        private int speedMultiplier = 10;
        private int nextCustomColorIndex;
        private long lastTelemetryUpdate;

        @Override
        public void start(Stage stage) {
                primaryStage = stage;

                generateStarfield();

                canvas = new Canvas();

                StackPane simulationPane = new StackPane(canvas);
                simulationPane.setMinSize(0, 0);
                simulationPane.setStyle("-fx-background-color: #030711;");

                bodyListPanel = new BodyListPanel();
                bodyInspector = new BodyInspector();
                systemPanel = new SystemPanel();

                addBodyPanel = createAddBodyPanel();
                settingsPanel = createSettingsPanel();
                helpPanel = createHelpPanel();

                rightContent = new VBox(bodyInspector, systemPanel);
                rightContent.setFillWidth(true);

                rightScroll = new ScrollPane(rightContent);
                rightScroll.setFitToWidth(true);
                rightScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
                rightScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
                rightScroll.setPrefWidth(285);
                rightScroll.setMinWidth(225);
                rightScroll.setMaxWidth(330);
                rightScroll.setStyle(
                                "-fx-background: #0B1120;" +
                                                "-fx-background-color: #0B1120;" +
                                                "-fx-border-color: #1E293B;" +
                                                "-fx-border-width: 0 0 0 1;");

                BorderPane root = new BorderPane();
                root.setTop(createTopArea());
                root.setLeft(bodyListPanel);
                root.setCenter(simulationPane);
                root.setRight(rightScroll);
                root.setBottom(createBottomBar());
                root.setStyle("-fx-background-color: #030711;");

                Scene scene = new Scene(root, WIDTH, HEIGHT);

                stage.setTitle("OrbitFoundry");
                stage.setScene(scene);
                stage.setMinWidth(1000);
                stage.setMinHeight(650);

                bodyListPanel.setOnBodySelected(this::selectBody);

                loadScenario(currentScenario);

                stage.show();

                canvas.widthProperty().bind(simulationPane.widthProperty());
                canvas.heightProperty().bind(simulationPane.heightProperty());

                configureCanvasInteraction();

                Platform.runLater(this::fitSystem);

                startSimulation();
        }

        private VBox createTopArea() {
                HBox toolbar = createTopBar();

                scenarioDescriptionLabel = new Label();
                scenarioDescriptionLabel.setWrapText(true);
                scenarioDescriptionLabel.setMaxWidth(Double.MAX_VALUE);
                scenarioDescriptionLabel.setPadding(new Insets(6, 16, 7, 16));
                scenarioDescriptionLabel.setStyle(
                                "-fx-background-color: #070C16;" +
                                                "-fx-text-fill: #64748B;" +
                                                "-fx-font-size: 10px;" +
                                                "-fx-border-color: #172033;" +
                                                "-fx-border-width: 0 0 1 0;");

                updateScenarioDescription();

                return new VBox(toolbar, scenarioDescriptionLabel);
        }

        private HBox createTopBar() {
                Label title = new Label("ORBITFOUNDRY");
                title.setStyle(
                                "-fx-text-fill: #F8FAFC;" +
                                                "-fx-font-size: 15px;" +
                                                "-fx-font-weight: bold;");

                scenarioLabel = new Label();
                scenarioLabel.setStyle(
                                "-fx-text-fill: #64748B;" +
                                                "-fx-font-size: 10px;" +
                                                "-fx-font-weight: bold;");

                Button fitSystem = new Button("FIT SYSTEM");
                Button save = new Button("SAVE");
                Button load = new Button("LOAD");
                Button settings = new Button("SETTINGS");
                Button help = new Button("?");
                Button addBody = new Button("+ ADD BODY");
                Button remove = new Button("REMOVE");
                Button startOver = new Button("START OVER");

                scenarioMenu = new MenuButton("SOLAR SYSTEM");

                MenuItem solarSystem = new MenuItem("Solar System");
                MenuItem earthMoon = new MenuItem("Earth - Moon");
                MenuItem binaryStars = new MenuItem("Binary Stars");
                MenuItem threeBody = new MenuItem("Three-Body Chaos");

                scenarioMenu.getItems().addAll(
                                solarSystem,
                                earthMoon,
                                binaryStars,
                                threeBody);

                solarSystem.setOnAction(event -> loadScenarioAndFit("Solar System"));
                earthMoon.setOnAction(event -> loadScenarioAndFit("Earth - Moon"));
                binaryStars.setOnAction(event -> loadScenarioAndFit("Binary Stars"));
                threeBody.setOnAction(event -> loadScenarioAndFit("Three-Body Chaos"));

                fitSystem.setOnAction(event -> fitSystem());
                save.setOnAction(event -> saveSimulation());
                load.setOnAction(event -> loadSimulation());
                settings.setOnAction(event -> showSettingsPanel());
                help.setOnAction(event -> showHelpPanel());
                addBody.setOnAction(event -> showAddBodyPanel());
                remove.setOnAction(event -> removeSelectedBody());
                startOver.setOnAction(event -> loadScenarioAndFit(currentScenario));

                setTooltip(
                                fitSystem,
                                "Fit every body in the current simulation inside the viewport.");

                setTooltip(
                                save,
                                "Save the current simulation as an OrbitFoundry .orbit project.");

                setTooltip(
                                load,
                                "Restore a previously saved OrbitFoundry simulation.");

                setTooltip(
                                settings,
                                "Configure the integrator, timestep, collisions and trails.");

                setTooltip(
                                help,
                                "Learn how to explore and experiment with OrbitFoundry.");

                setTooltip(
                                addBody,
                                "Create your own celestial body with custom physical properties.");

                setTooltip(
                                remove,
                                "Remove the currently selected body from the simulation.");

                setTooltip(
                                startOver,
                                "Restart the current built-in scenario from its initial conditions.");

                styleControlButton(fitSystem);
                styleControlButton(save);
                styleControlButton(load);
                styleControlButton(settings);
                styleControlButton(help);
                styleControlButton(addBody);
                styleControlButton(remove);
                styleControlButton(startOver);

                help.setMinWidth(32);

                scenarioMenu.setStyle(
                                "-fx-background-color: #111827;" +
                                                "-fx-text-fill: #CBD5E1;" +
                                                "-fx-border-color: #334155;" +
                                                "-fx-border-radius: 4;" +
                                                "-fx-background-radius: 4;" +
                                                "-fx-font-size: 11px;" +
                                                "-fx-font-weight: bold;");

                Region spacer = new Region();
                HBox.setHgrow(spacer, Priority.ALWAYS);

                HBox top = new HBox(
                                8,
                                title,
                                scenarioLabel,
                                spacer,
                                fitSystem,
                                scenarioMenu,
                                save,
                                load,
                                settings,
                                help,
                                addBody,
                                remove,
                                startOver);

                top.setAlignment(Pos.CENTER_LEFT);
                top.setPadding(new Insets(10, 16, 10, 16));
                top.setStyle(
                                "-fx-background-color: #080D18;" +
                                                "-fx-border-color: #1E293B;" +
                                                "-fx-border-width: 0 0 1 0;");

                return top;
        }

        private HBox createBottomBar() {
                Button playPause = new Button("PAUSE");
                Button resetView = new Button("RESET VIEW");
                Button focus = new Button("FOCUS");
                Button zoomOut = new Button("-");
                Button zoomIn = new Button("+");

                trailsButton = new Button("TRAILS ON");

                speed1Button = new Button("1x");
                speed10Button = new Button("10x");
                speed100Button = new Button("100x");
                speed1000Button = new Button("1000x");

                timeLabel = new Label("DAY 0.0");
                statusLabel = new Label("● RUNNING");
                zoomLabel = new Label("ZOOM 100%");

                playPause.setOnAction(event -> {
                        paused = !paused;

                        if (paused) {
                                playPause.setText("PLAY");
                                statusLabel.setText("● PAUSED");
                                statusLabel.setStyle(statusStyle("#FBBF24"));
                        } else {
                                playPause.setText("PAUSE");
                                updateStatusLabel();
                        }
                });

                resetView.setOnAction(event -> resetCamera());
                focus.setOnAction(event -> focusSelectedBody());

                zoomOut.setOnAction(event -> {
                        stopTracking();
                        changeZoom(cameraZoom / 1.25);
                });

                zoomIn.setOnAction(event -> {
                        stopTracking();
                        changeZoom(cameraZoom * 1.25);
                });

                trailsButton.setOnAction(event -> {
                        trailsVisible = !trailsVisible;
                        trailsButton.setText(trailsVisible ? "TRAILS ON" : "TRAILS OFF");
                        updateTrailsButtonStyle();
                });

                speed1Button.setOnAction(event -> setSimulationSpeed(1));
                speed10Button.setOnAction(event -> setSimulationSpeed(10));
                speed100Button.setOnAction(event -> setSimulationSpeed(100));
                speed1000Button.setOnAction(event -> setSimulationSpeed(1000));

                setTooltip(playPause, "Pause or resume the physics simulation.");
                setTooltip(resetView, "Return the camera to its default position and zoom.");
                setTooltip(focus, "Track the selected body as it moves through the simulation.");
                setTooltip(zoomOut, "Zoom the simulation camera out.");
                setTooltip(zoomIn, "Zoom the simulation camera in.");
                setTooltip(trailsButton, "Show or hide historical orbital trajectories.");
                setTooltip(speed1Button, "Run one physics step per rendered frame.");
                setTooltip(speed10Button, "Run ten physics steps per rendered frame.");
                setTooltip(speed100Button, "Accelerate the simulation to 100x.");
                setTooltip(
                                speed1000Button,
                                "Very high simulation speed. This performs substantial physics computation.");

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

                Label camera = new Label("CAMERA");
                Label speed = new Label("SPEED");
                Label integrator = new Label();

                styleSmallLabel(camera);
                styleSmallLabel(speed);

                integrator.textProperty().bind(
                                new javafx.beans.binding.StringBinding() {
                                        {
                                                bind(timeLabel.textProperty());
                                        }

                                        @Override
                                        protected String computeValue() {
                                                return simulation.getIntegrator().getDisplayName().toUpperCase();
                                        }
                                });

                integrator.setStyle(
                                "-fx-text-fill: #A78BFA;" +
                                                "-fx-font-size: 9px;" +
                                                "-fx-font-weight: bold;" +
                                                "-fx-padding: 4 8;" +
                                                "-fx-background-color: #17152B;" +
                                                "-fx-background-radius: 10;");

                Tooltip integratorTooltip = new Tooltip(
                                "The integrator is the numerical method used to calculate motion over time.\n\n" +
                                                "Semi-Implicit Euler is fast and simple.\n" +
                                                "Velocity Verlet usually provides better long-term energy stability.\n\n"
                                                +
                                                "You can change it in SETTINGS.");

                integratorTooltip.setShowDelay(javafx.util.Duration.millis(350));
                integrator.setTooltip(integratorTooltip);

                timeLabel.setStyle(
                                "-fx-text-fill: #E2E8F0;" +
                                                "-fx-font-size: 11px;" +
                                                "-fx-font-weight: bold;");

                statusLabel.setStyle(statusStyle("#22C55E"));

                zoomLabel.setStyle(
                                "-fx-text-fill: #94A3B8;" +
                                                "-fx-font-size: 10px;" +
                                                "-fx-font-weight: bold;");

                HBox bottom = new HBox(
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
                                integrator,
                                timeLabel);

                bottom.setAlignment(Pos.CENTER_LEFT);
                bottom.setPadding(new Insets(10, 16, 10, 16));
                bottom.setStyle(
                                "-fx-background-color: #0B1120;" +
                                                "-fx-border-color: #1E293B;" +
                                                "-fx-border-width: 1 0 0 0;");

                return bottom;
        }

        private String statusStyle(String color) {
                return "-fx-text-fill: " + color + ";" +
                                "-fx-font-size: 10px;" +
                                "-fx-font-weight: bold;" +
                                "-fx-padding: 4 8;" +
                                "-fx-background-color: #101827;" +
                                "-fx-background-radius: 10;";
        }

        private void generateStarfield() {
                backgroundStars.clear();

                Random random = new Random(42);

                for (int i = 0; i < STAR_COUNT; i++) {
                        backgroundStars.add(
                                        new BackgroundStar(
                                                        random.nextDouble(),
                                                        random.nextDouble(),
                                                        0.45 + random.nextDouble() * 1.15,
                                                        0.14 + random.nextDouble() * 0.36));
                }
        }

        private void drawStarfield(GraphicsContext graphics, double width, double height) {
    for (int i = 0; i < backgroundStars.size(); i++) {
        BackgroundStar star = backgroundStars.get(i);

        double brightness = star.opacity;

        // A few brighter stars add depth without making
        // the background distracting.
        if (i % 19 == 0) {
            graphics.setFill(Color.color(0.80, 0.88, 1.0, Math.min(0.70, brightness + 0.28)));

            double glowSize = star.size * 2.8;
            graphics.fillOval(
                    star.x * width - glowSize / 2.0,
                    star.y * height - glowSize / 2.0,
                    glowSize,
                    glowSize
            );
        }

        graphics.setFill(Color.color(0.82, 0.87, 0.95, Math.min(0.60, brightness + 0.12)));

        graphics.fillOval(
                star.x * width,
                star.y * height,
                star.size,
                star.size
        );
    }
}
        private void loadScenarioAndFit(String scenario) {
                loadScenario(scenario);
                Platform.runLater(this::fitSystem);
        }

        private void loadScenario(String scenario) {
                currentScenario = scenario;

                simulation = new SimulationEngine();
                simulation.setIntegrator(
                                SimulationEngine.Integrator.SEMI_IMPLICIT_EULER);

                physicsTimeStep = 3600.0;
                collisionsEnabled = true;
                trailsVisible = true;

                trajectories.clear();
                bodyColors.clear();

                nextCustomColorIndex = 0;
                selectedBody = null;

                stopTracking();
                clearPlanetReferences();
                hideAllPanels();

                if (systemPanel != null) {
                        systemPanel.clearEvents();
                        systemPanel.resetEnergyReference();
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
                bodyInspector.setSelectedBody(null);

                scenarioLabel.setText(
                                "SCENARIO • " + currentScenario.toUpperCase());

                scenarioMenu.setText(
                                currentScenario.toUpperCase());

                updateScenarioDescription();

                paused = false;

                resetCamera();
                updateTimeLabel();
                updateTelemetryImmediately();

                if (systemPanel != null) {
                        systemPanel.addEvent(
                                        "Loaded scenario: " + currentScenario);
                }

                updateTrailsButtonFromState();
        }

        private void updateScenarioDescription() {
                if (scenarioDescriptionLabel == null) {
                        return;
                }

                String description;

                switch (currentScenario) {
                        case "Earth - Moon":
                                description = "EARTH–MOON LAB  •  Explore the gravitational relationship between Earth and its natural satellite.";
                                break;

                        case "Binary Stars":
                                description = "BINARY STAR LAB  •  Observe two massive stars orbiting their shared center of mass.";
                                break;

                        case "Three-Body Chaos":
                                description = "CHAOS LAB  •  Explore how three massive bodies create complex and highly sensitive gravitational motion.";
                                break;

                        case "Loaded Project":
                                description = "CUSTOM LAB  •  Continue exploring a simulation restored from an OrbitFoundry project file.";
                                break;

                        case "Solar System":
                        default:
                                description = "SOLAR SYSTEM LAB  •  Explore the major planets using approximate real masses, orbital distances and velocities.";
                                break;
                }

                scenarioDescriptionLabel.setText(description);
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

        private void createSolarSystemScenario() {
                sun = createScenarioBody(
                                "Sun", 1.9885e30, 6.9634e8,
                                0, 0, 0, 0, "#FDB813");

                mercury = createScenarioBody(
                                "Mercury", 3.3011e23, 2.4397e6,
                                0.3871 * AU, 0, 0, 47_360, "#9CA3AF");

                venus = createScenarioBody(
                                "Venus", 4.8675e24, 6.0518e6,
                                0.7233 * AU, 0, 0, 35_020, "#F4D06F");

                earth = createScenarioBody(
                                "Earth", 5.97237e24, 6.371e6,
                                AU, 0, 0, 29_780, "#38BDF8");

                moon = createScenarioBody(
                                "Moon", 7.342e22, 1.7374e6,
                                AU + MOON_DISTANCE, 0, 0, 30_802, "#E5E7EB");

                mars = createScenarioBody(
                                "Mars", 6.4171e23, 3.3895e6,
                                1.5237 * AU, 0, 0, 24_070, "#EF6C45");

                jupiter = createScenarioBody(
                                "Jupiter", 1.8982e27, 6.9911e7,
                                5.2028 * AU, 0, 0, 13_070, "#FB923C");

                saturn = createScenarioBody(
                                "Saturn", 5.6834e26, 5.8232e7,
                                9.5388 * AU, 0, 0, 9_680, "#E9C46A");

                uranus = createScenarioBody(
                                "Uranus", 8.6810e25, 2.5362e7,
                                19.1914 * AU, 0, 0, 6_800, "#67E8F9");

                neptune = createScenarioBody(
                                "Neptune", 1.02413e26, 2.4622e7,
                                30.0611 * AU, 0, 0, 5_430, "#3B82F6");
        }

        private void createEarthMoonScenario() {
                earth = createScenarioBody(
                                "Earth", 5.97237e24, 6.371e6,
                                0, 0, 0, -12.5, "#38BDF8");

                moon = createScenarioBody(
                                "Moon", 7.342e22, 1.7374e6,
                                MOON_DISTANCE, 0, 0, 1_009.5, "#E5E7EB");
        }

        private void createBinaryStarScenario() {
                double separation = 1.5e11;

                createScenarioBody(
                                "Star A", 1.3e30, 5e8,
                                -separation / 2, 0, 0, -17_000, "#FBBF24");

                createScenarioBody(
                                "Star B", 1.3e30, 5e8,
                                separation / 2, 0, 0, 17_000, "#F97316");
        }

        private void createThreeBodyScenario() {
                createScenarioBody(
                                "Star Alpha", 1e30, 5e8,
                                -8e10, 0, 0, -14_000, "#FBBF24");

                createScenarioBody(
                                "Star Beta", 1e30, 5e8,
                                8e10, 0, 0, 14_000, "#F97316");

                createScenarioBody(
                                "Wanderer", 5e29, 4e8,
                                0, 1.2e11, 17_000, 0, "#A78BFA");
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

                CelestialBody body = new CelestialBody(
                                name,
                                mass,
                                radius,
                                new Vector2D(x, y),
                                new Vector2D(vx, vy));

                simulation.addBody(body);
                bodyColors.put(body, Color.web(color));
                registerTrajectory(body);

                return body;
        }

        private void startSimulation() {
                AnimationTimer timer = new AnimationTimer() {

                        @Override
                        public void handle(long now) {
                                if (!paused) {
                                        int trajectoryInterval = getTrajectorySampleInterval();

                                        int collisionInterval = getCollisionCheckInterval();

                                        for (int i = 0; i < speedMultiplier; i++) {
                                                simulation.step(physicsTimeStep);

                                                if (collisionsEnabled
                                                                && i % collisionInterval == 0) {
                                                        processCollisions();
                                                }

                                                if (i % trajectoryInterval == 0) {
                                                        recordTrajectories();
                                                }
                                        }
                                }

                                updateTrackingCamera();
                                render();

                                if (now - lastTelemetryUpdate >= TELEMETRY_INTERVAL_NS) {

                                        updateTimeLabel();
                                        bodyInspector.update();

                                        systemPanel.update(
                                                        simulation.getBodies(),
                                                        simulation.getElapsedTime());

                                        lastTelemetryUpdate = now;
                                }
                        }
                };

                timer.start();
        }

        private int getTrajectorySampleInterval() {
                if (speedMultiplier >= 1000)
                        return 40;
                if (speedMultiplier >= 100)
                        return 8;
                if (speedMultiplier >= 10)
                        return 2;
                return 1;
        }

        private int getCollisionCheckInterval() {
                if (speedMultiplier >= 1000)
                        return 10;
                if (speedMultiplier >= 100)
                        return 4;
                return 1;
        }

        private void registerTrajectory(CelestialBody body) {
                Trajectory trajectory = new Trajectory(TRAJECTORY_CAPACITY);

                trajectory.addPoint(
                                body.getPosition());

                trajectories.put(
                                body,
                                trajectory);
        }

        private void recordTrajectories() {
                for (Map.Entry<CelestialBody, Trajectory> entry : trajectories.entrySet()) {

                        entry.getValue().addPoint(
                                        entry.getKey().getPosition());
                }
        }

        private void processCollisions() {
                List<CelestialBody> bodies = new ArrayList<>(simulation.getBodies());

                for (int i = 0; i < bodies.size(); i++) {
                        for (int j = i + 1; j < bodies.size(); j++) {
                                CelestialBody first = bodies.get(i);
                                CelestialBody second = bodies.get(j);

                                if (!simulation.getBodies().contains(first)
                                                || !simulation.getBodies().contains(second)) {
                                        continue;
                                }

                                if (CollisionEngine.areColliding(first, second)) {
                                        mergeCollision(first, second);
                                        return;
                                }
                        }
                }
        }

        private void mergeCollision(
                        CelestialBody first,
                        CelestialBody second) {

                String mergedName = first.getName() + "+" + second.getName();

                CelestialBody merged = CollisionEngine.merge(
                                first,
                                second,
                                mergedName);

                Color mergedColor = chooseMergedColor(first, second);

                boolean selectionAffected = selectedBody == first
                                || selectedBody == second;

                boolean trackingAffected = trackedBody == first
                                || trackedBody == second;

                simulation.removeBody(first);
                simulation.removeBody(second);

                trajectories.remove(first);
                trajectories.remove(second);

                bodyColors.remove(first);
                bodyColors.remove(second);

                simulation.addBody(merged);
                bodyColors.put(merged, mergedColor);

                registerTrajectory(merged);

                updatePlanetReferencesAfterCollision(
                                first,
                                second,
                                merged);

                refreshBodyList();

                if (selectionAffected) {
                        selectBody(merged);
                }

                if (trackingAffected) {
                        trackedBody = merged;
                        trackingFocus = true;
                }

                systemPanel.addEvent(
                                "Collision: "
                                                + first.getName()
                                                + " + "
                                                + second.getName()
                                                + " → "
                                                + merged.getName());

                systemPanel.resetEnergyReference();
        }

        private Color chooseMergedColor(
                        CelestialBody first,
                        CelestialBody second) {

                CelestialBody dominant = first.getMass() >= second.getMass()
                                ? first
                                : second;

                return bodyColors.getOrDefault(
                                dominant,
                                Color.web("#A78BFA"));
        }

        private void updatePlanetReferencesAfterCollision(
                        CelestialBody first,
                        CelestialBody second,
                        CelestialBody merged) {

                if (first == sun || second == sun)
                        sun = merged;
                if (first == mercury || second == mercury)
                        mercury = merged;
                if (first == venus || second == venus)
                        venus = merged;
                if (first == earth || second == earth)
                        earth = merged;
                if (first == moon || second == moon)
                        moon = null;
                if (first == mars || second == mars)
                        mars = merged;
                if (first == jupiter || second == jupiter)
                        jupiter = merged;
                if (first == saturn || second == saturn)
                        saturn = merged;
                if (first == uranus || second == uranus)
                        uranus = merged;
                if (first == neptune || second == neptune)
                        neptune = merged;
        }

        private void fitSystem() {
                stopTracking();

                List<CelestialBody> bodies = simulation.getBodies();

                if (bodies.isEmpty()
                                || canvas.getWidth() <= 0
                                || canvas.getHeight() <= 0) {
                        return;
                }

                double minX = Double.POSITIVE_INFINITY;
                double maxX = Double.NEGATIVE_INFINITY;
                double minY = Double.POSITIVE_INFINITY;
                double maxY = Double.NEGATIVE_INFINITY;

                for (CelestialBody body : bodies) {
                        double x = body.getPosition().getX();
                        double y = body.getPosition().getY();

                        minX = Math.min(minX, x);
                        maxX = Math.max(maxX, x);
                        minY = Math.min(minY, y);
                        maxY = Math.max(maxY, y);
                }

                double physicalWidth = Math.max(maxX - minX, 0.1 * AU);

                double physicalHeight = Math.max(maxY - minY, 0.1 * AU);

                double centerX = (minX + maxX) / 2.0;
                double centerY = (minY + maxY) / 2.0;

                double availableWidth = Math.max(100, canvas.getWidth() * 0.78);

                double availableHeight = Math.max(100, canvas.getHeight() * 0.78);

                double pixelsPerMeter = Math.min(
                                availableWidth / physicalWidth,
                                availableHeight / physicalHeight);

                double basePixelsPerAU = Math.min(
                                canvas.getWidth(),
                                canvas.getHeight()) * 0.38;

                cameraZoom = (pixelsPerMeter * AU)
                                / basePixelsPerAU;

                cameraZoom = Math.max(
                                0.01,
                                Math.min(cameraZoom, 100.0));

                double scale = getPixelsPerAU();

                cameraOffsetX = -(centerX / AU) * scale;

                cameraOffsetY = -(centerY / AU) * scale;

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

                trackedBody = selectedBody;
                trackingFocus = true;

                updateTrackingCamera();
                updateZoomLabel();

                systemPanel.addEvent(
                                "Camera tracking: "
                                                + selectedBody.getName());
        }

        private void updateTrackingCamera() {
                if (!trackingFocus || trackedBody == null) {
                        return;
                }

                if (!simulation.getBodies().contains(trackedBody)) {
                        stopTracking();
                        return;
                }

                double scale = getPixelsPerAU();

                cameraOffsetX = -trackedBody.getPosition().getX()
                                / AU
                                * scale;

                cameraOffsetY = -trackedBody.getPosition().getY()
                                / AU
                                * scale;
        }

        private void stopTracking() {
                trackingFocus = false;
                trackedBody = null;
        }

        private void resetCamera() {
                stopTracking();

                cameraZoom = 1.0;
                cameraOffsetX = 0.0;
                cameraOffsetY = 0.0;

                updateZoomLabel();
        }

        private void changeZoom(double requested) {
                cameraZoom = Math.max(
                                0.01,
                                Math.min(requested, 100.0));

                updateZoomLabel();
        }

        private double getPixelsPerAU() {
                double dimension = Math.min(
                                canvas.getWidth(),
                                canvas.getHeight());

                return dimension * 0.38 * cameraZoom;
        }

        private void configureCanvasInteraction() {
                canvas.setOnMouseClicked(event -> {
                        if (suppressNextClick) {
                                suppressNextClick = false;
                                return;
                        }

                        CelestialBody body = findBodyAtScreenPosition(
                                        event.getX(),
                                        event.getY());

                        if (body != null) {
                                selectBody(body);
                        }
                });

                canvas.setOnScroll(event -> {
                        stopTracking();

                        double delta = event.getDeltaY();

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

                canvas.setOnMousePressed(event -> {
                        stopTracking();

                        dragStartX = event.getX();
                        dragStartY = event.getY();

                        dragStartOffsetX = cameraOffsetX;
                        dragStartOffsetY = cameraOffsetY;

                        cameraDragging = false;
                });

                canvas.setOnMouseDragged(event -> {
                        double dx = event.getX() - dragStartX;

                        double dy = event.getY() - dragStartY;

                        if (Math.abs(dx) > 3.0
                                        || Math.abs(dy) > 3.0) {
                                cameraDragging = true;
                        }

                        if (cameraDragging) {
                                cameraOffsetX = dragStartOffsetX + dx;

                                cameraOffsetY = dragStartOffsetY + dy;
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
                GraphicsContext graphics = canvas.getGraphicsContext2D();

                double width = canvas.getWidth();
                double height = canvas.getHeight();

                graphics.setFill(
                                Color.web("#030711"));

                graphics.fillRect(
                                0,
                                0,
                                width,
                                height);

                drawStarfield(
                                graphics,
                                width,
                                height);

                if (trailsVisible) {
                        for (Map.Entry<CelestialBody, Trajectory> entry : trajectories.entrySet()) {

                                drawTrajectory(
                                                graphics,
                                                entry.getKey(),
                                                entry.getValue(),
                                                width,
                                                height);
                        }
                }

                drawSelectionGuide(
                                graphics,
                                width,
                                height);

                for (CelestialBody body : simulation.getBodies()) {
                        drawBody(
                                        graphics,
                                        body,
                                        width,
                                        height);
                }

                drawScaleBar(
                                graphics,
                                width,
                                height);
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
                                                                0.68));

                graphics.setLineWidth(0.9);
                graphics.beginPath();

                boolean first = true;

                for (Vector2D position : trajectory.getPoints()) {
                        ScreenPoint point = toScreen(
                                        position,
                                        width,
                                        height);

                        if (first) {
                                graphics.moveTo(point.x, point.y);
                                first = false;
                        } else {
                                graphics.lineTo(point.x, point.y);
                        }
                }

                graphics.stroke();
        }

        private void drawSelectionGuide(
                        GraphicsContext graphics,
                        double width,
                        double height) {

                if (selectedBody == null
                                || simulation.getBodies().isEmpty()) {
                        return;
                }

                CelestialBody origin = sun != null
                                && simulation.getBodies().contains(sun)
                                                ? sun
                                                : simulation.getBodies().get(0);

                if (selectedBody == origin) {
                        return;
                }

                ScreenPoint start = getBodyScreenPoint(
                                origin,
                                width,
                                height);

                ScreenPoint end = getBodyScreenPoint(
                                selectedBody,
                                width,
                                height);

                graphics.setStroke(
                                Color.web("#475569"));

                graphics.setLineWidth(0.7);
                graphics.setLineDashes(5, 5);

                graphics.strokeLine(
                                start.x,
                                start.y,
                                end.x,
                                end.y);

                graphics.setLineDashes();
        }

        private void drawBody(GraphicsContext graphics, CelestialBody body, double width, double height) {
                ScreenPoint point = getBodyScreenPoint(body, width, height);
                double radius = getVisualRadius(body);

                if (body == sun) {
                        drawSunGlow(graphics, point, radius);
                }

                if (body == saturn) {
                        drawSaturnRings(graphics, point, radius);
                }

                if (body == selectedBody) {
                        drawSelectionHalo(graphics, point, radius);
                }

                drawPlanetSphere(graphics, body, point, radius);

                if (body == saturn) {
                        drawSaturnFrontRing(graphics, point, radius);
                }

                if (cameraZoom >= 0.18 || body == selectedBody || body == sun) {
                        graphics.setFill(Color.web("#CBD5E1"));

                        double labelX = point.x + radius + 6.0;
                        double labelY = body == moon
                                        ? point.y + radius + 12.0
                                        : point.y - radius;

                        graphics.fillText(body.getName(), labelX, labelY);
                }
        }

        private void drawPlanetSphere(GraphicsContext graphics, CelestialBody body, ScreenPoint point, double radius) {
                Color base = getBodyColor(body);

                // Main planet color.
                graphics.setFill(base);
                graphics.fillOval(
                                point.x - radius,
                                point.y - radius,
                                radius * 2.0,
                                radius * 2.0);

                // Shadow on the lower-right side.
                graphics.setFill(Color.color(
                                0.0,
                                0.0,
                                0.0,
                                body == sun ? 0.08 : 0.28));

                graphics.fillOval(
                                point.x - radius * 0.05,
                                point.y - radius * 0.02,
                                radius * 1.05,
                                radius * 1.10);

                // Highlight from the upper-left.
                graphics.setFill(Color.color(
                                1.0,
                                1.0,
                                1.0,
                                body == sun ? 0.38 : 0.28));

                graphics.fillOval(
                                point.x - radius * 0.60,
                                point.y - radius * 0.60,
                                radius * 0.62,
                                radius * 0.62);

                if (body == earth) {
                        drawEarthDetails(graphics, point, radius);
                } else if (body == jupiter) {
                        drawJupiterDetails(graphics, point, radius);
                } else if (body == saturn) {
                        drawSaturnDetails(graphics, point, radius);
                } else if (body == mars) {
                        drawMarsDetails(graphics, point, radius);
                } else if (body == uranus || body == neptune) {
                        drawIceGiantDetails(graphics, point, radius);
                }
        }

        private void drawEarthDetails(GraphicsContext graphics, ScreenPoint point, double radius) {
                // Stylized land.
                graphics.setFill(Color.color(0.18, 0.70, 0.42, 0.90));

                graphics.fillOval(
                                point.x - radius * 0.45,
                                point.y - radius * 0.15,
                                radius * 0.55,
                                radius * 0.32);

                graphics.fillOval(
                                point.x + radius * 0.05,
                                point.y + radius * 0.18,
                                radius * 0.35,
                                radius * 0.25);

                // Small polar/cloud highlight.
                graphics.setFill(Color.color(1.0, 1.0, 1.0, 0.45));

                graphics.fillOval(
                                point.x - radius * 0.48,
                                point.y - radius * 0.72,
                                radius * 0.65,
                                radius * 0.18);
        }

        private void drawJupiterDetails(GraphicsContext graphics, ScreenPoint point, double radius) {
                graphics.setStroke(Color.color(0.45, 0.20, 0.08, 0.55));
                graphics.setLineWidth(Math.max(0.7, radius * 0.11));

                graphics.strokeLine(
                                point.x - radius * 0.78,
                                point.y - radius * 0.28,
                                point.x + radius * 0.78,
                                point.y - radius * 0.28);

                graphics.strokeLine(
                                point.x - radius * 0.85,
                                point.y + radius * 0.12,
                                point.x + radius * 0.85,
                                point.y + radius * 0.12);

                graphics.strokeLine(
                                point.x - radius * 0.72,
                                point.y + radius * 0.42,
                                point.x + radius * 0.72,
                                point.y + radius * 0.42);

                // Stylized Great Red Spot.
                graphics.setFill(Color.color(0.72, 0.18, 0.10, 0.80));

                graphics.fillOval(
                                point.x + radius * 0.18,
                                point.y + radius * 0.18,
                                radius * 0.45,
                                radius * 0.23);
        }

        private void drawSaturnDetails(GraphicsContext graphics, ScreenPoint point, double radius) {
                graphics.setStroke(Color.color(0.52, 0.38, 0.14, 0.48));
                graphics.setLineWidth(0.8);

                graphics.strokeLine(
                                point.x - radius * 0.70,
                                point.y - radius * 0.18,
                                point.x + radius * 0.70,
                                point.y - radius * 0.18);

                graphics.strokeLine(
                                point.x - radius * 0.75,
                                point.y + radius * 0.18,
                                point.x + radius * 0.75,
                                point.y + radius * 0.18);
        }

        private void drawSaturnFrontRing(GraphicsContext graphics, ScreenPoint point, double radius) {
                graphics.setStroke(Color.color(0.95, 0.82, 0.50, 0.88));
                graphics.setLineWidth(1.3);

                graphics.strokeArc(
                                point.x - radius * 2.1,
                                point.y - radius * 0.80,
                                radius * 4.2,
                                radius * 1.60,
                                180,
                                180,
                                javafx.scene.shape.ArcType.OPEN);
        }

        private void drawMarsDetails(GraphicsContext graphics, ScreenPoint point, double radius) {
                graphics.setFill(Color.color(0.42, 0.12, 0.06, 0.60));

                graphics.fillOval(
                                point.x - radius * 0.38,
                                point.y - radius * 0.12,
                                radius * 0.32,
                                radius * 0.23);

                graphics.fillOval(
                                point.x + radius * 0.12,
                                point.y + radius * 0.22,
                                radius * 0.24,
                                radius * 0.18);
        }

        private void drawIceGiantDetails(GraphicsContext graphics, ScreenPoint point, double radius) {
                graphics.setStroke(Color.color(1.0, 1.0, 1.0, 0.20));
                graphics.setLineWidth(0.7);

                graphics.strokeLine(
                                point.x - radius * 0.70,
                                point.y,
                                point.x + radius * 0.70,
                                point.y);
        }

        private void drawSunGlow(
                        GraphicsContext graphics,
                        ScreenPoint point,
                        double radius) {

                graphics.setFill(
                                Color.color(
                                                1.0,
                                                0.65,
                                                0.05,
                                                0.07));

                graphics.fillOval(
                                point.x - radius * 2.4,
                                point.y - radius * 2.4,
                                radius * 4.8,
                                radius * 4.8);

                graphics.setFill(
                                Color.color(
                                                1.0,
                                                0.72,
                                                0.10,
                                                0.12));

                graphics.fillOval(
                                point.x - radius * 1.65,
                                point.y - radius * 1.65,
                                radius * 3.3,
                                radius * 3.3);
        }

        private void drawSaturnRings(
                        GraphicsContext graphics,
                        ScreenPoint point,
                        double radius) {

                graphics.setStroke(
                                Color.color(
                                                0.91,
                                                0.78,
                                                0.45,
                                                0.65));

                graphics.setLineWidth(1.4);

                graphics.strokeOval(
                                point.x - radius * 1.8,
                                point.y - radius * 0.65,
                                radius * 3.6,
                                radius * 1.3);

                graphics.setStroke(
                                Color.color(
                                                0.91,
                                                0.78,
                                                0.45,
                                                0.28));

                graphics.setLineWidth(1.0);

                graphics.strokeOval(
                                point.x - radius * 2.1,
                                point.y - radius * 0.8,
                                radius * 4.2,
                                radius * 1.6);
        }

        private void drawSelectionHalo(
                        GraphicsContext graphics,
                        ScreenPoint point,
                        double radius) {

                double outer = radius + 10.0;

                graphics.setStroke(
                                Color.color(
                                                0.98,
                                                0.80,
                                                0.08,
                                                0.22));

                graphics.setLineWidth(5.0);

                graphics.strokeOval(
                                point.x - outer,
                                point.y - outer,
                                outer * 2.0,
                                outer * 2.0);

                double inner = radius + 6.0;

                graphics.setStroke(
                                Color.web("#FACC15"));

                graphics.setLineWidth(1.8);

                graphics.strokeOval(
                                point.x - inner,
                                point.y - inner,
                                inner * 2.0,
                                inner * 2.0);
        }

        private void drawScaleBar(
                        GraphicsContext graphics,
                        double width,
                        double height) {

                double pixelsPerAU = getPixelsPerAU();

                if (pixelsPerAU <= 0.0) {
                        return;
                }

                double targetPixels = 90.0;
                double rawAU = targetPixels / pixelsPerAU;

                double scaleAU = chooseScaleValue(rawAU);

                double barPixels = scaleAU * pixelsPerAU;

                double x = Math.max(20, width - barPixels - 28);

                double y = height - 28;

                graphics.setStroke(
                                Color.color(
                                                0.75,
                                                0.82,
                                                0.92,
                                                0.75));

                graphics.setLineWidth(1.2);

                graphics.strokeLine(
                                x,
                                y,
                                x + barPixels,
                                y);

                graphics.strokeLine(
                                x,
                                y - 4,
                                x,
                                y + 4);

                graphics.strokeLine(
                                x + barPixels,
                                y - 4,
                                x + barPixels,
                                y + 4);

                graphics.setFill(
                                Color.web("#94A3B8"));

                String label;

                if (scaleAU >= 1.0) {
                        label = String.format(
                                        "%.0f AU",
                                        scaleAU);
                } else {
                        label = String.format(
                                        "%.2f AU",
                                        scaleAU);
                }

                graphics.fillText(
                                label,
                                x,
                                y - 8);
        }

        private double chooseScaleValue(double raw) {
                double[] values = {
                                0.001,
                                0.002,
                                0.005,
                                0.01,
                                0.02,
                                0.05,
                                0.1,
                                0.2,
                                0.5,
                                1,
                                2,
                                5,
                                10,
                                20,
                                50,
                                100
                };

                for (double value : values) {
                        if (value >= raw) {
                                return value;
                        }
                }

                return 100.0;
        }

        private ScreenPoint getBodyScreenPoint(
                        CelestialBody body,
                        double width,
                        double height) {

                ScreenPoint actual = toScreen(
                                body.getPosition(),
                                width,
                                height);

                if (body == moon
                                && earth != null
                                && simulation.getBodies().contains(earth)) {

                        ScreenPoint earthPoint = toScreen(
                                        earth.getPosition(),
                                        width,
                                        height);

                        double dx = actual.x - earthPoint.x;

                        double dy = actual.y - earthPoint.y;

                        double distance = Math.sqrt(dx * dx + dy * dy);

                        if (distance < 18.0) {
                                if (distance < 0.001) {
                                        dx = 1.0;
                                        dy = -0.6;
                                        distance = Math.sqrt(dx * dx + dy * dy);
                                }

                                double scale = 18.0 / distance;

                                return new ScreenPoint(
                                                earthPoint.x + dx * scale,
                                                earthPoint.y + dy * scale);
                        }
                }

                return actual;
        }

        private ScreenPoint toScreen(
                        Vector2D position,
                        double width,
                        double height) {

                double scale = getPixelsPerAU();

                return new ScreenPoint(
                                width / 2.0
                                                + cameraOffsetX
                                                + position.getX() / AU * scale,

                                height / 2.0
                                                + cameraOffsetY
                                                + position.getY() / AU * scale);
        }

        private CelestialBody findBodyAtScreenPosition(
                        double mouseX,
                        double mouseY) {

                CelestialBody closest = null;
                double closestDistance = Double.MAX_VALUE;

                for (CelestialBody body : simulation.getBodies()) {
                        ScreenPoint point = getBodyScreenPoint(
                                        body,
                                        canvas.getWidth(),
                                        canvas.getHeight());

                        double dx = mouseX - point.x;

                        double dy = mouseY - point.y;

                        double distance = Math.sqrt(dx * dx + dy * dy);

                        double hitRadius = Math.max(
                                        15.0,
                                        getVisualRadius(body) + 6.0);

                        if (distance <= hitRadius
                                        && distance < closestDistance) {

                                closest = body;
                                closestDistance = distance;
                        }
                }

                return closest;
        }

        private Color getBodyColor(CelestialBody body) {
                return bodyColors.getOrDefault(
                                body,
                                Color.web("#A78BFA"));
        }

        private double getVisualRadius(CelestialBody body) {
                if (body == sun)
                        return 12.0;
                if (body == jupiter)
                        return 8.0;
                if (body == saturn)
                        return 7.5;
                if (body == uranus || body == neptune)
                        return 6.5;
                if (body == earth || body == venus)
                        return 5.5;
                if (body == mars)
                        return 5.0;
                if (body == mercury)
                        return 4.5;
                if (body == moon)
                        return 3.5;
                if (body.getMass() >= 1e29)
                        return 10.0;

                return 5.5;
        }

        private VBox createHelpPanel() {
                Label heading = new Label("WELCOME TO ORBITFOUNDRY");

                heading.setStyle(
                                "-fx-text-fill: #F8FAFC;" +
                                                "-fx-font-size: 14px;" +
                                                "-fx-font-weight: bold;");

                Label intro = createHelpText(
                                "An interactive N-body gravitational laboratory for exploring orbital mechanics, numerical integration and chaotic systems.");

                Label gettingStarted = createHelpSection("GETTING STARTED");

                Label instructions = createHelpText(
                                "1. Select a celestial body.\n"
                                                + "2. Press FOCUS to track it.\n"
                                                + "3. Change the simulation speed.\n"
                                                + "4. Use FIT SYSTEM to see every body.\n"
                                                + "5. Create custom bodies with + ADD BODY.");

                Label experiment = createHelpSection("TRY AN EXPERIMENT");

                Label experimentText = createHelpText(
                                "Select Earth → FOCUS → 100x.\n\n"
                                                + "Then open SETTINGS and compare Semi-Implicit Euler with Velocity Verlet. Watch ENERGY DRIFT to compare numerical stability.");

                Label energy = createHelpSection("ENERGY DRIFT");

                Label energyText = createHelpText(
                                "Energy Drift measures numerical change in the system's total mechanical energy. Smaller values generally indicate better long-term numerical stability.");

                Button close = new Button("CLOSE");

                styleControlButton(close);

                close.setOnAction(
                                event -> hideHelpPanel());

                VBox panel = new VBox(
                                12,
                                heading,
                                intro,
                                gettingStarted,
                                instructions,
                                experiment,
                                experimentText,
                                energy,
                                energyText,
                                close);

                panel.setPadding(
                                new Insets(16));

                panel.setStyle(
                                "-fx-background-color: #0F172A;" +
                                                "-fx-border-color: #334155;" +
                                                "-fx-border-width: 0 0 1 0;");

                return panel;
        }

        private Label createHelpSection(String text) {
                Label label = new Label(text);

                label.setStyle(
                                "-fx-text-fill: #38BDF8;" +
                                                "-fx-font-size: 9px;" +
                                                "-fx-font-weight: bold;");

                return label;
        }

        private Label createHelpText(String text) {
                Label label = new Label(text);

                label.setWrapText(true);
                label.setMaxWidth(Double.MAX_VALUE);

                label.setStyle(
                                "-fx-text-fill: #CBD5E1;" +
                                                "-fx-font-size: 10px;" +
                                                "-fx-line-spacing: 2px;");

                return label;
        }

        private void showHelpPanel() {
                hideAddBodyPanel();
                hideSettingsPanel();

                if (!rightContent.getChildren().contains(helpPanel)) {
                        rightContent.getChildren().add(0, helpPanel);
                }

                rightScroll.setVvalue(0.0);
        }

        private void hideHelpPanel() {
                if (rightContent != null
                                && helpPanel != null) {

                        rightContent
                                        .getChildren()
                                        .remove(helpPanel);
                }
        }

        private void hideAllPanels() {
                hideAddBodyPanel();
                hideSettingsPanel();
                hideHelpPanel();
        }

        private VBox createAddBodyPanel() {
                Label heading = new Label("CREATE BODY");

                heading.setStyle(
                                "-fx-text-fill: #F8FAFC;" +
                                                "-fx-font-size: 13px;" +
                                                "-fx-font-weight: bold;");

                Label subtitle = new Label(
                                "Add a celestial body without leaving the simulation.");

                subtitle.setWrapText(true);
                subtitle.setStyle(
                                "-fx-text-fill: #64748B;" +
                                                "-fx-font-size: 10px;");

                addNameField = createEditorField("New Body");
                addMassField = createEditorField("5.972e24");
                addRadiusField = createEditorField("6.371e6");
                addXField = createEditorField("1.496e11");
                addYField = createEditorField("0");
                addVxField = createEditorField("0");
                addVyField = createEditorField("29780");

                addBodyErrorLabel = new Label();
                addBodyErrorLabel.setWrapText(true);

                addBodyErrorLabel.setStyle(
                                "-fx-text-fill: #F87171;" +
                                                "-fx-font-size: 10px;");

                Button create = new Button("CREATE");
                Button cancel = new Button("CANCEL");

                styleControlButton(create);
                styleControlButton(cancel);

                create.setOnAction(
                                event -> createCustomBodyFromPanel());

                cancel.setOnAction(
                                event -> hideAddBodyPanel());

                VBox panel = new VBox(
                                8,
                                heading,
                                subtitle,
                                createEditorRow("NAME", addNameField),
                                createEditorRow("MASS (KG)", addMassField),
                                createEditorRow("RADIUS (M)", addRadiusField),
                                createEditorRow("POSITION X (M)", addXField),
                                createEditorRow("POSITION Y (M)", addYField),
                                createEditorRow("VELOCITY X (M/S)", addVxField),
                                createEditorRow("VELOCITY Y (M/S)", addVyField),
                                addBodyErrorLabel,
                                new HBox(8, create, cancel));

                panel.setPadding(new Insets(16));

                panel.setStyle(
                                "-fx-background-color: #0F172A;" +
                                                "-fx-border-color: #334155;" +
                                                "-fx-border-width: 0 0 1 0;");

                return panel;
        }

        private VBox createSettingsPanel() {
                Label heading = new Label("SIMULATION SETTINGS");

                heading.setStyle(
                                "-fx-text-fill: #F8FAFC;" +
                                                "-fx-font-size: 13px;" +
                                                "-fx-font-weight: bold;");

                Label subtitle = new Label(
                                "Configure numerical integration and simulation behavior.");

                subtitle.setWrapText(true);

                subtitle.setStyle(
                                "-fx-text-fill: #64748B;" +
                                                "-fx-font-size: 10px;");

                integratorBox = new ComboBox<>();

                integratorBox
                                .getItems()
                                .addAll(
                                                SimulationEngine.Integrator.values());

                integratorBox.setMaxWidth(
                                Double.MAX_VALUE);

                timeStepField = createEditorField("3600");

                collisionsCheckBox = new CheckBox(
                                "Merge physical collisions");

                settingsTrailsCheckBox = new CheckBox(
                                "Show trajectory trails");

                collisionsCheckBox.setStyle(
                                "-fx-text-fill: #CBD5E1;");

                settingsTrailsCheckBox.setStyle(
                                "-fx-text-fill: #CBD5E1;");

                settingsErrorLabel = new Label();

                settingsErrorLabel.setWrapText(true);

                settingsErrorLabel.setStyle(
                                "-fx-text-fill: #F87171;" +
                                                "-fx-font-size: 10px;");

                Button apply = new Button("APPLY");
                Button cancel = new Button("CANCEL");

                styleControlButton(apply);
                styleControlButton(cancel);

                apply.setOnAction(
                                event -> applySettings());

                cancel.setOnAction(
                                event -> hideSettingsPanel());

                VBox panel = new VBox(
                                10,
                                heading,
                                subtitle,
                                createSettingsField(
                                                "INTEGRATOR",
                                                integratorBox),
                                createSettingsField(
                                                "TIME STEP (SECONDS)",
                                                timeStepField),
                                collisionsCheckBox,
                                settingsTrailsCheckBox,
                                settingsErrorLabel,
                                new HBox(8, apply, cancel));

                panel.setPadding(
                                new Insets(16));

                panel.setStyle(
                                "-fx-background-color: #0F172A;" +
                                                "-fx-border-color: #334155;" +
                                                "-fx-border-width: 0 0 1 0;");

                return panel;
        }

        private VBox createSettingsField(
                        String title,
                        Control control) {

                Label label = new Label(title);

                label.setStyle(
                                "-fx-text-fill: #64748B;" +
                                                "-fx-font-size: 9px;" +
                                                "-fx-font-weight: bold;");

                return new VBox(
                                3,
                                label,
                                control);
        }

        private TextField createEditorField(
                        String value) {

                TextField field = new TextField(value);

                field.setMaxWidth(
                                Double.MAX_VALUE);

                field.setStyle(
                                "-fx-background-color: #111827;" +
                                                "-fx-text-fill: #E2E8F0;" +
                                                "-fx-border-color: #334155;" +
                                                "-fx-border-radius: 4;" +
                                                "-fx-background-radius: 4;");

                return field;
        }

        private VBox createEditorRow(
                        String title,
                        TextField field) {

                Label label = new Label(title);

                label.setStyle(
                                "-fx-text-fill: #64748B;" +
                                                "-fx-font-size: 9px;" +
                                                "-fx-font-weight: bold;");

                return new VBox(
                                3,
                                label,
                                field);
        }

        private void showAddBodyPanel() {
                hideSettingsPanel();
                hideHelpPanel();

                if (!rightContent
                                .getChildren()
                                .contains(addBodyPanel)) {

                        rightContent
                                        .getChildren()
                                        .add(
                                                        0,
                                                        addBodyPanel);
                }

                addBodyErrorLabel.setText("");

                rightScroll.setVvalue(0.0);

                paused = true;

                statusLabel.setText(
                                "● EDITING");

                statusLabel.setStyle(
                                statusStyle("#FBBF24"));
        }

        private void hideAddBodyPanel() {
                if (rightContent != null && addBodyPanel != null) {
                        rightContent.getChildren().remove(addBodyPanel);
                }

                if (addBodyErrorLabel != null) {
                        addBodyErrorLabel.setText("");
                }

                if (!paused && statusLabel != null) {
                        updateStatusLabel();
                }
        }

        private void showSettingsPanel() {
                hideAddBodyPanel();
                hideHelpPanel();

                integratorBox.setValue(
                                simulation.getIntegrator());

                timeStepField.setText(
                                Double.toString(
                                                physicsTimeStep));

                collisionsCheckBox.setSelected(
                                collisionsEnabled);

                settingsTrailsCheckBox.setSelected(
                                trailsVisible);

                settingsErrorLabel.setText("");

                if (!rightContent
                                .getChildren()
                                .contains(settingsPanel)) {

                        rightContent
                                        .getChildren()
                                        .add(
                                                        0,
                                                        settingsPanel);
                }

                rightScroll.setVvalue(0.0);

                paused = true;

                statusLabel.setText(
                                "● SETTINGS");

                statusLabel.setStyle(
                                statusStyle("#FBBF24"));
        }

        private void hideSettingsPanel() {
                if (rightContent != null
                                && settingsPanel != null) {

                        rightContent
                                        .getChildren()
                                        .remove(settingsPanel);
                }

                if (settingsErrorLabel != null) {
                        settingsErrorLabel.setText("");
                }
        }

        private void applySettings() {
                try {
                        double newTimeStep = Double.parseDouble(
                                        timeStepField
                                                        .getText()
                                                        .trim());

                        if (!Double.isFinite(newTimeStep)
                                        || newTimeStep <= 0.0
                                        || newTimeStep > 86_400.0) {

                                throw new IllegalArgumentException(
                                                "Time step must be greater than 0 and no more than 86400 seconds.");
                        }

                        SimulationEngine.Integrator newIntegrator = integratorBox.getValue();

                        if (newIntegrator == null) {
                                throw new IllegalArgumentException(
                                                "Choose an integration method.");
                        }

                        boolean integratorChanged = simulation.getIntegrator() != newIntegrator;

                        boolean timeStepChanged = physicsTimeStep != newTimeStep;

                        simulation.setIntegrator(
                                        newIntegrator);

                        physicsTimeStep = newTimeStep;

                        collisionsEnabled = collisionsCheckBox.isSelected();

                        trailsVisible = settingsTrailsCheckBox.isSelected();

                        updateTrailsButtonFromState();

                        if (integratorChanged
                                        || timeStepChanged) {

                                systemPanel
                                                .resetEnergyReference();
                        }

                        systemPanel.addEvent(
                                        "Settings: "
                                                        + newIntegrator.getDisplayName()
                                                        + ", dt="
                                                        + String.format(
                                                                        "%.0f s",
                                                                        physicsTimeStep));

                        hideSettingsPanel();

                        paused = false;

                        updateStatusLabel();

                } catch (NumberFormatException exception) {
                        settingsErrorLabel.setText(
                                        "Enter a valid numerical timestep.");

                } catch (IllegalArgumentException exception) {
                        settingsErrorLabel.setText(
                                        exception.getMessage());
                }
        }

        private void createCustomBodyFromPanel() {
                try {
                        String name = addNameField
                                        .getText()
                                        .trim();

                        if (name.isBlank()) {
                                throw new IllegalArgumentException(
                                                "Name cannot be blank.");
                        }

                        double mass = Double.parseDouble(
                                        addMassField.getText());

                        double radius = Double.parseDouble(
                                        addRadiusField.getText());

                        double x = Double.parseDouble(
                                        addXField.getText());

                        double y = Double.parseDouble(
                                        addYField.getText());

                        double vx = Double.parseDouble(
                                        addVxField.getText());

                        double vy = Double.parseDouble(
                                        addVyField.getText());

                        if (!Double.isFinite(mass)
                                        || mass <= 0.0) {

                                throw new IllegalArgumentException(
                                                "Mass must be greater than zero.");
                        }

                        if (!Double.isFinite(radius)
                                        || radius <= 0.0) {

                                throw new IllegalArgumentException(
                                                "Radius must be greater than zero.");
                        }

                        if (!Double.isFinite(x)
                                        || !Double.isFinite(y)
                                        || !Double.isFinite(vx)
                                        || !Double.isFinite(vy)) {

                                throw new IllegalArgumentException(
                                                "Position and velocity must be finite numbers.");
                        }

                        CelestialBody body = new CelestialBody(
                                        name,
                                        mass,
                                        radius,
                                        new Vector2D(x, y),
                                        new Vector2D(vx, vy));

                        simulation.addBody(body);

                        assignCustomColor(body);
                        registerTrajectory(body);

                        refreshBodyList();
                        selectBody(body);

                        systemPanel.addEvent(
                                        "Created body: "
                                                        + body.getName());

                        systemPanel.resetEnergyReference();

                        hideAddBodyPanel();

                        paused = false;

                        updateStatusLabel();
                        updateTelemetryImmediately();

                } catch (NumberFormatException exception) {
                        addBodyErrorLabel.setText(
                                        "Enter valid numbers. Scientific notation such as 5.972e24 is supported.");

                } catch (IllegalArgumentException exception) {
                        addBodyErrorLabel.setText(
                                        exception.getMessage());
                }
        }

        private void assignCustomColor(
                        CelestialBody body) {

                String color = CUSTOM_COLORS[nextCustomColorIndex
                                % CUSTOM_COLORS.length];

                nextCustomColorIndex++;

                bodyColors.put(
                                body,
                                Color.web(color));
        }

        private void saveSimulation() {
                boolean wasPaused = paused;
                paused = true;

                FileChooser chooser = new FileChooser();

                chooser.setTitle(
                                "Save OrbitFoundry Simulation");

                chooser.getExtensionFilters().add(
                                new FileChooser.ExtensionFilter(
                                                "OrbitFoundry Project (*.orbit)",
                                                "*.orbit"));

                chooser.setInitialFileName(
                                "orbitfoundry-simulation.orbit");

                File file = chooser.showSaveDialog(
                                primaryStage);

                if (file != null) {
                        if (!file
                                        .getName()
                                        .toLowerCase()
                                        .endsWith(".orbit")) {

                                file = new File(
                                                file.getParentFile(),
                                                file.getName()
                                                                + ".orbit");
                        }

                        try {
                                SimulationPersistence.save(
                                                file,
                                                simulation,
                                                bodyColors,
                                                physicsTimeStep,
                                                collisionsEnabled,
                                                trailsVisible);

                                systemPanel.addEvent(
                                                "Saved project: "
                                                                + file.getName());

                        } catch (IOException exception) {
                                showError(
                                                "Save Failed",
                                                exception.getMessage());
                        }
                }

                paused = wasPaused;

                if (!paused) {
                        updateStatusLabel();
                }
        }

        private void loadSimulation() {
                boolean wasPaused = paused;
                paused = true;

                FileChooser chooser = new FileChooser();

                chooser.setTitle(
                                "Load OrbitFoundry Simulation");

                chooser.getExtensionFilters().add(
                                new FileChooser.ExtensionFilter(
                                                "OrbitFoundry Project (*.orbit)",
                                                "*.orbit"));

                File file = chooser.showOpenDialog(
                                primaryStage);

                if (file == null) {
                        paused = wasPaused;

                        if (!paused) {
                                updateStatusLabel();
                        }

                        return;
                }

                try {
                        SimulationPersistence.LoadedSimulation loaded = SimulationPersistence.load(file);

                        simulation = new SimulationEngine();

                        simulation.setIntegrator(
                                        loaded.getIntegrator());

                        simulation.setElapsedTime(
                                        loaded.getElapsedTime());

                        physicsTimeStep = loaded.getTimeStep();

                        collisionsEnabled = loaded.isCollisionsEnabled();

                        trailsVisible = loaded.isTrailsVisible();

                        trajectories.clear();
                        bodyColors.clear();

                        clearPlanetReferences();
                        stopTracking();

                        selectedBody = null;
                        nextCustomColorIndex = 0;

                        for (SimulationPersistence.BodyState state : loaded.getBodies()) {

                                CelestialBody body = state.createBody();

                                simulation.addBody(body);

                                bodyColors.put(
                                                body,
                                                Color.web(
                                                                state.getColor()));

                                registerTrajectory(body);
                                assignKnownReference(body);
                        }

                        currentScenario = "Loaded Project";

                        refreshBodyList();
                        bodyListPanel.clearSelection();
                        bodyInspector.setSelectedBody(null);

                        scenarioLabel.setText(
                                        "SCENARIO • LOADED PROJECT");

                        scenarioMenu.setText(
                                        "LOADED PROJECT");

                        updateScenarioDescription();

                        systemPanel.clearEvents();
                        systemPanel.resetEnergyReference();

                        systemPanel.addEvent(
                                        "Loaded project: "
                                                        + file.getName());

                        updateTrailsButtonFromState();
                        updateTelemetryImmediately();

                        paused = false;
                        updateStatusLabel();

                        Platform.runLater(
                                        this::fitSystem);

                } catch (IOException exception) {
                        paused = wasPaused;

                        showError(
                                        "Load Failed",
                                        exception.getMessage());

                        if (!paused) {
                                updateStatusLabel();
                        }
                }
        }

        private void assignKnownReference(
                        CelestialBody body) {

                switch (body.getName()) {
                        case "Sun":
                                sun = body;
                                break;
                        case "Mercury":
                                mercury = body;
                                break;
                        case "Venus":
                                venus = body;
                                break;
                        case "Earth":
                                earth = body;
                                break;
                        case "Moon":
                                moon = body;
                                break;
                        case "Mars":
                                mars = body;
                                break;
                        case "Jupiter":
                                jupiter = body;
                                break;
                        case "Saturn":
                                saturn = body;
                                break;
                        case "Uranus":
                                uranus = body;
                                break;
                        case "Neptune":
                                neptune = body;
                                break;
                        default:
                                break;
                }
        }

        private void showError(
                        String title,
                        String message) {

                Alert alert = new Alert(
                                Alert.AlertType.ERROR);

                alert.initOwner(primaryStage);
                alert.setTitle(title);
                alert.setHeaderText(title);

                alert.setContentText(
                                message == null
                                                ? "An unexpected error occurred."
                                                : message);

                alert.showAndWait();
        }

        private void selectBody(
                        CelestialBody body) {

                selectedBody = body;

                bodyInspector
                                .setSelectedBody(body);

                bodyListPanel
                                .selectBody(body);
        }

        private void removeSelectedBody() {
                if (selectedBody == null) {
                        return;
                }

                String name = selectedBody.getName();

                if (trackedBody == selectedBody) {
                        stopTracking();
                }

                simulation.removeBody(
                                selectedBody);

                trajectories.remove(
                                selectedBody);

                bodyColors.remove(
                                selectedBody);

                clearReferenceIfMatching(
                                selectedBody);

                selectedBody = null;

                bodyInspector.setSelectedBody(
                                null);

                refreshBodyList();

                systemPanel.addEvent(
                                "Removed body: "
                                                + name);

                systemPanel.resetEnergyReference();

                updateTelemetryImmediately();
        }

        private void clearReferenceIfMatching(
                        CelestialBody body) {

                if (body == sun)
                        sun = null;
                if (body == mercury)
                        mercury = null;
                if (body == venus)
                        venus = null;
                if (body == earth)
                        earth = null;
                if (body == moon)
                        moon = null;
                if (body == mars)
                        mars = null;
                if (body == jupiter)
                        jupiter = null;
                if (body == saturn)
                        saturn = null;
                if (body == uranus)
                        uranus = null;
                if (body == neptune)
                        neptune = null;
        }

        private void refreshBodyList() {
                bodyListPanel.setBodies(
                                simulation.getBodies());
        }

        private void updateTelemetryImmediately() {
                if (systemPanel != null) {
                        systemPanel.update(
                                        simulation.getBodies(),
                                        simulation.getElapsedTime());
                }

                if (bodyInspector != null) {
                        bodyInspector.update();
                }

                updateTimeLabel();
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
                if (statusLabel == null) {
                        return;
                }

                statusLabel.setText(
                                "● RUNNING • "
                                                + speedMultiplier
                                                + "x");

                statusLabel.setStyle(
                                statusStyle("#22C55E"));
        }

        private void updateTimeLabel() {
                if (timeLabel != null) {
                        timeLabel.setText(
                                        String.format(
                                                        "DAY %.1f",
                                                        simulation
                                                                        .getElapsedTime()
                                                                        / 86_400.0));
                }
        }

        private void updateZoomLabel() {
                if (zoomLabel != null) {
                        zoomLabel.setText(
                                        String.format(
                                                        "ZOOM %.1f%%",
                                                        cameraZoom * 100.0));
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
                                                "-fx-font-weight: bold;");
        }

        private void updateTrailsButtonFromState() {
                if (trailsButton == null) {
                        return;
                }

                trailsButton.setText(
                                trailsVisible
                                                ? "TRAILS ON"
                                                : "TRAILS OFF");

                updateTrailsButtonStyle();
        }

        private void updateTrailsButtonStyle() {
                if (trailsButton == null) {
                        return;
                }

                if (trailsVisible) {
                        trailsButton.setStyle(
                                        "-fx-background-color: #164E63;" +
                                                        "-fx-text-fill: #67E8F9;" +
                                                        "-fx-border-color: #0891B2;" +
                                                        "-fx-border-radius: 4;" +
                                                        "-fx-background-radius: 4;" +
                                                        "-fx-font-size: 11px;" +
                                                        "-fx-font-weight: bold;");

                } else {
                        styleControlButton(
                                        trailsButton);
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
                                                "-fx-font-size: 10px;" +
                                                "-fx-font-weight: bold;" +
                                                "-fx-cursor: hand;");
        }

        private void styleSmallLabel(
                        Label label) {

                label.setStyle(
                                "-fx-text-fill: #64748B;" +
                                                "-fx-font-size: 9px;" +
                                                "-fx-font-weight: bold;");
        }

        private void setTooltip(
                        Control control,
                        String text) {

                Tooltip tooltip = new Tooltip(text);

                tooltip.setShowDelay(
                                javafx.util.Duration.millis(350));

                control.setTooltip(tooltip);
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

        private static final class BackgroundStar {
                private final double x;
                private final double y;
                private final double size;
                private final double opacity;

                private BackgroundStar(
                                double x,
                                double y,
                                double size,
                                double opacity) {

                        this.x = x;
                        this.y = y;
                        this.size = size;
                        this.opacity = opacity;
                }
        }

        public static void main(String[] args) {
                launch(args);
        }
}