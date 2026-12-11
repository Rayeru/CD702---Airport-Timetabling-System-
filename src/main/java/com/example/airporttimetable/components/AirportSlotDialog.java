package com.example.airporttimetable.components;

import com.example.airporttimetable.models.AirportSlot;
import com.example.airporttimetable.models.FlightOption;
import com.example.airporttimetable.services.AirportSlotService;
import com.example.airporttimetable.services.SlotConflictException;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

public final class AirportSlotDialog {
    private AirportSlotDialog() {
    }

    /** Returns true if a slot was saved, so the caller knows to reload. */
    public static boolean show(Window owner, AirportSlotService service, AirportSlot existing) {
        boolean editing = existing != null;

        List<FlightOption> flightOptions;
        try {
            flightOptions = service.getFlightOptions();
        } catch (SQLException ex) {
            ex.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Could not load flights:\n" + ex.getMessage()).showAndWait();
            return false;
        }

        Stage stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle(editing ? "Edit slot" : "Add slot");
        stage.setResizable(false);

        Label title = new Label(editing ? "Edit slot " + existing.getSlotId() : "Add slot");
        title.setStyle("-fx-font-size:18px; -fx-font-weight:bold;");
        Label sub = new Label("A departure slot is at the flight's origin, an arrival slot at its destination.");
        sub.getStyleClass().add("muted");

        // Displays FlightOption.toString(): "BA100 (LHR → CDG)"
        ComboBox<FlightOption> flight = new ComboBox<>(FXCollections.observableArrayList(flightOptions));
        flight.setPromptText("Select a flight");
        flight.setMaxWidth(Double.MAX_VALUE);
        flight.getStyleClass().add("input");

        ComboBox<String> type = new ComboBox<>(FXCollections.observableArrayList("DEPARTURE", "ARRIVAL"));
        type.setValue("DEPARTURE");
        type.setMaxWidth(Double.MAX_VALUE);
        type.getStyleClass().add("input");

        DatePicker startDate = new DatePicker();
        TextField startTime = timeField();
        DatePicker endDate = new DatePicker();
        TextField endTime = timeField();
        startDate.setMaxWidth(Double.MAX_VALUE);
        endDate.setMaxWidth(Double.MAX_VALUE);

        if (editing) {
            flightOptions.stream()
                    .filter(f -> f.getFlightId() == existing.getFlightId())
                    .findFirst().ifPresent(flight::setValue);
            type.setValue(existing.getSlotType());
            startDate.setValue(existing.getStartTime().toLocalDate());
            startTime.setText(existing.getStartTime().toLocalTime().toString());
            endDate.setValue(existing.getEndTime().toLocalDate());
            endTime.setText(existing.getEndTime().toLocalTime().toString());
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

        Button save = Ui.primaryButton(editing ? "Save changes" : "Add slot");
        save.setOnAction(e -> {
            FlightOption chosen = flight.getValue();
            if (chosen == null) {
                showError(error, "Please select a flight.");
                return;
            }
            if (startDate.getValue() == null || endDate.getValue() == null) {
                showError(error, "Please choose a start and end date.");
                return;
            }

            LocalDateTime start;
            LocalDateTime end;
            try {
                start = LocalDateTime.of(startDate.getValue(), LocalTime.parse(startTime.getText().trim()));
                end = LocalDateTime.of(endDate.getValue(), LocalTime.parse(endTime.getText().trim()));
            } catch (DateTimeParseException ex) {
                showError(error, "Enter times as HH:mm, for example 08:30.");
                return;
            }

            try {
                String slotType = type.getValue();
                int airportId = service.getSlotAirportId(chosen.getFlightId(), slotType);
                if (editing) {
                    service.updateSlot(existing.getSlotId(), airportId, chosen.getFlightId(), slotType, start, end);
                } else {
                    service.addSlot(airportId, chosen.getFlightId(), slotType, start, end);
                }
                saved[0] = true;
                stage.close();
            } catch (SlotConflictException ex) {
                showError(error, ex.getMessage());
            } catch (SQLException ex) {
                ex.printStackTrace();
                showError(error, "Database error: " + ex.getMessage());
            }
        });

        HBox buttons = new HBox(8, cancel, save);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox startBox = Ui.field("Start date", startDate);
        VBox startTimeBox = Ui.field("Start time", startTime);
        VBox endBox = Ui.field("End date", endDate);
        VBox endTimeBox = Ui.field("End time", endTime);
        HBox.setHgrow(startBox, Priority.ALWAYS);
        HBox.setHgrow(endBox, Priority.ALWAYS);

        VBox root = new VBox(16,
                new VBox(4, title, sub),
                Ui.field("Flight", flight),
                Ui.field("Slot type", type),
                new HBox(12, startBox, startTimeBox),
                new HBox(12, endBox, endTimeBox),
                error,
                buttons);
        root.setPadding(new Insets(24));
        root.setPrefWidth(480);
        root.setStyle("-fx-background-color:white;");

        Scene scene = new Scene(root);
        if (owner != null && owner.getScene() != null) {
            scene.getStylesheets().addAll(owner.getScene().getStylesheets());
        }
        stage.setScene(scene);
        stage.showAndWait();

        return saved[0];
    }

    private static TextField timeField() {
        TextField t = new TextField();
        t.setPromptText("HH:mm");
        t.setPrefWidth(90);
        t.getStyleClass().add("input");
        return t;
    }

    private static void showError(Label error, String message) {
        error.setText(message);
        error.setVisible(true);
        error.setManaged(true);
    }
}