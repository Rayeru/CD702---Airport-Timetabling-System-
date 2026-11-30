package com.example.airporttimetable.controllers;

import com.example.airporttimetable.models.Airport;
import com.example.airporttimetable.services.AirportService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.SQLException;

public class AirportController {

    @FXML private TextField txtAirportCode;
    @FXML private TextField txtAirportName;
    @FXML private TextField txtAirportLocation;
    @FXML private TableView<Airport> airportTable;
    @FXML private TableColumn<Airport, Integer> colId;
    @FXML private TableColumn<Airport, String> colCode;
    @FXML private TableColumn<Airport, String> colName;
    @FXML private TableColumn<Airport, String> colLocation;

    private final AirportService airportService = new AirportService();

    @FXML
    public void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("airportId"));
        colCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colLocation.setCellValueFactory(new PropertyValueFactory<>("location"));

        // Selecting a row fills the form so it can be edited
        airportTable.getSelectionModel().selectedItemProperty().addListener((obs, old, a) -> {
            if (a != null) {
                txtAirportCode.setText(a.getCode());
                txtAirportName.setText(a.getName());
                txtAirportLocation.setText(a.getLocation());
            }
        });

        loadAirports();
    }

    @FXML
    private void addAirport() {
        if (!inputValid()) return;
        try {
            String code = txtAirportCode.getText().trim();
            if (airportService.codeExists(code)) {
                showWarning("An airport with code " + code.toUpperCase() + " already exists.");
                return;
            }
            airportService.addAirport(code, txtAirportName.getText().trim(),
                    txtAirportLocation.getText().trim());
            clearFields();
            loadAirports();
        } catch (SQLException e) {
            showError("Could not add airport", e);
        }
    }

    @FXML
    private void updateAirport() {
        Airport selected = airportTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showWarning("Select an airport in the table first."); return; }
        if (!inputValid()) return;
        try {
            airportService.updateAirport(selected.getAirportId(),
                    txtAirportCode.getText().trim(),
                    txtAirportName.getText().trim(),
                    txtAirportLocation.getText().trim());
            loadAirports();
        } catch (SQLException e) {
            showError("Could not update airport (is the code already used?)", e);
        }
    }

    @FXML
    private void deleteAirport() {
        Airport selected = airportTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showWarning("Select an airport in the table first."); return; }
        try {
            airportService.deleteAirport(selected.getAirportId());
            clearFields();
            loadAirports();
        } catch (SQLException e) {
            showError("Could not delete airport (is it used by a route or slot?)", e);
        }
    }

    private void loadAirports() {
        try {
            airportTable.setItems(FXCollections.observableArrayList(airportService.getAllAirports()));
        } catch (SQLException e) {
            showError("Could not load airports", e);
        }
    }

    private boolean inputValid() {
        String code = txtAirportCode.getText().trim();
        if (!code.matches("[A-Za-z]{3}")) {
            showWarning("Airport code must be exactly 3 letters (e.g. LHR).");
            return false;
        }
        if (txtAirportName.getText().isBlank() || txtAirportLocation.getText().isBlank()) {
            showWarning("Enter the airport name and location.");
            return false;
        }
        return true;
    }

    private void clearFields() {
        txtAirportCode.clear();
        txtAirportName.clear();
        txtAirportLocation.clear();
        airportTable.getSelectionModel().clearSelection();
    }

    private void showWarning(String msg) {
        new Alert(Alert.AlertType.WARNING, msg).showAndWait();
    }

    private void showError(String msg, Exception e) {
        e.printStackTrace();
        new Alert(Alert.AlertType.ERROR, msg + ":\n" + e.getMessage()).showAndWait();
    }
}