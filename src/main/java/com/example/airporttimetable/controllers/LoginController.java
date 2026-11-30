package com.example.airporttimetable.controllers;

import com.example.airporttimetable.services.UserService;

import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class LoginController {

    public static final String SUCCESS = "SUCCESS";

    private static final Logger LOGGER = Logger.getLogger(LoginController.class.getName());

    private final UserService userService = new UserService();

    // Receive and validate login credentials.
    // Returns SUCCESS, or a message that is safe to show the user.
    public String loginUser(String username, String password) {

        // Validate username
        if (username == null || username.isBlank()) {
            return "Username is required.";
        }

        // Validate password
        if (password == null || password.isBlank()) {
            return "Password is required.";
        }

        try {
            boolean authenticated = userService.authenticateUser(username.trim(), password);

            if (authenticated) {
                return SUCCESS;
            }

            return "Invalid username or password.";

        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database connection error.", e);
            return "Invalid Credentials. Please try again later.";

        } catch (IllegalArgumentException e) {
            LOGGER.log(Level.SEVERE, "Invalid stored password hash.", e);
            return "Invalid Credentials. Please try again later.";
        }
    }
}