package com.orbitfoundry.ui;

import com.orbitfoundry.model.CelestialBody;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Displays live telemetry for the currently selected celestial body.
 */
public class BodyInspector extends VBox {

    private final Label nameValue;
    private final Label massValue;
    private final Label radiusValue;
    private final Label positionValue;
    private final Label velocityValue;
    private final Label accelerationValue;
    private final Label speedValue;
    private final Label distanceValue;

    private CelestialBody selectedBody;

    public BodyInspector() {

        setPrefWidth(250);
        setMinWidth(220);
        setPadding(new Insets(20));
        setSpacing(14);

        setStyle(
                "-fx-background-color: #0B1120;" +
                "-fx-border-color: #1E293B;" +
                "-fx-border-width: 0 0 0 1;"
        );

        Label heading = new Label("OBJECT INSPECTOR");
        styleHeading(heading);

        nameValue = createValueLabel();
        massValue = createValueLabel();
        radiusValue = createValueLabel();
        positionValue = createValueLabel();
        velocityValue = createValueLabel();
        accelerationValue = createValueLabel();
        speedValue = createValueLabel();
        distanceValue = createValueLabel();

        getChildren().addAll(
                heading,
                createField("BODY", nameValue),
                createField("MASS", massValue),
                createField("RADIUS", radiusValue),
                createField("POSITION", positionValue),
                createField("VELOCITY", velocityValue),
                createField("SPEED", speedValue),
                createField("ACCELERATION", accelerationValue),
                createField("DISTANCE FROM ORIGIN", distanceValue)
        );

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

        nameValue.setText(selectedBody.getName());

        massValue.setText(
                String.format("%.4e kg", selectedBody.getMass())
        );

        radiusValue.setText(
                formatDistance(selectedBody.getRadius())
        );

        positionValue.setText(
                String.format(
                        "x %.3e m%n y %.3e m",
                        selectedBody.getPosition().getX(),
                        selectedBody.getPosition().getY()
                )
        );

        velocityValue.setText(
                String.format(
                        "x %.3e m/s%n y %.3e m/s",
                        selectedBody.getVelocity().getX(),
                        selectedBody.getVelocity().getY()
                )
        );

        speedValue.setText(
                String.format(
                        "%.3f km/s",
                        selectedBody.getVelocity().magnitude() / 1000.0
                )
        );

        accelerationValue.setText(
                String.format(
                        "%.5e m/s²",
                        selectedBody.getAcceleration().magnitude()
                )
        );

        distanceValue.setText(
                formatDistance(
                        selectedBody.getPosition().magnitude()
                )
        );
    }

    private VBox createField(String title, Label value) {

        Label fieldTitle = new Label(title);

        fieldTitle.setStyle(
                "-fx-text-fill: #64748B;" +
                "-fx-font-size: 10px;" +
                "-fx-font-weight: bold;"
        );

        VBox field = new VBox(4, fieldTitle, value);

        field.setStyle(
                "-fx-padding: 0 0 10 0;" +
                "-fx-border-color: #172033;" +
                "-fx-border-width: 0 0 1 0;"
        );

        return field;
    }

    private Label createValueLabel() {

        Label label = new Label();

        label.setStyle(
                "-fx-text-fill: #E2E8F0;" +
                "-fx-font-size: 12px;"
        );

        return label;
    }

    private void styleHeading(Label label) {

        label.setStyle(
                "-fx-text-fill: #F8FAFC;" +
                "-fx-font-size: 13px;" +
                "-fx-font-weight: bold;"
        );
    }

    private String formatDistance(double meters) {

        double absolute = Math.abs(meters);

        if (absolute >= 1.0e9) {
            return String.format("%.3f million km", meters / 1.0e9);
        }

        if (absolute >= 1000.0) {
            return String.format("%.3f km", meters / 1000.0);
        }

        return String.format("%.3f m", meters);
    }

    private void clearSelection() {

        nameValue.setText("No body selected");
        massValue.setText("—");
        radiusValue.setText("—");
        positionValue.setText("—");
        velocityValue.setText("—");
        speedValue.setText("—");
        accelerationValue.setText("—");
        distanceValue.setText("—");
    }
}