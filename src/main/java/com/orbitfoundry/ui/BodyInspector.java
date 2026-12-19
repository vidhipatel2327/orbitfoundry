package com.orbitfoundry.ui;

import com.orbitfoundry.model.CelestialBody;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Displays live telemetry for the currently selected celestial body.
 */
public class BodyInspector extends VBox {

        private final Label selectedName;
        private final Label selectionStatus;
        private final Label emptyState;

        private final Label massValue;
        private final Label radiusValue;
        private final Label positionXValue;
        private final Label positionYValue;
        private final Label velocityXValue;
        private final Label velocityYValue;
        private final Label speedValue;
        private final Label accelerationValue;
        private final Label distanceValue;

        private final VBox telemetryContent;

        private CelestialBody selectedBody;

        public BodyInspector() {
                setPrefWidth(270);
                setMinWidth(225);
                setMaxWidth(Double.MAX_VALUE);
                setPadding(new Insets(18));
                setSpacing(12);

                setStyle(
                                "-fx-background-color: #0B1120;" +
                                                "-fx-border-color: #1E293B;" +
                                                "-fx-border-width: 0 0 1 0;");

                Label heading = new Label("OBJECT INSPECTOR");
                heading.setStyle(
                                "-fx-text-fill: #F8FAFC;" +
                                                "-fx-font-size: 13px;" +
                                                "-fx-font-weight: bold;");

                Label subtitle = new Label("LIVE BODY TELEMETRY");
                subtitle.setStyle(
                                "-fx-text-fill: #475569;" +
                                                "-fx-font-size: 9px;" +
                                                "-fx-font-weight: bold;");

                selectedName = new Label("NO BODY SELECTED");
                selectedName.setWrapText(true);
                selectedName.setStyle(
                                "-fx-text-fill: #F8FAFC;" +
                                                "-fx-font-size: 20px;" +
                                                "-fx-font-weight: bold;");

                selectionStatus = new Label("SELECT AN OBJECT");
                selectionStatus.setStyle(
                                "-fx-text-fill: #38BDF8;" +
                                                "-fx-font-size: 9px;" +
                                                "-fx-font-weight: bold;");

                VBox identity = new VBox(3, selectedName, selectionStatus);
                identity.setPadding(new Insets(13, 14, 13, 14));
                identity.setStyle(
                                "-fx-background-color: #111827;" +
                                                "-fx-border-color: #263449;" +
                                                "-fx-border-radius: 7;" +
                                                "-fx-background-radius: 7;");

                emptyState = new Label(
                                "Select a celestial body from the simulation or the body list to inspect its live physical data.");

                emptyState.setWrapText(true);
                emptyState.setMaxWidth(Double.MAX_VALUE);
                emptyState.setStyle(
                                "-fx-text-fill: #64748B;" +
                                                "-fx-font-size: 11px;" +
                                                "-fx-padding: 16 4;");

                massValue = createValueLabel();
                radiusValue = createValueLabel();
                positionXValue = createValueLabel();
                positionYValue = createValueLabel();
                velocityXValue = createValueLabel();
                velocityYValue = createValueLabel();
                speedValue = createValueLabel();
                accelerationValue = createValueLabel();
                distanceValue = createValueLabel();

                telemetryContent = new VBox(
                                13,
                                createSection(
                                                "PHYSICAL PROPERTIES",
                                                createMetric("MASS", massValue),
                                                createMetric("RADIUS", radiusValue)),
                                createSection(
                                                "POSITION",
                                                createMetric("X", positionXValue),
                                                createMetric("Y", positionYValue)),
                                createSection(
                                                "MOTION",
                                                createMetric("VELOCITY X", velocityXValue),
                                                createMetric("VELOCITY Y", velocityYValue),
                                                createMetric("TOTAL SPEED", speedValue)),
                                createSection(
                                                "DYNAMICS",
                                                createMetric("ACCELERATION", accelerationValue),
                                                createMetric("DISTANCE FROM ORIGIN", distanceValue)));

                telemetryContent.setFillWidth(true);

                getChildren().addAll(
                                heading,
                                subtitle,
                                identity,
                                emptyState,
                                telemetryContent);

                clearSelection();
        }

        public void setSelectedBody(CelestialBody body) {
                selectedBody = body;
                update();
        }

        public CelestialBody getSelectedBody() {
                return selectedBody;
        }

        /**
         * Refreshes telemetry from the currently selected body.
         */
        public void update() {
                if (selectedBody == null) {
                        clearSelection();
                        return;
                }

                selectedName.setText(selectedBody.getName().toUpperCase());
                selectionStatus.setText("●  SELECTED OBJECT");

                massValue.setText(
                                String.format("%.4e kg", selectedBody.getMass()));

                radiusValue.setText(
                                formatDistance(selectedBody.getRadius()));

                positionXValue.setText(
                                String.format("%.3e m", selectedBody.getPosition().getX()));

                positionYValue.setText(
                                String.format("%.3e m", selectedBody.getPosition().getY()));

                velocityXValue.setText(
                                String.format("%.3e m/s", selectedBody.getVelocity().getX()));

                velocityYValue.setText(
                                String.format("%.3e m/s", selectedBody.getVelocity().getY()));

                speedValue.setText(
                                String.format(
                                                "%.3f km/s",
                                                selectedBody.getVelocity().magnitude() / 1000.0));

                accelerationValue.setText(
                                String.format(
                                                "%.5e m/s²",
                                                selectedBody.getAcceleration().magnitude()));

                distanceValue.setText(
                                formatDistance(
                                                selectedBody.getPosition().magnitude()));

                emptyState.setManaged(false);
                emptyState.setVisible(false);

                telemetryContent.setManaged(true);
                telemetryContent.setVisible(true);
        }

        private VBox createSection(String title, HBox... metrics) {
                Label sectionTitle = new Label(title);

                sectionTitle.setStyle(
                                "-fx-text-fill: #64748B;" +
                                                "-fx-font-size: 9px;" +
                                                "-fx-font-weight: bold;");

                VBox content = new VBox(8);
                content.getChildren().addAll(metrics);

                VBox section = new VBox(7, sectionTitle, content);

                section.setPadding(new Insets(0, 0, 11, 0));

                section.setStyle(
                                "-fx-border-color: #172033;" +
                                                "-fx-border-width: 0 0 1 0;");

                return section;
        }

        private HBox createMetric(String title, Label value) {
                Label metricTitle = new Label(title);

                metricTitle.setStyle(
                                "-fx-text-fill: #64748B;" +
                                                "-fx-font-size: 9px;");

                Region spacer = new Region();
                HBox.setHgrow(spacer, Priority.ALWAYS);

                HBox row = new HBox(
                                8,
                                metricTitle,
                                spacer,
                                value);

                row.setAlignment(Pos.CENTER_LEFT);

                return row;
        }

        private Label createValueLabel() {
                Label label = new Label();

                label.setStyle(
                                "-fx-text-fill: #E2E8F0;" +
                                                "-fx-font-size: 11px;" +
                                                "-fx-font-weight: bold;");

                return label;
        }

        private String formatDistance(double meters) {
                double absolute = Math.abs(meters);

                if (absolute >= 1.0e12) {
                        return String.format("%.3f billion km", meters / 1.0e12);
                }

                if (absolute >= 1.0e9) {
                        return String.format("%.3f million km", meters / 1.0e9);
                }

                if (absolute >= 1000.0) {
                        return String.format("%.3f km", meters / 1000.0);
                }

                return String.format("%.3f m", meters);
        }

        private void clearSelection() {
                selectedName.setText("NO BODY SELECTED");
                selectionStatus.setText("SELECT AN OBJECT");

                emptyState.setManaged(true);
                emptyState.setVisible(true);

                telemetryContent.setManaged(false);
                telemetryContent.setVisible(false);
        }
}