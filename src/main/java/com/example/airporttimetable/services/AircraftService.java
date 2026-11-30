package com.example.airporttimetable.services;

import com.example.airporttimetable.database.DatabaseConnection;
import com.example.airporttimetable.models.Aircraft;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AircraftService {

    public void addAircraft(String model, String status) throws SQLException {
        String sql = "INSERT INTO Aircraft (Model, Status) VALUES (?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, model);
            stmt.setString(2, status);
            stmt.executeUpdate();
        }
    }

    public void updateAircraft(int aircraftId, String model, String status) throws SQLException {
        String sql = "UPDATE Aircraft SET Model = ?, Status = ? WHERE AircraftID = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, model);
            stmt.setString(2, status);
            stmt.setInt(3, aircraftId);
            stmt.executeUpdate();
        }
    }

    public void deleteAircraft(int aircraftId) throws SQLException {
        String sql = "DELETE FROM Aircraft WHERE AircraftID = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, aircraftId);
            stmt.executeUpdate();
        }
    }

    public List<Aircraft> getAllAircraft() throws SQLException {
        String sql = "SELECT AircraftID, Model, Status FROM Aircraft ORDER BY AircraftID";
        List<Aircraft> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(new Aircraft(
                        rs.getInt("AircraftID"),
                        rs.getString("Model"),
                        rs.getString("Status")));
            }
        }
        return list;
    }

    public boolean aircraftExists(int aircraftId) throws SQLException {
        String sql = "SELECT 1 FROM Aircraft WHERE AircraftID = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, aircraftId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }
}