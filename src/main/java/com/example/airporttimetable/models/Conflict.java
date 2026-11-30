package com.example.airporttimetable.models;

import java.util.Arrays;
import java.util.List;

public class Conflict {
    private final String type;      // e.g. "AIRCRAFT OVERLAP"
    private final String flights;   // flights involved, e.g. "BA100, BA310"
    private final String details;

    public Conflict(String type, String flights, String details) {
        this.type = type;
        this.flights = flights;
        this.details = details;
    }

    public String getType() { return type; }
    public String getFlights() { return flights; }
    public String getDetails() { return details; }

    // The individual flight numbers in this conflict, e.g. ["BA100", "BA310"]
    public List<String> getFlightNumbers() {
        return Arrays.stream(flights.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}