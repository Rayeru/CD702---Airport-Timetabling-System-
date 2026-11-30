package com.example.airporttimetable.services;

import com.example.airporttimetable.database.DatabaseConnection;
import com.example.airporttimetable.models.Route;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RouteService {

    public void addRoute(int departureAirportId, int arrivalAirportId)
            throws SQLException, RouteException {
        validate(0, departureAirportId, arrivalAirportId);
        String sql = "INSERT INTO Route (DepartureAirportID, ArrivalAirportID) VALUES (?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, departureAirportId);
            stmt.setInt(2, arrivalAirportId);
            stmt.executeUpdate();
        }
    }

    public void updateRoute(int routeId, int departureAirportId, int arrivalAirportId)
            throws SQLException, RouteException {
        validate(routeId, departureAirportId, arrivalAirportId);

        // Changing the airports of a route that flights already use would leave those
        // flights (and their airport slots) pointing at the wrong airports.
        if (isUsedByFlights(routeId)) {
            throw new RouteException("This route is used by existing flights, so its airports "
                    + "cannot be changed. Create a new route instead.");
        }

        String sql = "UPDATE Route SET DepartureAirportID = ?, ArrivalAirportID = ? WHERE RouteID = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, departureAirportId);
            stmt.setInt(2, arrivalAirportId);
            stmt.setInt(3, routeId);
            stmt.executeUpdate();
        }
    }

    public void deleteRoute(int routeId) throws SQLException, RouteException {
        if (isUsedByFlights(routeId)) {
            throw new RouteException("This route is used by existing flights. "
                    + "Delete or reassign those flights first.");
        }
        String sql = "DELETE FROM Route WHERE RouteID = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, routeId);
            stmt.executeUpdate();
        }
    }

    public List<Route> getAllRoutes() throws SQLException {
        String sql = """
                SELECT r.RouteID, r.DepartureAirportID, r.ArrivalAirportID,
                       dep.Code AS DepCode, arr.Code AS ArrCode
                FROM Route r
                JOIN Airport dep ON dep.AirportID = r.DepartureAirportID
                JOIN Airport arr ON arr.AirportID = r.ArrivalAirportID
                ORDER BY dep.Code, arr.Code
                """;
        List<Route> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(new Route(
                        rs.getInt("RouteID"),
                        rs.getInt("DepartureAirportID"),
                        rs.getInt("ArrivalAirportID"),
                        rs.getString("DepCode"),
                        rs.getString("ArrCode")));
            }
        }
        return list;
    }

    public boolean isUsedByFlights(int routeId) throws SQLException {
        String sql = "SELECT 1 FROM Flight WHERE RouteID = ? LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, routeId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    // Validation

    private void validate(int routeId, int departureAirportId, int arrivalAirportId)
            throws SQLException, RouteException {

        // A route must connect two different airports
        if (departureAirportId == arrivalAirportId) {
            throw new RouteException("The departure and arrival airports must be different.");
        }

        // No duplicate routes
        String sql = "SELECT 1 FROM Route WHERE DepartureAirportID = ? AND ArrivalAirportID = ? AND RouteID <> ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, departureAirportId);
            stmt.setInt(2, arrivalAirportId);
            stmt.setInt(3, routeId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    throw new RouteException("This route already exists.");
                }
            }
        }
    }
}