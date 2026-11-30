package com.example.airporttimetable;

import com.example.airporttimetable.database.DatabaseConnection;
import com.example.airporttimetable.models.Conflict;
import com.example.airporttimetable.services.ConflictDetectionService;
import com.example.airporttimetable.services.UserService;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class HelloApplication extends Application {
    @Override
    public void start(Stage stage) throws IOException {

        // to test database connection
        try {
            DatabaseConnection.getConnection();
            System.out.println("Database Connected Successfully!");
        } catch (Exception e) {
            System.out.println("Database Connection Failed!");
            e.printStackTrace();
        }

        // uncomment this if you wan tto create a new test user
//        try {
//            new UserService().createUser("admin", "password");
//            System.out.println("Test user added successful");
//        } catch (Exception e) {
//            System.out.println("Something went wrong");
//            e.printStackTrace();
//        }

        // test conflict resolution
        try {
            ConflictDetectionService service = new ConflictDetectionService();
            // Find all conflicts
            for (Conflict c : service.detectAll()) {
                System.out.println(c.getType() + " [" + c.getFlights() + "]: " + c.getDetails());
            }
        } catch (Exception e) {
            e.printStackTrace();
        }


        FXMLLoader fxmlLoader = new FXMLLoader(HelloApplication.class.getResource("hello-view.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 320, 240);
        stage.setTitle("Hello!");
        stage.setScene(scene);
        stage.show();
    }
}
