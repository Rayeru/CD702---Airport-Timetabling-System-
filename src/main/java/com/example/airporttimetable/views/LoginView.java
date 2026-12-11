package com.example.airporttimetable.views;

import com.example.airporttimetable.components.Ui;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.*;


public class LoginView extends HBox {
    public LoginView() {
        Label brightonBadge = new Label("BA");
        brightonBadge.setMinSize(32, 32);
        brightonBadge.setPrefSize(32,32);
        brightonBadge.setAlignment(Pos.CENTER);
        brightonBadge.setStyle("-fx-background-color:#fafafa; -fx-background-radius:8;"
                + "-fx-text-fill:#18181b; -fx-font-size:12px; -fx-font-weight:bold;");

        Label airlineName = new Label("Brighton Airline");
        airlineName.setStyle("-fx-text-fill:#fafafa; -fx-font-weight:bold; -fx-font-size:16px;");

        HBox logo = new HBox(10,brightonBadge,airlineName);
        logo.setAlignment(Pos.CENTER_LEFT);
        Label tagline = new Label("Plan every flight without the conflicts");
        tagline.setWrapText(true);
        tagline.setStyle("-fx-text-fill:#fafafa; -fx-font-size:32px; -fx-font-weight:bold;");

        Label points = new Label(
                "Aircraft and turnaround checks\n"
                + "Airport slot allocation\n"
                + "Routes, airports and fleet in one place");
                points.setStyle("-fx-text-fill:#d4d4d8; -fx-line-spacing:6;");

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox left = new VBox(24, logo, spacer, tagline, points);

        left.setPrefWidth(560);
        left.setMinWidth(560);
        left.setPadding(new Insets(48));
        left.setStyle("-fx-background-color:#18181b;");


        Label titleSignIn = new Label("Sign In");
        titleSignIn.getStyleClass().add("h1");


        Label subTitle = new Label("Enter your staff credentials to continue.");
        subTitle.getStyleClass().add("muted");

        TextField userName = new TextField();
        userName.setPromptText("Enter your user name");
        userName.getStyleClass().add("input");

        PasswordField password = new PasswordField();
        password.setPromptText("Enter your password");
        password.getStyleClass().add("input");

        Button signIn = Ui.primaryButton("Sign In");
        signIn.setMaxWidth(Double.MAX_VALUE);
        signIn.setOnAction(e ->
                System.out.print("Sign in clicked: " + userName.getText()));

        VBox form = new VBox(18,
                new VBox(6,titleSignIn, subTitle),
                Ui.field("Username", userName),
                Ui.field("Password", password),
                signIn);
        form.setMaxWidth(360);
        form.setAlignment(Pos.CENTER_LEFT);
        StackPane.setAlignment(form, Pos.CENTER);

        StackPane right = new StackPane(form);
        right.setAlignment(Pos.CENTER);
        right.setStyle("-fx-background-color:white;");
        HBox.setHgrow(right, Priority.ALWAYS);
        right.setMaxHeight(Double.MAX_VALUE);
        getChildren().addAll(left, right);
        setFillHeight(true);
    }
}