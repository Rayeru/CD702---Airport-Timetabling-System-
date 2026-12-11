package com.example.airporttimetable.components;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;

public final class Toast {
    private Toast() {
    }

    public static void show(Window owner, String message) {
        if (owner == null) return;

        Label label = new Label(message);
        label.getStyleClass().add("toast");
        StackPane box = new StackPane(label);
        box.setPadding(new Insets(16));
        box.setStyle("-fx-background-color: transparent;");
        box.setOpacity(0);

        Popup popup = new Popup();
        popup.getContent().add(box);
        popup.show(owner);

        if (owner.getScene() != null && popup.getScene() != null) {
            popup.getScene().getStylesheets().addAll(owner.getScene().getStylesheets());
        }

        Platform.runLater(() -> {
            popup.setX(owner.getX() + (owner.getWidth() - popup.getWidth()) / 2);
            popup.setY(owner.getY() + owner.getHeight() - popup.getHeight() - 30);
        });

        FadeTransition fadeIn = new FadeTransition(Duration.millis(200), box);
        fadeIn.setToValue(1);
        PauseTransition stay = new PauseTransition(Duration.seconds(2.5));
        FadeTransition fadeOut = new FadeTransition(Duration.millis(300), box);
        fadeOut.setToValue(0);

        SequentialTransition animation = new SequentialTransition(fadeIn, stay, fadeOut);
        animation.setOnFinished(e -> popup.hide());
        animation.play();
    }
}