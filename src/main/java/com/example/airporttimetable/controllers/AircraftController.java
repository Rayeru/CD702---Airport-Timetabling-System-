package com.example.airporttimetable.controllers;

import com.example.airporttimetable.models.Aircraft;
import com.example.airporttimetable.services.AircraftService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.SQLException;

public class AircraftController {

    @FXML private TextField txtAircraftModel;
    @FXML private ComboBox<String> cmbStatus;
    @FXML private TableView<Aircraft> aircraftTable;
    @FXML private TableColumn<Aircraft, Integer> colId;
    @FXML private TableColumn<Aircraft, String> colModel;
    @FXML private TableColumn<Aircraft, String> colStatus;

    private final AircraftService aircraftService = new AircraftService();

    @FXML
    public void initialize() {
        cmbStatus.getItems().addAll("ACTIVE", "DORMANT");

        colId.setCellValueFactory(new PropertyValueFactory<>("aircraftId"));
        colModel.setCellValueFactory(new PropertyValueFactory<>("model"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        // Selecting a row fills the form so it can be edited
        aircraftTable.getSelectionModel().selectedItemProperty().addListener((obs, old, a) -> {
            if (a != null) {
                txtAircraftModel.setText(a.getModel());
                cmbStatus.setValue(a.getStatus());
            }
        });

        loadAircraft();
    }

    @FXML
    private void addAircraft() {
        if (!inputValid()) return;
        try {
            aircraftService.addAircraft(txtAircraftModel.getText().trim(), cmbStatus.getValue());
            clearFields();
            loadAircraft();
        } catch (SQLException e) {
            showError("Could not add aircraft", e);
        }
    }

    @FXML
    private void updateAircraft() {
        Aircraft selected = aircraftTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showWarning("Select an aircraft in the table first."); return; }
        if (!inputValid()) return;
        try {
            aircraftService.updateAircraft(selected.getAircraftId(),
                    txtAircraftModel.getText().trim(), cmbStatus.getValue());
            loadAircraft();
        } catch (SQLException e) {
            showError("Could not update aircraft", e);
        }
    }

    @FXML
    private void deleteAircraft() {
        Aircraft selected = aircraftTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showWarning("Select an aircraft in the table first."); return; }
        try {
            aircraftService.deleteAircraft(selected.getAircraftId());
            clearFields();
            loadAircraft();
        } catch (SQLException e) {
            showError("Could not delete aircraft (is it assigned to a flight?)", e);
        }
    }

    private void loadAircraft() {
        try {
            aircraftTable.setItems(FXCollections.observableArrayList(aircraftService.getAllAircraft()));
        } catch (SQLException e) {
            showError("Could not load aircraft", e);
        }
    }

    private boolean inputValid() {
        if (txtAircraftModel.getText().isBlank() || cmbStatus.getValue() == null) {
            showWarning("Enter a model and choose a status.");
            return false;
        }
        return true;
    }

    private void clearFields() {
        txtAircraftModel.clear();
        cmbStatus.setValue(null);
        aircraftTable.getSelectionModel().clearSelection();
    }

    private void showWarning(String msg) {
        new Alert(Alert.AlertType.WARNING, msg).showAndWait();
    }

    private void showError(String msg, Exception e) {
        e.printStackTrace();
        new Alert(Alert.AlertType.ERROR, msg + ":\n" + e.getMessage()).showAndWait();
    }
}