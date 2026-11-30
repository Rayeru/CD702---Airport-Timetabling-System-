package com.example.airporttimetable.controllers;

import com.example.airporttimetable.models.Airport;
import com.example.airporttimetable.models.AirportSlot;
import com.example.airporttimetable.models.FlightOption;
import com.example.airporttimetable.services.AirportService;
import com.example.airporttimetable.services.AirportSlotService;
import com.example.airporttimetable.services.SlotConflictException;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

public class AirportSlotController {

    @FXML private ComboBox<Airport> cmbAirport;
    @FXML private ComboBox<FlightOption> cmbFlight;
    @FXML private ComboBox<String> cmbSlotType;
    @FXML private TextField txtStartTime;   // format: yyyy-MM-dd HH:mm
    @FXML private TextField txtEndTime;     // format: yyyy-MM-dd HH:mm

    @FXML private TableView<AirportSlot> slotTable;
    @FXML private TableColumn<AirportSlot, Integer> colId;
    @FXML private TableColumn<AirportSlot, String> colAirport;
    @FXML private TableColumn<AirportSlot, String> colFlight;
    @FXML private TableColumn<AirportSlot, String> colType;
    @FXML private TableColumn<AirportSlot, String> colStart;
    @FXML private TableColumn<AirportSlot, String> colEnd;

    private final AirportSlotService slotService = new AirportSlotService();
    private final AirportService airportService = new AirportService();

    @FXML
    public void initialize() {
        cmbSlotType.getItems().addAll("DEPARTURE", "ARRIVAL");
        txtStartTime.setPromptText("yyyy-MM-dd HH:mm");
        txtEndTime.setPromptText("yyyy-MM-dd HH:mm");

        colId.setCellValueFactory(new PropertyValueFactory<>("slotId"));
        colAirport.setCellValueFactory(new PropertyValueFactory<>("airportCode"));
        colFlight.setCellValueFactory(new PropertyValueFactory<>("flightNumber"));
        colType.setCellValueFactory(new PropertyValueFactory<>("slotType"));
        colStart.setCellValueFactory(new PropertyValueFactory<>("startTimeText"));
        colEnd.setCellValueFactory(new PropertyValueFactory<>("endTimeText"));

        slotTable.getSelectionModel().selectedItemProperty().addListener((obs, old, s) -> {
            if (s != null) fillForm(s);
        });

        loadDropdowns();
        loadSlots();
    }

    @FXML
    private void addSlot() {
        LocalDateTime[] times = readInput();
        if (times == null) return;
        try {
            slotService.addSlot(cmbAirport.getValue().getAirportId(),
                    cmbFlight.getValue().getFlightId(),
                    cmbSlotType.getValue(), times[0], times[1]);
            clearFields();
            loadSlots();
        } catch (SlotConflictException e) {
            showWarning(e.getMessage());
        } catch (SQLException e) {
            showError("Could not add slot", e);
        }
    }

    @FXML
    private void updateSlot() {
        AirportSlot selected = slotTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showWarning("Select a slot in the table first."); return; }
        LocalDateTime[] times = readInput();
        if (times == null) return;
        try {
            slotService.updateSlot(selected.getSlotId(),
                    cmbAirport.getValue().getAirportId(),
                    cmbFlight.getValue().getFlightId(),
                    cmbSlotType.getValue(), times[0], times[1]);
            loadSlots();
        } catch (SlotConflictException e) {
            showWarning(e.getMessage());
        } catch (SQLException e) {
            showError("Could not update slot", e);
        }
    }

    @FXML
    private void deleteSlot() {
        AirportSlot selected = slotTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showWarning("Select a slot in the table first."); return; }
        try {
            slotService.deleteSlot(selected.getSlotId());
            clearFields();
            loadSlots();
        } catch (SQLException e) {
            showError("Could not delete slot", e);
        }
    }

    // ---------- helpers ----------

    /** Validates the form; returns {start, end} or null if something is missing/invalid. */
    private LocalDateTime[] readInput() {
        if (cmbAirport.getValue() == null || cmbFlight.getValue() == null
                || cmbSlotType.getValue() == null) {
            showWarning("Choose an airport, a flight and a slot type.");
            return null;
        }
        try {
            LocalDateTime start = LocalDateTime.parse(txtStartTime.getText().trim(), AirportSlot.FORMAT);
            LocalDateTime end = LocalDateTime.parse(txtEndTime.getText().trim(), AirportSlot.FORMAT);
            return new LocalDateTime[]{start, end};
        } catch (DateTimeParseException e) {
            showWarning("Enter times as yyyy-MM-dd HH:mm (e.g. 2026-12-01 08:00).");
            return null;
        }
    }

    private void fillForm(AirportSlot s) {
        cmbAirport.getItems().stream().filter(a -> a.getAirportId() == s.getAirportId())
                .findFirst().ifPresent(cmbAirport::setValue);
        cmbFlight.getItems().stream().filter(f -> f.getFlightId() == s.getFlightId())
                .findFirst().ifPresent(cmbFlight::setValue);
        cmbSlotType.setValue(s.getSlotType());
        txtStartTime.setText(s.getStartTimeText());
        txtEndTime.setText(s.getEndTimeText());
    }

    private void loadDropdowns() {
        try {
            cmbAirport.setItems(FXCollections.observableArrayList(airportService.getAllAirports()));
            cmbFlight.setItems(FXCollections.observableArrayList(slotService.getFlightOptions()));
        } catch (SQLException e) {
            showError("Could not load airports/flights", e);
        }
    }

    private void loadSlots() {
        try {
            slotTable.setItems(FXCollections.observableArrayList(slotService.getAllSlots()));
        } catch (SQLException e) {
            showError("Could not load slots", e);
        }
    }

    private void clearFields() {
        cmbAirport.setValue(null);
        cmbFlight.setValue(null);
        cmbSlotType.setValue(null);
        txtStartTime.clear();
        txtEndTime.clear();
        slotTable.getSelectionModel().clearSelection();
    }

    private void showWarning(String msg) {
        new Alert(Alert.AlertType.WARNING, msg).showAndWait();
    }

    private void showError(String msg, Exception e) {
        e.printStackTrace();
        new Alert(Alert.AlertType.ERROR, msg + ":\n" + e.getMessage()).showAndWait();
    }
}