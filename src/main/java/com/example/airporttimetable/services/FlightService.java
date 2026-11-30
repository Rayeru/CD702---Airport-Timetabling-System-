package com.example.airporttimetable.services;

import com.example.airporttimetable.database.DatabaseConnection;
import com.example.airporttimetable.models.Aircraft;
import com.example.airporttimetable.models.Flight;
import com.example.airporttimetable.models.RouteOption;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class FlightService {

    // Minimum time an aircraft needs on the ground between an arrival and its next departure.
    public static final int TURNAROUND_MINUTES = 45;

    public void addFlight(String flightNumber, int aircraftId, int routeId,
                          LocalDateTime departure, LocalDateTime arrival, String status)
            throws SQLException, FlightConflictException {
        validate(0, flightNumber, aircraftId, routeId, departure, arrival, status);
        String sql = "INSERT INTO Flight (FlightNumber, AircraftID, RouteID, DepartureTime, ArrivalTime, FlightStatus) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, flightNumber.toUpperCase());
            stmt.setInt(2, aircraftId);
            stmt.setInt(3, routeId);
            stmt.setTimestamp(4, Timestamp.valueOf(departure));
            stmt.setTimestamp(5, Timestamp.valueOf(arrival));
            stmt.setString(6, status);
            stmt.executeUpdate();
        }
    }

    public void updateFlight(int flightId, String flightNumber, int aircraftId, int routeId,
                             LocalDateTime departure, LocalDateTime arrival, String status)
            throws SQLException, FlightConflictException {
        validate(flightId, flightNumber, aircraftId, routeId, departure, arrival, status);
        String sql = "UPDATE Flight SET FlightNumber = ?, AircraftID = ?, RouteID = ?, "
                + "DepartureTime = ?, ArrivalTime = ?, FlightStatus = ? WHERE FlightID = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, flightNumber.toUpperCase());
            stmt.setInt(2, aircraftId);
            stmt.setInt(3, routeId);
            stmt.setTimestamp(4, Timestamp.valueOf(departure));
            stmt.setTimestamp(5, Timestamp.valueOf(arrival));
            stmt.setString(6, status);
            stmt.setInt(7, flightId);
            stmt.executeUpdate();
        }
    }

    // Deleting a flight also deletes its airport slots (ON DELETE CASCADE).
    public void deleteFlight(int flightId) throws SQLException {
        String sql = "DELETE FROM Flight WHERE FlightID = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, flightId);
            stmt.executeUpdate();
        }
    }

    public List<Flight> getAllFlights() throws SQLException {
        String sql = """
                SELECT f.FlightID, f.FlightNumber, f.AircraftID, f.RouteID, ac.Model,
                       dep.Code AS Origin, arr.Code AS Destination,
                       f.DepartureTime, f.ArrivalTime, f.FlightStatus
                FROM Flight f
                JOIN Aircraft ac ON ac.AircraftID = f.AircraftID
                JOIN Route r     ON r.RouteID = f.RouteID
                JOIN Airport dep ON dep.AirportID = r.DepartureAirportID
                JOIN Airport arr ON arr.AirportID = r.ArrivalAirportID
                ORDER BY f.DepartureTime, f.FlightNumber
                """;
        List<Flight> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(new Flight(
                        rs.getInt("FlightID"),
                        rs.getString("FlightNumber"),
                        rs.getInt("AircraftID"),
                        rs.getInt("RouteID"),
                        rs.getString("Model"),
                        rs.getString("Origin") + " → " + rs.getString("Destination"),
                        rs.getTimestamp("DepartureTime").toLocalDateTime(),
                        rs.getTimestamp("ArrivalTime").toLocalDateTime(),
                        rs.getString("FlightStatus")));
            }
        }
        return list;
    }

    // Only ACTIVE aircraft can be assigned to flights.
    public List<Aircraft> getActiveAircraft() throws SQLException {
        String sql = "SELECT AircraftID, Model, Status FROM Aircraft WHERE Status = 'ACTIVE' ORDER BY Model";
        List<Aircraft> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(new Aircraft(rs.getInt("AircraftID"), rs.getString("Model"), rs.getString("Status")));
            }
        }
        return list;
    }

    public List<RouteOption> getRouteOptions() throws SQLException {
        String sql = """
                SELECT r.RouteID, dep.Code AS Origin, arr.Code AS Destination
                FROM Route r
                JOIN Airport dep ON dep.AirportID = r.DepartureAirportID
                JOIN Airport arr ON arr.AirportID = r.ArrivalAirportID
                ORDER BY dep.Code, arr.Code
                """;
        List<RouteOption> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(new RouteOption(rs.getInt("RouteID"), rs.getString("Origin"), rs.getString("Destination")));
            }
        }
        return list;
    }

    // Validation (conflict rules from the brief)

    private void validate(int flightId, String flightNumber, int aircraftId, int routeId,
                          LocalDateTime departure, LocalDateTime arrival, String status)
            throws SQLException, FlightConflictException {

        // Valid times
        if (departure == null || arrival == null || !arrival.isAfter(departure)) {
            throw new FlightConflictException("The arrival time must be after the departure time.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {

            // Flight number must be unique
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT 1 FROM Flight WHERE FlightNumber = ? AND FlightID <> ?")) {
                stmt.setString(1, flightNumber.toUpperCase());
                stmt.setInt(2, flightId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        throw new FlightConflictException("Flight number " + flightNumber.toUpperCase()
                                + " already exists.");
                    }
                }
            }

            // Aircraft must be ACTIVE
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT Status FROM Aircraft WHERE AircraftID = ?")) {
                stmt.setInt(1, aircraftId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next() || !rs.getString("Status").equals("ACTIVE")) {
                        throw new FlightConflictException("The selected aircraft is not active.");
                    }
                }
            }

            // A cancelled flight no longer uses the aircraft, so skip the aircraft checks
            if ("CANCELLED".equals(status)) return;

            // Same aircraft cannot operate two flights at the same time,
            // and needs TURNAROUND_MINUTES between an arrival and the next departure.
            // Conflict if other.departure < this.arrival + 45 AND other.arrival + 45 > this.departure
            String overlapSql = """
                    SELECT FlightNumber, DepartureTime, ArrivalTime
                    FROM Flight
                    WHERE AircraftID = ? AND FlightID <> ? AND FlightStatus <> 'CANCELLED'
                      AND DepartureTime < ? AND ArrivalTime > ?
                    LIMIT 1
                    """;
            try (PreparedStatement stmt = conn.prepareStatement(overlapSql)) {
                stmt.setInt(1, aircraftId);
                stmt.setInt(2, flightId);
                stmt.setTimestamp(3, Timestamp.valueOf(arrival.plusMinutes(TURNAROUND_MINUTES)));
                stmt.setTimestamp(4, Timestamp.valueOf(departure.minusMinutes(TURNAROUND_MINUTES)));
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        throw new FlightConflictException("This aircraft conflicts with flight "
                                + rs.getString("FlightNumber") + " ("
                                + rs.getTimestamp("DepartureTime").toLocalDateTime().format(Flight.FORMAT) + " - "
                                + rs.getTimestamp("ArrivalTime").toLocalDateTime().format(Flight.FORMAT)
                                + "). An aircraft cannot fly two flights at once and needs "
                                + TURNAROUND_MINUTES + " minutes between an arrival and its next departure.");
                    }
                }
            }

            // Aircraft must have arrived at this flight's origin first
            // (its previous flight must land where this one departs),
            // and its next flight must depart from where this one lands.
            int originId, destinationId;
            try (PreparedStatement stmt = conn.prepareStatement(
                    "SELECT DepartureAirportID, ArrivalAirportID FROM Route WHERE RouteID = ?")) {
                stmt.setInt(1, routeId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next()) throw new FlightConflictException("The selected route does not exist.");
                    originId = rs.getInt("DepartureAirportID");
                    destinationId = rs.getInt("ArrivalAirportID");
                }
            }
            if (originId == destinationId) {
                throw new FlightConflictException("A route cannot start and end at the same airport.");
            }

            String previousSql = """
                    SELECT f.FlightNumber, r.ArrivalAirportID, a.Code
                    FROM Flight f
                    JOIN Route r ON r.RouteID = f.RouteID
                    JOIN Airport a ON a.AirportID = r.ArrivalAirportID
                    WHERE f.AircraftID = ? AND f.FlightID <> ? AND f.FlightStatus <> 'CANCELLED'
                      AND f.ArrivalTime <= ?
                    ORDER BY f.ArrivalTime DESC LIMIT 1
                    """;
            try (PreparedStatement stmt = conn.prepareStatement(previousSql)) {
                stmt.setInt(1, aircraftId);
                stmt.setInt(2, flightId);
                stmt.setTimestamp(3, Timestamp.valueOf(departure));
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next() && rs.getInt("ArrivalAirportID") != originId) {
                        throw new FlightConflictException("This aircraft arrives at "
                                + rs.getString("Code") + " on flight " + rs.getString("FlightNumber")
                                + ", so it cannot depart from a different airport.");
                    }
                }
            }

            String nextSql = """
                    SELECT f.FlightNumber, r.DepartureAirportID, a.Code
                    FROM Flight f
                    JOIN Route r ON r.RouteID = f.RouteID
                    JOIN Airport a ON a.AirportID = r.DepartureAirportID
                    WHERE f.AircraftID = ? AND f.FlightID <> ? AND f.FlightStatus <> 'CANCELLED'
                      AND f.DepartureTime >= ?
                    ORDER BY f.DepartureTime ASC LIMIT 1
                    """;
            try (PreparedStatement stmt = conn.prepareStatement(nextSql)) {
                stmt.setInt(1, aircraftId);
                stmt.setInt(2, flightId);
                stmt.setTimestamp(3, Timestamp.valueOf(arrival));
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next() && rs.getInt("DepartureAirportID") != destinationId) {
                        throw new FlightConflictException("This aircraft's next flight "
                                + rs.getString("FlightNumber") + " departs from "
                                + rs.getString("Code") + ", so this flight must land there.");
                    }
                }
            }
        }
    }
}