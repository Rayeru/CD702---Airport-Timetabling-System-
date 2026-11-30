package com.example.airporttimetable.services;

import com.example.airporttimetable.database.DatabaseConnection;
import com.example.airporttimetable.models.Airport;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AirportService {

    public void addAirport(String code, String name, String location) throws SQLException {
        String sql = "INSERT INTO Airport (Code, Name, Location) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, code.toUpperCase());
            stmt.setString(2, name);
            stmt.setString(3, location);
            stmt.executeUpdate();
        }
    }

    public void updateAirport(int airportId, String code, String name, String location) throws SQLException {
        String sql = "UPDATE Airport SET Code = ?, Name = ?, Location = ? WHERE AirportID = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, code.toUpperCase());
            stmt.setString(2, name);
            stmt.setString(3, location);
            stmt.setInt(4, airportId);
            stmt.executeUpdate();
        }
    }

    public void deleteAirport(int airportId) throws SQLException {
        String sql = "DELETE FROM Airport WHERE AirportID = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, airportId);
            stmt.executeUpdate();
        }
    }

    public List<Airport> getAllAirports() throws SQLException {
        String sql = "SELECT AirportID, Code, Name, Location FROM Airport ORDER BY Code";
        List<Airport> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(new Airport(
                        rs.getInt("AirportID"),
                        rs.getString("Code"),
                        rs.getString("Name"),
                        rs.getString("Location")));
            }
        }
        return list;
    }

    public boolean codeExists(String code) throws SQLException {
        String sql = "SELECT 1 FROM Airport WHERE Code = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, code.toUpperCase());
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }
}