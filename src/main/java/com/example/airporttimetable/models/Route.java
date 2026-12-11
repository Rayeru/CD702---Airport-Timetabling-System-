package com.example.airporttimetable.models;

public class Route {
    private final int routeId;
    private final int departureAirportId;
    private final int arrivalAirportId;
    private final String departureCode;   // joined, for display
    private final String arrivalCode;     // joined, for display

    public Route(int routeId, int departureAirportId, int arrivalAirportId,
                 String departureCode, String arrivalCode) {
        this.routeId = routeId;
        this.departureAirportId = departureAirportId;
        this.arrivalAirportId = arrivalAirportId;
        this.departureCode = departureCode;
        this.arrivalCode = arrivalCode;
    }

    public int getRouteId() { return routeId; }
    public int getDepartureAirportId() { return departureAirportId; }
    public int getArrivalAirportId() { return arrivalAirportId; }
    public String getDepartureCode() { return departureCode; }
    public String getArrivalCode() { return arrivalCode; }
}