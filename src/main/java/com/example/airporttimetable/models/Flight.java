package com.example.airporttimetable.models;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Flight {
    public static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final int flightId;
    private final String flightNumber;
    private final int aircraftId;
    private final int routeId;
    private final String aircraftModel;  // joined, for display
    private final String routeText;      // e.g. "LHR - CDG", for display
    private final LocalDateTime departureTime;
    private final LocalDateTime arrivalTime;
    private final String status;

    public Flight(int flightId, String flightNumber, int aircraftId, int routeId,
                  String aircraftModel, String routeText,
                  LocalDateTime departureTime, LocalDateTime arrivalTime, String status) {
        this.flightId = flightId;
        this.flightNumber = flightNumber;
        this.aircraftId = aircraftId;
        this.routeId = routeId;
        this.aircraftModel = aircraftModel;
        this.routeText = routeText;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
        this.status = status;
    }

    public int getFlightId() { return flightId; }
    public String getFlightNumber() { return flightNumber; }
    public int getAircraftId() { return aircraftId; }
    public int getRouteId() { return routeId; }
    public String getAircraftModel() { return aircraftModel; }
    public String getRouteText() { return routeText; }
    public LocalDateTime getDepartureTime() { return departureTime; }
    public LocalDateTime getArrivalTime() { return arrivalTime; }
    public String getStatus() { return status; }

    public String getDepartureTimeText() { return departureTime.format(FORMAT); }
    public String getArrivalTimeText() { return arrivalTime.format(FORMAT); }
}