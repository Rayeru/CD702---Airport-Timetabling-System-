package com.example.airporttimetable.components;


import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;


public class Ui {
    private Ui() {
    }

    public static Button primaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("btn-primary");
        return button;
    }

    public static Button outlineButton(String text) {
        Button outlineButton = new Button(text);
        outlineButton.getStyleClass().add("btn-outline");
        return outlineButton;
    }

    public static Label badge(String text, String color) {
        Label badge = new Label("● " + text);
        badge.getStyleClass().addAll("badge", "badge-" + color);
        return badge;
    }

    public static VBox card() {
        VBox card = new VBox();
        card.getStyleClass().add("card");
        return card;
    }

    public static VBox field(String label, Control input) {
        Label textField = new Label(label);
        textField.setStyle("-fx-font-weight: bold;");
        return new VBox(6, textField, input);
    }
}