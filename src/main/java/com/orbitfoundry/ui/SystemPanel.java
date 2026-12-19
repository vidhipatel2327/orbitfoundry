package com.orbitfoundry.ui;

import com.orbitfoundry.model.CelestialBody;
import com.orbitfoundry.physics.GravityEngine;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Displays live system telemetry, numerical energy analysis,
 * and the OrbitFoundry event log.
 */
public class SystemPanel extends VBox {

    private static final int MAX_EVENTS = 40;

    private final Label bodyCountValue;
    private final Label totalMassValue;
    private final Label kineticEnergyValue;
    private final Label potentialEnergyValue;
    private final Label totalEnergyValue;
    private final Label energyDriftValue;
    private final Label elapsedTimeValue;

    private final VBox eventContainer;

    private Double referenceEnergy;

    public SystemPanel() {
        setPadding(new Insets(16));
        setSpacing(10);
        setMinWidth(0);
        setMaxWidth(Double.MAX_VALUE);

        setStyle("-fx-background-color: #0B1120;");

        Label telemetryHeading = createHeading("SYSTEM TELEMETRY");

        bodyCountValue = createValue();
        totalMassValue = createValue();
        kineticEnergyValue = createValue();
        potentialEnergyValue = createValue();
        totalEnergyValue = createValue();
        energyDriftValue = createValue();
        elapsedTimeValue = createValue();

        getChildren().addAll(
                telemetryHeading,
                createField("BODY COUNT", bodyCountValue),
                createField("TOTAL MASS", totalMassValue),
                createField("KINETIC ENERGY", kineticEnergyValue),
                createField("POTENTIAL ENERGY", potentialEnergyValue),
                createField("TOTAL ENERGY", totalEnergyValue),
                createField("ENERGY DRIFT", energyDriftValue),
                createField("ELAPSED TIME", elapsedTimeValue));

        Label eventHeading = createHeading("EVENT LOG");

        eventContainer = new VBox(5);
        eventContainer.setFillWidth(true);

        ScrollPane eventScroll = new ScrollPane(eventContainer);
        eventScroll.setFitToWidth(true);
        eventScroll.setMinHeight(100);
        eventScroll.setPrefHeight(180);
        eventScroll.setMaxHeight(Double.MAX_VALUE);
        eventScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        eventScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);

        eventScroll.setStyle(
                "-fx-background: #0B1120;" +
                        "-fx-background-color: #0B1120;" +
                        "-fx-border-color: #1E293B;");

        VBox.setVgrow(eventScroll, Priority.ALWAYS);

        getChildren().addAll(eventHeading, eventScroll);

        update(List.of(), 0.0);
    }

    public void update(List<CelestialBody> bodies, double elapsedSeconds) {
        bodyCountValue.setText(Integer.toString(bodies.size()));

        double totalMass = 0.0;

        for (CelestialBody body : bodies) {
            totalMass += body.getMass();
        }

        double kineticEnergy = GravityEngine.calculateTotalKineticEnergy(bodies);
        double potentialEnergy = GravityEngine.calculateTotalPotentialEnergy(bodies);
        double totalEnergy = kineticEnergy + potentialEnergy;

        if (referenceEnergy == null && !bodies.isEmpty() && totalEnergy != 0.0) {
            referenceEnergy = totalEnergy;
        }

        bodyCountValue.setText(Integer.toString(bodies.size()));
        totalMassValue.setText(String.format("%.5e kg", totalMass));
        kineticEnergyValue.setText(String.format("%.5e J", kineticEnergy));
        potentialEnergyValue.setText(String.format("%.5e J", potentialEnergy));
        totalEnergyValue.setText(String.format("%.5e J", totalEnergy));

        if (referenceEnergy == null || referenceEnergy == 0.0) {
            energyDriftValue.setText("—");
        } else {
            double drift = (totalEnergy - referenceEnergy)
                    / Math.abs(referenceEnergy) * 100.0;

            energyDriftValue.setText(String.format("%+.6f %%", drift));
        }

        elapsedTimeValue.setText(
                String.format("%.2f days", elapsedSeconds / 86_400.0));
    }

    /**
     * Starts a fresh energy-conservation measurement.
     */
    public void resetEnergyReference() {
        referenceEnergy = null;
    }

    public void addEvent(String message) {
        Label event = new Label("• " + message);

        event.setWrapText(true);
        event.setMaxWidth(Double.MAX_VALUE);

        event.setStyle(
                "-fx-text-fill: #CBD5E1;" +
                        "-fx-font-size: 10px;" +
                        "-fx-padding: 6 4;" +
                        "-fx-border-color: #172033;" +
                        "-fx-border-width: 0 0 1 0;");

        eventContainer.getChildren().add(0, event);

        while (eventContainer.getChildren().size() > MAX_EVENTS) {
            eventContainer.getChildren().remove(
                    eventContainer.getChildren().size() - 1);
        }
    }

    public void clearEvents() {
        eventContainer.getChildren().clear();
    }

    private VBox createField(String title, Label value) {
        Label fieldTitle = new Label(title);

        fieldTitle.setStyle(
                "-fx-text-fill: #64748B;" +
                        "-fx-font-size: 9px;" +
                        "-fx-font-weight: bold;");

        VBox field = new VBox(3, fieldTitle, value);

        field.setStyle(
                "-fx-padding: 0 0 7 0;" +
                        "-fx-border-color: #172033;" +
                        "-fx-border-width: 0 0 1 0;");

        return field;
    }

    private Label createValue() {
        Label label = new Label();
        label.setWrapText(true);

        label.setStyle(
                "-fx-text-fill: #E2E8F0;" +
                        "-fx-font-size: 11px;");

        return label;
    }

    private Label createHeading(String text) {
        Label label = new Label(text);

        label.setStyle(
                "-fx-text-fill: #F8FAFC;" +
                        "-fx-font-size: 12px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-padding: 3 0;");

        return label;
    }
}