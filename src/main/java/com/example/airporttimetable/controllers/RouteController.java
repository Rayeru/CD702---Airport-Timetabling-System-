package com.example.airporttimetable.controllers;

import com.example.airporttimetable.models.Airport;
import com.example.airporttimetable.models.Route;
import com.example.airporttimetable.services.AirportService;
import com.example.airporttimetable.services.RouteException;
import com.example.airporttimetable.services.RouteService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.SQLException;

public class RouteController {

    @FXML private ComboBox<Airport> cmbDepartureAirport;
    @FXML private ComboBox<Airport> cmbArrivalAirport;

    @FXML private TableView<Route> routeTable;
    @FXML private TableColumn<Route, Integer> colId;
    @FXML private TableColumn<Route, String> colDeparture;
    @FXML private TableColumn<Route, String> colArrival;

    private final RouteService routeService = new RouteService();
    private final AirportService airportService = new AirportService();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("routeId"));
        colDeparture.setCellValueFactory(new PropertyValueFactory<>("departureCode"));
        colArrival.setCellValueFactory(new PropertyValueFactory<>("arrivalCode"));

        routeTable.getSelectionModel().selectedItemProperty().addListener((obs, old, r) -> {
            if (r != null) fillForm(r);
        });

        loadAirports();
        loadRoutes();
    }

    @FXML
    private void addRoute() {
        if (!inputValid()) return;
        try {
            routeService.addRoute(cmbDepartureAirport.getValue().getAirportId(),
                    cmbArrivalAirport.getValue().getAirportId());
            clearFields();
            loadRoutes();
        } catch (RouteException e) {
            showWarning(e.getMessage());
        } catch (SQLException e) {
            showError("Could not add route", e);
        }
    }

    @FXML
    private void updateRoute() {
        Route selected = routeTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showWarning("Select a route in the table first."); return; }
        if (!inputValid()) return;
        try {
            routeService.updateRoute(selected.getRouteId(),
                    cmbDepartureAirport.getValue().getAirportId(),
                    cmbArrivalAirport.getValue().getAirportId());
            loadRoutes();
        } catch (RouteException e) {
            showWarning(e.getMessage());
        } catch (SQLException e) {
            showError("Could not update route", e);
        }
    }

    @FXML
    private void deleteRoute() {
        Route selected = routeTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showWarning("Select a route in the table first."); return; }
        try {
            routeService.deleteRoute(selected.getRouteId());
            clearFields();
            loadRoutes();
        } catch (RouteException e) {
            showWarning(e.getMessage());
        } catch (SQLException e) {
            showError("Could not delete route", e);
        }
    }

    // helpers
    private boolean inputValid() {
        if (cmbDepartureAirport.getValue() == null || cmbArrivalAirport.getValue() == null) {
            showWarning("Choose both a departure and an arrival airport.");
            return false;
        }
        return true;
    }

    private void fillForm(Route r) {
        cmbDepartureAirport.getItems().stream()
                .filter(a -> a.getAirportId() == r.getDepartureAirportId())
                .findFirst().ifPresent(cmbDepartureAirport::setValue);
        cmbArrivalAirport.getItems().stream()
                .filter(a -> a.getAirportId() == r.getArrivalAirportId())
                .findFirst().ifPresent(cmbArrivalAirport::setValue);
    }

    private void loadAirports() {
        try {
            var airports = FXCollections.observableArrayList(airportService.getAllAirports());
            cmbDepartureAirport.setItems(airports);
            cmbArrivalAirport.setItems(airports);
        } catch (SQLException e) {
            showError("Could not load airports", e);
        }
    }

    private void loadRoutes() {
        try {
            routeTable.setItems(FXCollections.observableArrayList(routeService.getAllRoutes()));
        } catch (SQLException e) {
            showError("Could not load routes", e);
        }
    }

    private void clearFields() {
        cmbDepartureAirport.setValue(null);
        cmbArrivalAirport.setValue(null);
        routeTable.getSelectionModel().clearSelection();
    }

    private void showWarning(String msg) {
        new Alert(Alert.AlertType.WARNING, msg).showAndWait();
    }

    private void showError(String msg, Exception e) {
        e.printStackTrace();
        new Alert(Alert.AlertType.ERROR, msg + ":\n" + e.getMessage()).showAndWait();
    }
}