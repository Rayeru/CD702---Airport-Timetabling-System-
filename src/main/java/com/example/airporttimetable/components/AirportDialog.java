package com.example.airporttimetable.components;

import com.example.airporttimetable.models.Airport;
import com.example.airporttimetable.services.AirportService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.sql.SQLException;

public final class AirportDialog {
    private AirportDialog() {
    }

    public static boolean show(Window owner, AirportService service, Airport existing) {
        boolean editing = existing != null;

        Stage stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle(editing ? "Edit Airport" : "Add Airport");
        stage.setResizable(false);

        Label title = new Label(editing ? "Edit Airport " + existing.getCode() : "Add Airport");
        title.setStyle("-fx-font-size:18px; -fx-font-weight:bold;");
        Label sub = new Label("Airports are used by routes and airport slots.");
        sub.getStyleClass().add("muted");

        TextField code = input("e.g. LHR");
        TextField name = input("e.g. London Heathrow");
        TextField location = input("e.g. London, United Kingdom");

        if (editing) {
            code.setText(existing.getCode());
            name.setText(existing.getName());
            location.setText(existing.getLocation());
        }

        Label error = new Label();
        error.setWrapText(true);
        error.setMaxWidth(430);
        error.setStyle("-fx-text-fill:#b91c1c;");
        error.setVisible(false);
        error.setManaged(false);

        boolean[] saved = {false};

        Button cancel = Ui.outlineButton("Cancel");
        cancel.setOnAction(e -> stage.close());

        Button save = Ui.primaryButton(editing ? "Save Changes" : "Add Airport");
        save.setOnAction(e -> {
            // reset any previous error state
            for (TextField f : new TextField[]{code, name, location}) {
                f.getStyleClass().remove("input-error");
            }
            error.setVisible(false);
            error.setManaged(false);

            String codeText = code.getText().trim().toUpperCase();
            String nameText = name.getText().trim();
            String locationText = location.getText().trim();

            if (!codeText.matches("[A-Z]{3}")) {
                fail(error, code, "Airport code must be exactly 3 letters, for example LHR.");
                return;
            }
            if (nameText.isEmpty()) {
                fail(error, name, "Airport name is required.");
                return;
            }
            if (locationText.isEmpty()) {
                fail(error, location, "Location is required.");
                return;
            }

            try {
                boolean codeChanged = !editing || !existing.getCode().equalsIgnoreCase(codeText);
                if (codeChanged && service.codeExists(codeText)) {
                    fail(error, code, "An airport with code " + codeText + " already exists.");
                    return;
                }
                if (editing) {
                    service.updateAirport(existing.getAirportId(), codeText, nameText, locationText);
                } else {
                    service.addAirport(codeText, nameText, locationText);
                }
                saved[0] = true;
                stage.close();
            } catch (SQLException ex) {
                ex.printStackTrace();
                error.setText("Database error: " + ex.getMessage());
                error.setVisible(true);
                error.setManaged(true);
            }
        });

        HBox buttons = new HBox(8, cancel, save);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(16,
                new VBox(4, title, sub),
                Ui.field("Airport Code", code),
                Ui.field("Airport Name", name),
                Ui.field("Location", location),
                error,
                buttons);
        root.setPadding(new Insets(24));
        root.setPrefWidth(440);
        root.setStyle("-fx-background-color:white;");

        Scene scene = new Scene(root);
        if (owner != null && owner.getScene() != null) {
            scene.getStylesheets().addAll(owner.getScene().getStylesheets());
        }
        stage.setScene(scene);
        stage.showAndWait();

        return saved[0];
    }

    private static TextField input(String prompt) {
        TextField t = new TextField();
        t.setPromptText(prompt);
        t.getStyleClass().add("input");
        return t;
    }

    private static void fail(Label error, TextField field, String message) {
        field.getStyleClass().add("input-error");
        error.setText(message);
        error.setVisible(true);
        error.setManaged(true);
        field.requestFocus();
    }
}