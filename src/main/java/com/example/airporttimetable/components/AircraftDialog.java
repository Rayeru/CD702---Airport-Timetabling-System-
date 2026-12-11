package com.example.airporttimetable.components;

import com.example.airporttimetable.models.Aircraft;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.Optional;

public final class AircraftDialog {
    private AircraftDialog() {
    }

    public static Optional<Aircraft> show(Window owner, Aircraft existing) {
        boolean editing = existing != null;

        Stage stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle(editing ? "Edit aircraft" : "Add aircraft");
        stage.setResizable(false);

        Label title = new Label(editing ? "Edit aircraft " + existing.getAircraftId() : "Add aircraft");
        title.setStyle("-fx-font-size:18px; -fx-font-weight:bold;");
        Label sub = new Label("Aircraft are assigned to flights in the timetable.");
        sub.getStyleClass().add("muted");

        TextField model = input("e.g. Airbus A320");

        ComboBox<String> status = new ComboBox<>(
                FXCollections.observableArrayList("ACTIVE", "DORMANT"));
        status.setValue("In service");
        status.setMaxWidth(Double.MAX_VALUE);
        status.getStyleClass().add("input");

        if (editing) {
            model.setText(existing.getModel());
            status.setValue(existing.getStatus());
        }

        Label error = new Label();
        error.setStyle("-fx-text-fill:#b91c1c;");
        error.setVisible(false);
        error.setManaged(false);

        Aircraft[] result = new Aircraft[1];

        Button cancel = Ui.outlineButton("Cancel");
        cancel.setOnAction(e -> stage.close());

        Button save = Ui.primaryButton(editing ? "Save changes" : "Add aircraft");
        save.setOnAction(e -> {
            String modelText = model.getText().trim();
            if (modelText.isEmpty()) {
                error.setText("Model is required.");
                error.setVisible(true);
                error.setManaged(true);
                return;
            }
            int id = editing ? existing.getAircraftId() : 0;
            result[0] = new Aircraft(id, modelText, status.getValue());
            stage.close();
        });

        HBox buttons = new HBox(8, cancel, save);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(16,
                new VBox(4, title, sub),
                Ui.field("Model", model),
                Ui.field("Status", status),
                error,
                buttons);
        root.setPadding(new Insets(24));
        root.setPrefWidth(420);
        root.setStyle("-fx-background-color:white;");

        Scene scene = new Scene(root);
        if (owner != null && owner.getScene() != null) {
            scene.getStylesheets().addAll(owner.getScene().getStylesheets());
        }
        stage.setScene(scene);
        stage.showAndWait();

        return Optional.ofNullable(result[0]);
    }

    private static TextField input(String prompt) {
        TextField t = new TextField();
        t.setPromptText(prompt);
        t.getStyleClass().add("input");
        return t;
    }
}