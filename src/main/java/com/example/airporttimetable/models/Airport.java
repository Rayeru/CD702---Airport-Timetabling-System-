package com.example.airporttimetable.models;

public class Airport {
    private final int airportId;
    private final String code;
    private final String name;
    private final String location;

    public Airport(int airportId, String code, String name, String location) {
        this.airportId = airportId;
        this.code = code;
        this.name = name;
        this.location = location;
    }

    public int getAirportId() { return airportId; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getLocation() { return location; }

    @Override
    public String toString() { return code; } // handy for ComboBox<Airport> in the Route/Flight screens
}