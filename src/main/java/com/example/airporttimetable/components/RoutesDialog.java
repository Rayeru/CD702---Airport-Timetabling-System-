package com.example.airporttimetable.components;

import com.example.airporttimetable.models.Airport;
import com.example.airporttimetable.models.Route;
import com.example.airporttimetable.services.AirportService;
import com.example.airporttimetable.services.RouteException;
import com.example.airporttimetable.services.RouteService;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.sql.SQLException;
import java.util.List;

public final class RoutesDialog {
    private RoutesDialog() {
    }

    /** Returns true if a route was saved, so the caller knows to reload. */
    public static boolean show(Window owner, RouteService service,
                               AirportService airportService, Route existing) {
        boolean editing = existing != null;

        List<Airport> airportList;
        try {
            airportList = airportService.getAllAirports();
        } catch (SQLException ex) {
            ex.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Could not load airports:\n" + ex.getMessage()).showAndWait();
            return false;
        }

        Stage stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle(editing ? "Edit route" : "Add route");
        stage.setResizable(false);

        Label title = new Label(editing ? "Edit route " + existing.getRouteId() : "Add route");
        title.setStyle("-fx-font-size:18px; -fx-font-weight:bold;");
        Label sub = new Label("A route connects two different airports. Flights operate on routes.");
        sub.getStyleClass().add("muted");

        ComboBox<Airport> origin = airportCombo(airportList, "Select origin");
        ComboBox<Airport> destination = airportCombo(airportList, "Select destination");

        if (editing) {
            airportList.stream().filter(a -> a.getAirportId() == existing.getDepartureAirportId())
                    .findFirst().ifPresent(origin::setValue);
            airportList.stream().filter(a -> a.getAirportId() == existing.getArrivalAirportId())
                    .findFirst().ifPresent(destination::setValue);
        }

        Label error = new Label();
        error.setWrapText(true);
        error.setMaxWidth(380);
        error.setStyle("-fx-text-fill:#b91c1c;");
        error.setVisible(false);
        error.setManaged(false);

        boolean[] saved = {false};

        Button cancel = Ui.outlineButton("Cancel");
        cancel.setOnAction(e -> stage.close());

        Button save = Ui.primaryButton(editing ? "Save changes" : "Add route");
        save.setOnAction(e -> {
            if (origin.getValue() == null || destination.getValue() == null) {
                showError(error, "Please select an origin and a destination airport.");
                return;
            }
            try {
                int from = origin.getValue().getAirportId();
                int to = destination.getValue().getAirportId();
                if (editing) {
                    service.updateRoute(existing.getRouteId(), from, to);
                } else {
                    service.addRoute(from, to);
                }
                saved[0] = true;
                stage.close();
            } catch (RouteException ex) {
                showError(error, ex.getMessage());
            } catch (SQLException ex) {
                ex.printStackTrace();
                showError(error, "Database error: " + ex.getMessage());
            }
        });

        HBox buttons = new HBox(8, cancel, save);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox originBox = Ui.field("Origin", origin);
        VBox destinationBox = Ui.field("Destination", destination);
        HBox.setHgrow(originBox, Priority.ALWAYS);
        HBox.setHgrow(destinationBox, Priority.ALWAYS);

        VBox root = new VBox(16,
                new VBox(4, title, sub),
                new HBox(12, originBox, destinationBox),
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

    private static ComboBox<Airport> airportCombo(List<Airport> airports, String prompt) {
        ComboBox<Airport> box = new ComboBox<>(FXCollections.observableArrayList(airports));
        box.setPromptText(prompt);
        box.setMaxWidth(Double.MAX_VALUE);
        box.getStyleClass().add("input");
        return box;
    }

    private static void showError(Label error, String message) {
        error.setText(message);
        error.setVisible(true);
        error.setManaged(true);
    }
}