package com.example.airporttimetable.components;

import com.example.airporttimetable.models.Aircraft;
import com.example.airporttimetable.models.Flight;
import com.example.airporttimetable.models.RouteOption;
import com.example.airporttimetable.services.FlightConflictException;
import com.example.airporttimetable.services.FlightService;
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

public final class FlightDialog {
    private FlightDialog() {
    }

    /** Returns true if a flight was saved, so the caller knows to reload. */
    public static boolean show(Window owner, FlightService service, Flight existing) {
        boolean editing = existing != null;

        List<Aircraft> aircraftList;
        List<RouteOption> routeList;
        try {
            aircraftList = service.getActiveAircraft();
            routeList = service.getRouteOptions();
        } catch (SQLException ex) {
            ex.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Could not load aircraft and routes:\n" + ex.getMessage())
                    .showAndWait();
            return false;
        }

        Stage stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle(editing ? "Edit flight" : "New flight");
        stage.setResizable(false);

        Label title = new Label(editing ? "Edit flight " + existing.getFlightNumber() : "New flight");
        title.setStyle("-fx-font-size:18px; -fx-font-weight:bold;");
        Label sub = new Label("Only active aircraft can be assigned to a flight.");
        sub.getStyleClass().add("muted");

        TextField number = new TextField();
        number.setPromptText("e.g. BA100");
        number.getStyleClass().add("input");

        ComboBox<Aircraft> aircraft = new ComboBox<>(FXCollections.observableArrayList(aircraftList));
        aircraft.setPromptText("Select an aircraft");
        aircraft.setMaxWidth(Double.MAX_VALUE);
        aircraft.getStyleClass().add("input");

        ComboBox<RouteOption> route = new ComboBox<>(FXCollections.observableArrayList(routeList));
        route.setPromptText("Select a route");
        route.setMaxWidth(Double.MAX_VALUE);
        route.getStyleClass().add("input");

        ComboBox<String> status = new ComboBox<>(
                FXCollections.observableArrayList("SCHEDULED", "DEPARTED", "CANCELLED"));
        status.setValue("SCHEDULED");
        status.setMaxWidth(Double.MAX_VALUE);
        status.getStyleClass().add("input");

        DatePicker depDate = new DatePicker();
        TextField depTime = timeField();
        DatePicker arrDate = new DatePicker();
        TextField arrTime = timeField();
        depDate.setMaxWidth(Double.MAX_VALUE);
        arrDate.setMaxWidth(Double.MAX_VALUE);

        if (editing) {
            number.setText(existing.getFlightNumber());
            aircraftList.stream().filter(a -> a.getAircraftId() == existing.getAircraftId())
                    .findFirst().ifPresent(aircraft::setValue);
            routeList.stream().filter(r -> r.getRouteId() == existing.getRouteId())
                    .findFirst().ifPresent(route::setValue);
            status.setValue(existing.getStatus());
            depDate.setValue(existing.getDepartureTime().toLocalDate());
            depTime.setText(existing.getDepartureTime().toLocalTime().toString());
            arrDate.setValue(existing.getArrivalTime().toLocalDate());
            arrTime.setText(existing.getArrivalTime().toLocalTime().toString());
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

        Button save = Ui.primaryButton(editing ? "Save changes" : "Add flight");
        save.setOnAction(e -> {
            String numberText = number.getText().trim().toUpperCase();
            if (numberText.isEmpty()) {
                showError(error, "Flight number is required.");
                return;
            }
            if (aircraft.getValue() == null) {
                showError(error, "Please select an active aircraft.");
                return;
            }
            if (route.getValue() == null) {
                showError(error, "Please select a route.");
                return;
            }
            if (depDate.getValue() == null || arrDate.getValue() == null) {
                showError(error, "Please choose departure and arrival dates.");
                return;
            }

            LocalDateTime departure;
            LocalDateTime arrival;
            try {
                departure = LocalDateTime.of(depDate.getValue(), LocalTime.parse(depTime.getText().trim()));
                arrival = LocalDateTime.of(arrDate.getValue(), LocalTime.parse(arrTime.getText().trim()));
            } catch (DateTimeParseException ex) {
                showError(error, "Enter times as HH:mm, for example 08:30.");
                return;
            }

            try {
                int aircraftId = aircraft.getValue().getAircraftId();
                int routeId = route.getValue().getRouteId();
                if (editing) {
                    service.updateFlight(existing.getFlightId(), numberText, aircraftId, routeId,
                            departure, arrival, status.getValue());
                } else {
                    service.addFlight(numberText, aircraftId, routeId,
                            departure, arrival, status.getValue());
                }
                saved[0] = true;
                stage.close();
            } catch (FlightConflictException ex) {
                showError(error, ex.getMessage());
            } catch (SQLException ex) {
                ex.printStackTrace();
                showError(error, "Database error: " + ex.getMessage());
            }
        });

        HBox buttons = new HBox(8, cancel, save);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox numberBox = Ui.field("Flight number", number);
        VBox statusBox = Ui.field("Status", status);
        HBox.setHgrow(numberBox, Priority.ALWAYS);
        HBox.setHgrow(statusBox, Priority.ALWAYS);

        VBox depDateBox = Ui.field("Departure date", depDate);
        VBox depTimeBox = Ui.field("Departure time", depTime);
        VBox arrDateBox = Ui.field("Arrival date", arrDate);
        VBox arrTimeBox = Ui.field("Arrival time", arrTime);
        HBox.setHgrow(depDateBox, Priority.ALWAYS);
        HBox.setHgrow(arrDateBox, Priority.ALWAYS);

        VBox root = new VBox(16,
                new VBox(4, title, sub),
                new HBox(12, numberBox, statusBox),
                Ui.field("Aircraft", aircraft),
                Ui.field("Route", route),
                new HBox(12, depDateBox, depTimeBox),
                new HBox(12, arrDateBox, arrTimeBox),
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