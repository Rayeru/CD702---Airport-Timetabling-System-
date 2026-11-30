package com.example.airporttimetable.models;

public class RouteOption {
    private final int routeId;
    private final String origin;
    private final String destination;

    public RouteOption(int routeId, String origin, String destination) {
        this.routeId = routeId;
        this.origin = origin;
        this.destination = destination;
    }

    public int getRouteId() { return routeId; }

    @Override
    public String toString() { return origin + " → " + destination; }
}