package com.example.airporttimetable.models;

public class FlightOption {
    private final int flightId;
    private final String flightNumber;
    private final String origin;
    private final String destination;

    public FlightOption(int flightId, String flightNumber, String origin, String destination) {
        this.flightId = flightId;
        this.flightNumber = flightNumber;
        this.origin = origin;
        this.destination = destination;
    }

    public int getFlightId() { return flightId; }
    public String getFlightNumber() { return flightNumber; }

    @Override
    public String toString() { return flightNumber + " (" + origin + " → " + destination + ")"; }
}