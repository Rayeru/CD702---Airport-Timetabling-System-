package com.example.airporttimetable.models;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class AirportSlot {
    public static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final int slotId;
    private final int airportId;
    private final int flightId;
    private final String airportCode;   // joined from Airport, for display
    private final String flightNumber;  // joined from Flight, for display
    private final String slotType;      // ARRIVAL or DEPARTURE
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;

    public AirportSlot(int slotId, int airportId, int flightId, String airportCode,
                       String flightNumber, String slotType,
                       LocalDateTime startTime, LocalDateTime endTime) {
        this.slotId = slotId;
        this.airportId = airportId;
        this.flightId = flightId;
        this.airportCode = airportCode;
        this.flightNumber = flightNumber;
        this.slotType = slotType;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public int getSlotId() { return slotId; }
    public int getAirportId() { return airportId; }
    public int getFlightId() { return flightId; }
    public String getAirportCode() { return airportCode; }
    public String getFlightNumber() { return flightNumber; }
    public String getSlotType() { return slotType; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }

    // Formatted text for the TableView columns
    public String getStartTimeText() { return startTime.format(FORMAT); }
    public String getEndTimeText() { return endTime.format(FORMAT); }
}