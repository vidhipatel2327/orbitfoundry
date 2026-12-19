package com.orbitfoundry.ui;

import com.orbitfoundry.model.CelestialBody;

import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Scrollable sidebar containing every celestial body
 * in the active simulation.
 */
public class BodyListPanel extends VBox {

        private final VBox bodyContainer;

        private final Map<CelestialBody, Button> bodyButtons = new HashMap<>();

        private Consumer<CelestialBody> selectionHandler;

        private CelestialBody selectedBody;
        private Button selectedButton;

        public BodyListPanel() {

                setPrefWidth(210);
                setMinWidth(175);
                setMaxWidth(240);

                setPadding(
                                new Insets(18));

                setSpacing(12);

                setStyle(
                                "-fx-background-color: #0B1120;" +
                                                "-fx-border-color: #1E293B;" +
                                                "-fx-border-width: 0 1 0 0;");

                Label heading = new Label("CELESTIAL BODIES");

                heading.setStyle(
                                "-fx-text-fill: #F8FAFC;" +
                                                "-fx-font-size: 13px;" +
                                                "-fx-font-weight: bold;");

                Label subtitle = new Label("SIMULATION OBJECTS");

                subtitle.setStyle(
                                "-fx-text-fill: #64748B;" +
                                                "-fx-font-size: 9px;" +
                                                "-fx-font-weight: bold;");

                bodyContainer = new VBox(5);

                bodyContainer.setFillWidth(true);

                ScrollPane scrollPane = new ScrollPane(
                                bodyContainer);

                scrollPane.setFitToWidth(true);

                scrollPane.setHbarPolicy(
                                ScrollPane.ScrollBarPolicy.NEVER);

                scrollPane.setVbarPolicy(
                                ScrollPane.ScrollBarPolicy.AS_NEEDED);

                scrollPane.setStyle(
                                "-fx-background: #0B1120;" +
                                                "-fx-background-color: #0B1120;" +
                                                "-fx-border-color: transparent;");

                VBox.setVgrow(
                                scrollPane,
                                Priority.ALWAYS);

                getChildren().addAll(
                                heading,
                                subtitle,
                                scrollPane);
        }

        public void setBodies(
                        List<CelestialBody> bodies) {

                bodyContainer
                                .getChildren()
                                .clear();

                bodyButtons.clear();

                selectedBody = null;
                selectedButton = null;

                for (CelestialBody body : bodies) {

                        Button button = createBodyButton(body);

                        bodyButtons.put(
                                        body,
                                        button);

                        bodyContainer
                                        .getChildren()
                                        .add(button);
                }
        }

        public void setOnBodySelected(
                        Consumer<CelestialBody> handler) {

                selectionHandler = handler;
        }

        public CelestialBody getSelectedBody() {
                return selectedBody;
        }

        public void selectBody(
                        CelestialBody body) {

                Button button = bodyButtons.get(body);

                if (button == null) {
                        return;
                }

                if (selectedButton != null) {
                        styleNormalButton(
                                        selectedButton);
                }

                selectedBody = body;
                selectedButton = button;

                styleSelectedButton(
                                button);
        }

        public void clearSelection() {

                if (selectedButton != null) {
                        styleNormalButton(
                                        selectedButton);
                }

                selectedBody = null;
                selectedButton = null;
        }

        private Button createBodyButton(
                        CelestialBody body) {

                Button button = new Button(
                                getBodySymbol(body)
                                                + "  "
                                                + body.getName());

                button.setMaxWidth(
                                Double.MAX_VALUE);

                styleNormalButton(
                                button);

                button.setOnAction(event -> {

                        selectBody(body);

                        if (selectionHandler != null) {
                                selectionHandler.accept(body);
                        }
                });

                return button;
        }

        private String getBodySymbol(
                        CelestialBody body) {

                String name = body.getName()
                                .toLowerCase();

                if (name.contains("sun")
                                || name.contains("star")) {

                        return "☀";
                }

                return "●";
        }

        private void styleNormalButton(
                        Button button) {

                button.setStyle(
                                "-fx-background-color: transparent;" +
                                                "-fx-text-fill: #CBD5E1;" +
                                                "-fx-alignment: CENTER-LEFT;" +
                                                "-fx-padding: 8 10;" +
                                                "-fx-font-size: 11px;" +
                                                "-fx-border-color: transparent;" +
                                                "-fx-border-radius: 5;" +
                                                "-fx-background-radius: 5;" +
                                                "-fx-cursor: hand;");
        }

        private void styleSelectedButton(
                        Button button) {

                button.setStyle(
                                "-fx-background-color: #172033;" +
                                                "-fx-text-fill: #38BDF8;" +
                                                "-fx-alignment: CENTER-LEFT;" +
                                                "-fx-padding: 8 10;" +
                                                "-fx-font-size: 11px;" +
                                                "-fx-font-weight: bold;" +
                                                "-fx-border-color: #334155;" +
                                                "-fx-border-radius: 5;" +
                                                "-fx-background-radius: 5;" +
                                                "-fx-cursor: hand;");
        }
}