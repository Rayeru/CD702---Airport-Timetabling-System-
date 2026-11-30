package com.example.airporttimetable.services;

import com.example.airporttimetable.database.DatabaseConnection;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserService {

    // Authenticate a user using their username and password
    public boolean authenticateUser(String username, String password) throws SQLException {

        String sql = "SELECT Password FROM User WHERE Username = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    String storedHash = resultSet.getString("Password");

                    // Compare the entered password with the stored hash
                    // (throws IllegalArgumentException if the stored value isn't a valid BCrypt hash)
                    return BCrypt.checkpw(password, storedHash);
                }
            }
        }

        // No matching user was found
        return false;
    }

    // Create a user with a BCrypt-hashed password
    public void createUser(String username, String password) throws SQLException {

        String sql = "INSERT INTO User (Username, Password) VALUES (?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);
            statement.setString(2, BCrypt.hashpw(password, BCrypt.gensalt()));
            statement.executeUpdate();
        }
    }

    public boolean usernameExists(String username) throws SQLException {

        String sql = "SELECT 1 FROM User WHERE Username = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }
}