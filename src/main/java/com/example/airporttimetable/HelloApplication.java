package com.example.airporttimetable;

import com.example.airporttimetable.database.DatabaseConnection;
import com.example.airporttimetable.models.Conflict;
import com.example.airporttimetable.services.ConflictDetectionService;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) {

        // test database connection
        try {
            DatabaseConnection.getConnection();
            System.out.println("Database Connected Successfully!");
        } catch (Exception e) {
            System.out.println("Database Connection Failed!");
            e.printStackTrace();
        }

        // test conflict detection
        try {
            ConflictDetectionService service = new ConflictDetectionService();
            for (Conflict c : service.detectAll()) {
                System.out.println(c.getType() + " [" + c.getFlights() + "]: " + c.getDetails());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        Scene scene = new Scene(new MainShell(), 1280, 800);
        scene.getStylesheets().add(getClass().getResource("/styles/app.css").toExternalForm());
        stage.setTitle("Brighton Airline - Flight Timetabling");
        stage.setScene(scene);
        stage.show();
    }
}
