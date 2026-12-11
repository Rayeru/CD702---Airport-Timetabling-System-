package com.example.airporttimetable.services;

import com.example.airporttimetable.database.DatabaseConnection;
import com.example.airporttimetable.models.AirportSlot;
import com.example.airporttimetable.models.FlightOption;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AirportSlotService {

    public void addSlot(int airportId, int flightId, String slotType,
                        LocalDateTime start, LocalDateTime end)
            throws SQLException, SlotConflictException {
        validate(0, airportId, flightId, slotType, start, end);
        String sql = "INSERT INTO airportslot (AirportID, FlightID, SlotType, StartTime, EndTime) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, airportId);
            stmt.setInt(2, flightId);
            stmt.setString(3, slotType);
            stmt.setTimestamp(4, Timestamp.valueOf(start));
            stmt.setTimestamp(5, Timestamp.valueOf(end));
            stmt.executeUpdate();
        }
    }

    public void updateSlot(int slotId, int airportId, int flightId, String slotType,
                           LocalDateTime start, LocalDateTime end)
            throws SQLException, SlotConflictException {
        validate(slotId, airportId, flightId, slotType, start, end);
        String sql = "UPDATE airportslot SET AirportID = ?, FlightID = ?, SlotType = ?, "
                + "StartTime = ?, EndTime = ? WHERE SlotID = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, airportId);
            stmt.setInt(2, flightId);
            stmt.setString(3, slotType);
            stmt.setTimestamp(4, Timestamp.valueOf(start));
            stmt.setTimestamp(5, Timestamp.valueOf(end));
            stmt.setInt(6, slotId);
            stmt.executeUpdate();
        }
    }

    public void deleteSlot(int slotId) throws SQLException {
        String sql = "DELETE FROM airportslot WHERE SlotID = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, slotId);
            stmt.executeUpdate();
        }
    }

    public List<AirportSlot> getAllSlots() throws SQLException {
        String sql = """
                SELECT s.SlotID, s.AirportID, s.FlightID, a.Code, f.FlightNumber,
                       s.SlotType, s.StartTime, s.EndTime
                FROM airportslot s
                JOIN airport a ON a.AirportID = s.AirportID
                JOIN flight  f ON f.FlightID  = s.FlightID
                ORDER BY s.StartTime
                """;
        List<AirportSlot> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(new AirportSlot(
                        rs.getInt("SlotID"),
                        rs.getInt("AirportID"),
                        rs.getInt("FlightID"),
                        rs.getString("Code"),
                        rs.getString("FlightNumber"),
                        rs.getString("SlotType"),
                        rs.getTimestamp("StartTime").toLocalDateTime(),
                        rs.getTimestamp("EndTime").toLocalDateTime()));
            }
        }
        return list;
    }

    public List<FlightOption> getFlightOptions() throws SQLException {
        String sql = """
                SELECT f.FlightID, f.FlightNumber, dep.Code AS Origin, arr.Code AS Destination
                FROM flight f
                JOIN route r    ON r.RouteID = f.RouteID
                JOIN airport dep ON dep.AirportID = r.DepartureAirportID
                JOIN airport arr ON arr.AirportID = r.ArrivalAirportID
                ORDER BY f.FlightNumber
                """;
        List<FlightOption> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(new FlightOption(rs.getInt("FlightID"), rs.getString("FlightNumber"),
                        rs.getString("Origin"), rs.getString("Destination")));
            }
        }
        return list;
    }

    public int getSlotAirportId(int flightId, String slotType) throws SQLException {
        String sql = """
            SELECT r.DepartureAirportID, r.ArrivalAirportID
            FROM flight f JOIN route r ON r.RouteID = f.RouteID
            WHERE f.FlightID = ?
            """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, flightId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) throw new SQLException("Flight " + flightId + " not found.");
                return rs.getInt(slotType.equals("DEPARTURE") ? "DepartureAirportID" : "ArrivalAirportID");
            }
        }
    }

    private void validate(int slotId, int airportId, int flightId, String slotType,
                          LocalDateTime start, LocalDateTime end)
            throws SQLException, SlotConflictException {

        if (start == null || end == null || !end.isAfter(start)) {
            throw new SlotConflictException("The slot end time must be after the start time.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {

            String routeSql = """
                    SELECT r.DepartureAirportID, r.ArrivalAirportID
                    FROM flight f JOIN route r ON r.RouteID = f.RouteID
                    WHERE f.FlightID = ?
                    """;
            try (PreparedStatement stmt = conn.prepareStatement(routeSql)) {
                stmt.setInt(1, flightId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (!rs.next()) {
                        throw new SlotConflictException("The selected flight does not exist.");
                    }
                    int expected = slotType.equals("DEPARTURE")
                            ? rs.getInt("DepartureAirportID")
                            : rs.getInt("ArrivalAirportID");
                    if (expected != airportId) {
                        throw new SlotConflictException("A " + slotType
                                + " slot for this flight must be at its "
                                + (slotType.equals("DEPARTURE") ? "origin" : "destination")
                                + " airport.");
                    }
                }
            }

            String dupSql = "SELECT 1 FROM airportslot WHERE FlightID = ? AND SlotType = ? AND SlotID <> ?";
            try (PreparedStatement stmt = conn.prepareStatement(dupSql)) {
                stmt.setInt(1, flightId);
                stmt.setString(2, slotType);
                stmt.setInt(3, slotId);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        throw new SlotConflictException("This flight already has a "
                                + slotType + " slot.");
                    }
                }
            }

            String overlapSql = """
                    SELECT f.FlightNumber, s.StartTime, s.EndTime
                    FROM Airportslot s JOIN flight f ON f.FlightID = s.FlightID
                    WHERE s.AirportID = ? AND s.SlotType = ? AND s.SlotID <> ?
                      AND s.StartTime < ? AND s.EndTime > ?
                    """;
            try (PreparedStatement stmt = conn.prepareStatement(overlapSql)) {
                stmt.setInt(1, airportId);
                stmt.setString(2, slotType);
                stmt.setInt(3, slotId);
                stmt.setTimestamp(4, Timestamp.valueOf(end));
                stmt.setTimestamp(5, Timestamp.valueOf(start));
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        throw new SlotConflictException("This slot overlaps with flight "
                                + rs.getString("FlightNumber") + " ("
                                + rs.getTimestamp("StartTime").toLocalDateTime().format(AirportSlot.FORMAT)
                                + " - "
                                + rs.getTimestamp("EndTime").toLocalDateTime().format(AirportSlot.FORMAT)
                                + ") at the same airport.");
                    }
                }
            }
        }
    }
}