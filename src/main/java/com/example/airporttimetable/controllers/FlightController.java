package com.example.airporttimetable.controllers;

import com.example.airporttimetable.models.Aircraft;
import com.example.airporttimetable.models.Flight;
import com.example.airporttimetable.models.RouteOption;
import com.example.airporttimetable.services.FlightConflictException;
import com.example.airporttimetable.services.FlightService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

public class FlightController {

    @FXML private TextField txtFlightNumber;
    @FXML private ComboBox<Aircraft> cmbAircraft;
    @FXML private ComboBox<RouteOption> cmbRoute;
    @FXML private TextField txtDepartureTime;   // format: yyyy-MM-dd HH:mm
    @FXML private TextField txtArrivalTime;     // format: yyyy-MM-dd HH:mm
    @FXML private ComboBox<String> cmbStatus;

    @FXML private TableView<Flight> flightTable;
    @FXML private TableColumn<Flight, Integer> colId;
    @FXML private TableColumn<Flight, String> colNumber;
    @FXML private TableColumn<Flight, String> colAircraft;
    @FXML private TableColumn<Flight, String> colRoute;
    @FXML private TableColumn<Flight, String> colDeparture;
    @FXML private TableColumn<Flight, String> colArrival;
    @FXML private TableColumn<Flight, String> colStatus;

    private final FlightService flightService = new FlightService();

    @FXML
    public void initialize() {
        cmbStatus.getItems().addAll("SCHEDULED", "DEPARTED", "CANCELLED");
        cmbStatus.setValue("SCHEDULED");
        txtDepartureTime.setPromptText("yyyy-MM-dd HH:mm");
        txtArrivalTime.setPromptText("yyyy-MM-dd HH:mm");

        colId.setCellValueFactory(new PropertyValueFactory<>("flightId"));
        colNumber.setCellValueFactory(new PropertyValueFactory<>("flightNumber"));
        colAircraft.setCellValueFactory(new PropertyValueFactory<>("aircraftModel"));
        colRoute.setCellValueFactory(new PropertyValueFactory<>("routeText"));
        colDeparture.setCellValueFactory(new PropertyValueFactory<>("departureTimeText"));
        colArrival.setCellValueFactory(new PropertyValueFactory<>("arrivalTimeText"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        flightTable.getSelectionModel().selectedItemProperty().addListener((obs, old, f) -> {
            if (f != null) fillForm(f);
        });

        loadDropdowns();
        loadFlights();
    }

    @FXML
    private void addFlight() {
        LocalDateTime[] times = readInput();
        if (times == null) return;
        try {
            flightService.addFlight(txtFlightNumber.getText().trim(),
                    cmbAircraft.getValue().getAircraftId(),
                    cmbRoute.getValue().getRouteId(),
                    times[0], times[1], cmbStatus.getValue());
            clearFields();
            loadFlights();
        } catch (FlightConflictException e) {
            showWarning(e.getMessage());
        } catch (SQLException e) {
            showError("Could not add flight", e);
        }
    }

    @FXML
    private void updateFlight() {
        Flight selected = flightTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showWarning("Select a flight in the table first."); return; }
        LocalDateTime[] times = readInput();
        if (times == null) return;
        try {
            flightService.updateFlight(selected.getFlightId(),
                    txtFlightNumber.getText().trim(),
                    cmbAircraft.getValue().getAircraftId(),
                    cmbRoute.getValue().getRouteId(),
                    times[0], times[1], cmbStatus.getValue());
            loadFlights();
        } catch (FlightConflictException e) {
            showWarning(e.getMessage());
        } catch (SQLException e) {
            showError("Could not update flight", e);
        }
    }

    @FXML
    private void deleteFlight() {
        Flight selected = flightTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showWarning("Select a flight in the table first."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete flight " + selected.getFlightNumber() + " and its airport slots?");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        try {
            flightService.deleteFlight(selected.getFlightId());
            clearFields();
            loadFlights();
        } catch (SQLException e) {
            showError("Could not delete flight", e);
        }
    }

    // helpers

    // Validates the form; returns {departure, arrival} or null if something is missing/invalid.
    private LocalDateTime[] readInput() {
        if (txtFlightNumber.getText().isBlank() || cmbAircraft.getValue() == null
                || cmbRoute.getValue() == null || cmbStatus.getValue() == null) {
            showWarning("Enter a flight number and choose an aircraft, route and status.");
            return null;
        }
        try {
            LocalDateTime dep = LocalDateTime.parse(txtDepartureTime.getText().trim(), Flight.FORMAT);
            LocalDateTime arr = LocalDateTime.parse(txtArrivalTime.getText().trim(), Flight.FORMAT);
            return new LocalDateTime[]{dep, arr};
        } catch (DateTimeParseException e) {
            showWarning("Enter times as yyyy-MM-dd HH:mm (e.g. 2026-12-01 08:00).");
            return null;
        }
    }

    private void fillForm(Flight f) {
        txtFlightNumber.setText(f.getFlightNumber());
        cmbAircraft.getItems().stream().filter(a -> a.getAircraftId() == f.getAircraftId())
                .findFirst().ifPresent(cmbAircraft::setValue);
        cmbRoute.getItems().stream().filter(r -> r.getRouteId() == f.getRouteId())
                .findFirst().ifPresent(cmbRoute::setValue);
        txtDepartureTime.setText(f.getDepartureTimeText());
        txtArrivalTime.setText(f.getArrivalTimeText());
        cmbStatus.setValue(f.getStatus());
    }

    private void loadDropdowns() {
        try {
            cmbAircraft.setItems(FXCollections.observableArrayList(flightService.getActiveAircraft()));
            cmbRoute.setItems(FXCollections.observableArrayList(flightService.getRouteOptions()));
        } catch (SQLException e) {
            showError("Could not load aircraft/routes", e);
        }
    }

    private void loadFlights() {
        try {
            flightTable.setItems(FXCollections.observableArrayList(flightService.getAllFlights()));
        } catch (SQLException e) {
            showError("Could not load flights", e);
        }
    }

    private void clearFields() {
        txtFlightNumber.clear();
        cmbAircraft.setValue(null);
        cmbRoute.setValue(null);
        txtDepartureTime.clear();
        txtArrivalTime.clear();
        cmbStatus.setValue("SCHEDULED");
        flightTable.getSelectionModel().clearSelection();
    }

    private void showWarning(String msg) {
        new Alert(Alert.AlertType.WARNING, msg).showAndWait();
    }

    private void showError(String msg, Exception e) {
        e.printStackTrace();
        new Alert(Alert.AlertType.ERROR, msg + ":\n" + e.getMessage()).showAndWait();
    }
}