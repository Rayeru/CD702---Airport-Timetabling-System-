package com.example.airporttimetable.services;

import com.example.airporttimetable.database.DatabaseConnection;
import com.example.airporttimetable.models.Conflict;

import java.sql.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class ConflictDetectionService {

    private static final int TURNAROUND_MINUTES = 45;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private record FlightRec(int id, String number, int aircraftId, String aircraftStatus,
                             int originId, int destId, String originCode, String destCode,
                             LocalDateTime dep, LocalDateTime arr, String status) {}

    private record SlotRec(int airportId, String airportCode, String flightNumber, String type,
                           LocalDateTime start, LocalDateTime end,
                           int flightOriginId, int flightDestId) {}

    // FIND conflicts

    public List<Conflict> detectAll() throws SQLException {
        List<FlightRec> flights = loadFlights();
        List<SlotRec> slots = loadSlots();
        List<Conflict> out = new ArrayList<>();

        // Per flight checks
        for (FlightRec f : flights) {
            if (!f.arr().isAfter(f.dep())) {
                out.add(new Conflict("INVALID TIMES", f.number(),
                        "Arrival is not after departure."));
            }
            if (!f.aircraftStatus().equals("ACTIVE") && !f.status().equals("CANCELLED")) {
                out.add(new Conflict("INACTIVE AIRCRAFT", f.number(),
                        "The assigned aircraft is " + f.aircraftStatus() + "."));
            }
        }

        // Aircraft checks
        // group flights by aircraft, sort by departure, compare in order
        Map<Integer, List<FlightRec>> byAircraft = new HashMap<>();
        for (FlightRec f : flights) {
            if (f.status().equals("CANCELLED")) continue;
            byAircraft.computeIfAbsent(f.aircraftId(), k -> new ArrayList<>()).add(f);
        }

        for (List<FlightRec> list : byAircraft.values()) {
            list.sort(Comparator.comparing(FlightRec::dep));
            FlightRec previous = null;   // flight just before this one
            FlightRec latest = null;     // flight with the latest arrival so far

            for (FlightRec next : list) {
                if (latest != null) {
                    if (next.dep().isBefore(latest.arr())) {
                        out.add(new Conflict("AIRCRAFT OVERLAP",
                                latest.number() + ", " + next.number(),
                                "Same aircraft on " + latest.number() + " and " + next.number()
                                        + " at the same time. " + next.number() + " departs at "
                                        + next.dep().format(FMT) + " but the aircraft only arrives at "
                                        + latest.arr().format(FMT) + "."));
                    } else if (next.dep().isBefore(latest.arr().plusMinutes(TURNAROUND_MINUTES))) {
                        long gap = Duration.between(latest.arr(), next.dep()).toMinutes();
                        out.add(new Conflict("TURNAROUND TOO SHORT",
                                latest.number() + ", " + next.number(),
                                "Only " + gap + " minutes between arrival and departure (minimum "
                                        + TURNAROUND_MINUTES + ")."));
                    }
                }
                if (previous != null && !next.dep().isBefore(previous.arr())
                        && previous.destId() != next.originId()) {
                    out.add(new Conflict("AIRCRAFT NOT AT ORIGIN",
                            previous.number() + ", " + next.number(),
                            "Aircraft lands at " + previous.destCode() + " but " + next.number()
                                    + " departs from " + next.originCode() + "."));
                }
                previous = next;
                if (latest == null || next.arr().isAfter(latest.arr())) latest = next;
            }
        }

        // Slot checks
        // group by airport + slot type, sort by start, compare in order
        Map<String, List<SlotRec>> bySlotGroup = new HashMap<>();
        for (SlotRec s : slots) {
            int expected = s.type().equals("DEPARTURE") ? s.flightOriginId() : s.flightDestId();
            if (s.airportId() != expected) {
                out.add(new Conflict("SLOT AT WRONG AIRPORT", s.flightNumber(),
                        s.type() + " slot is at " + s.airportCode() + ", not the flight's airport."));
            }
            bySlotGroup.computeIfAbsent(s.airportId() + "|" + s.type(), k -> new ArrayList<>()).add(s);
        }

        for (List<SlotRec> list : bySlotGroup.values()) {
            list.sort(Comparator.comparing(SlotRec::start));
            SlotRec latest = null;
            for (SlotRec next : list) {
                if (latest != null && next.start().isBefore(latest.end())) {
                    out.add(new Conflict("SLOT OVERLAP",
                            latest.flightNumber() + ", " + next.flightNumber(),
                            "Both flights hold a " + next.type() + " slot at " + next.airportCode()
                                    + " at the same time."));
                }
                if (latest == null || next.end().isAfter(latest.end())) latest = next;
            }
        }

        return out;
    }

    // RESOLVE: suggest the fix

    // Earliest time this aircraft can depart: the arrival of its latest earlier flight
    // plus the turnaround time. Empty if the aircraft has no earlier flight.
    // Pass flightId = 0 when the flight isn't saved yet.
    public Optional<LocalDateTime> earliestDeparture(int aircraftId, int flightId,
                                                     LocalDateTime plannedDeparture) throws SQLException {
        String sql = """
                SELECT MAX(ArrivalTime) FROM Flight
                WHERE AircraftID = ? AND FlightID <> ? AND FlightStatus <> 'CANCELLED'
                  AND DepartureTime < ?
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, aircraftId);
            stmt.setInt(2, flightId);
            stmt.setTimestamp(3, Timestamp.valueOf(plannedDeparture));
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next() && rs.getTimestamp(1) != null) {
                    return Optional.of(rs.getTimestamp(1).toLocalDateTime().plusMinutes(TURNAROUND_MINUTES));
                }
            }
        }
        return Optional.empty();
    }

    // Data loading

    private List<FlightRec> loadFlights() throws SQLException {
        String sql = """
                SELECT f.FlightID, f.FlightNumber, f.AircraftID, ac.Status,
                       r.DepartureAirportID, r.ArrivalAirportID,
                       dep.Code AS OriginCode, arr.Code AS DestCode,
                       f.DepartureTime, f.ArrivalTime, f.FlightStatus
                FROM Flight f
                JOIN Aircraft ac ON ac.AircraftID = f.AircraftID
                JOIN Route r     ON r.RouteID = f.RouteID
                JOIN Airport dep ON dep.AirportID = r.DepartureAirportID
                JOIN Airport arr ON arr.AirportID = r.ArrivalAirportID
                """;
        List<FlightRec> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(new FlightRec(
                        rs.getInt("FlightID"), rs.getString("FlightNumber"),
                        rs.getInt("AircraftID"), rs.getString("Status"),
                        rs.getInt("DepartureAirportID"), rs.getInt("ArrivalAirportID"),
                        rs.getString("OriginCode"), rs.getString("DestCode"),
                        rs.getTimestamp("DepartureTime").toLocalDateTime(),
                        rs.getTimestamp("ArrivalTime").toLocalDateTime(),
                        rs.getString("FlightStatus")));
            }
        }
        return list;
    }

    private List<SlotRec> loadSlots() throws SQLException {
        String sql = """
                SELECT s.AirportID, a.Code, f.FlightNumber, s.SlotType, s.StartTime, s.EndTime,
                       r.DepartureAirportID, r.ArrivalAirportID
                FROM AirportSlot s
                JOIN Airport a ON a.AirportID = s.AirportID
                JOIN Flight f  ON f.FlightID = s.FlightID
                JOIN Route r   ON r.RouteID = f.RouteID
                WHERE f.FlightStatus <> 'CANCELLED'
                """;
        List<SlotRec> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(new SlotRec(
                        rs.getInt("AirportID"), rs.getString("Code"),
                        rs.getString("FlightNumber"), rs.getString("SlotType"),
                        rs.getTimestamp("StartTime").toLocalDateTime(),
                        rs.getTimestamp("EndTime").toLocalDateTime(),
                        rs.getInt("DepartureAirportID"), rs.getInt("ArrivalAirportID")));
            }
        }
        return list;
    }
}