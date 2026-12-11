package com.example.airporttimetable.models;

public class Aircraft {
    private final int aircraftId;
    private final String model;
    private final String status;

    public Aircraft(int aircraftId, String model, String status) {
        this.aircraftId = aircraftId;
        this.model = model;
        this.status = status;
    }

    public int getAircraftId() { return aircraftId; }
    public String getModel() { return model; }
    public String getStatus() { return status; }
    @Override
    public String toString() { return aircraftId + " - " + model; }
}
