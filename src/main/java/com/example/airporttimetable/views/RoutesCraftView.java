package com.example.airporttimetable.views;

import com.example.airporttimetable.components.RoutesDialog;
import com.example.airporttimetable.components.Ui;
import com.example.airporttimetable.models.Route;
import com.example.airporttimetable.services.AirportService;
import com.example.airporttimetable.services.RouteException;
import com.example.airporttimetable.services.RouteService;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.function.Function;

public class RoutesCraftView extends VBox {

    private final RouteService service = new RouteService();
    private final AirportService airportService = new AirportService();

    private final ObservableList<Route> routes = FXCollections.observableArrayList();
    private final FilteredList<Route> visibleRoutes = new FilteredList<>(routes);
    private final TextField searchField = new TextField();

    public RoutesCraftView() {
        super(20);
        setPadding(new Insets(28, 32, 28, 32));
        getChildren().addAll(header(), search(), table());
        loadRoutes();
    }

    private void loadRoutes() {
        try {
            routes.setAll(service.getAllRoutes());
        } catch (SQLException ex) {
            showError("Could not load routes", ex);
        }
    }

    private void openDialog(Route existing) {
        boolean saved = RoutesDialog.show(getScene().getWindow(), service, airportService, existing);
        if (saved) loadRoutes();
    }

    private void deleteRoute(Route route) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete route " + route.getDepartureCode() + " → " + route.getArrivalCode() + "?",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;

        try {
            service.deleteRoute(route.getRouteId());
            loadRoutes();
        } catch (RouteException ex) {
            new Alert(Alert.AlertType.WARNING, ex.getMessage()).showAndWait();
        } catch (SQLException ex) {
            showError("Could not delete route", ex);
        }
    }

    private void showError(String message, Exception ex) {
        ex.printStackTrace();
        new Alert(Alert.AlertType.ERROR, message + ":\n" + ex.getMessage()).showAndWait();
    }

    private Node header() {
        Label title = new Label("Routes");
        title.getStyleClass().add("h1");
        Label subHeading = new Label("Origin and destination pairs flights operate on");
        subHeading.getStyleClass().add("muted");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addButton = Ui.primaryButton("+ Add Route");
        addButton.setOnAction(e -> openDialog(null));

        HBox row = new HBox(new VBox(4, title, subHeading), spacer, addButton);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private Node search() {
        searchField.setPromptText("Search by airport code");
        searchField.getStyleClass().add("input");
        searchField.setPrefWidth(320);
        searchField.setMaxWidth(320);

        searchField.textProperty().addListener((obs, oldValue, newValue) -> {
            String q = newValue.toLowerCase().trim();
            visibleRoutes.setPredicate(r -> q.isEmpty()
                    || (r.getRouteId() + " " + r.getDepartureCode() + " " + r.getArrivalCode())
                    .toLowerCase().contains(q));
        });

        return new HBox(searchField);
    }

    private Node table() {
        TableView<Route> table = new TableView<>(visibleRoutes);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setFixedCellSize(54);

        var height = Bindings.max(150, Bindings.size(visibleRoutes).multiply(54).add(46));
        table.prefHeightProperty().bind(height);
        table.minHeightProperty().bind(height);

        table.setPlaceholder(new Label("No routes found"));

        table.getColumns().addAll(
                textCol("ID", r -> String.valueOf(r.getRouteId()), true),
                textCol("ORIGIN", Route::getDepartureCode, false),
                textCol("DESTINATION", Route::getArrivalCode, false),
                actionCol());
        return table;
    }

    private TableColumn<Route, String> textCol(String title, Function<Route, String> value, boolean bold) {
        TableColumn<Route, String> col = new TableColumn<>(title);
        col.setCellValueFactory(c -> new SimpleStringProperty(value.apply(c.getValue())));
        if (bold) col.setStyle("-fx-font-weight:bold;");
        return col;
    }

    private TableColumn<Route, String> actionCol() {
        TableColumn<Route, String> col = new TableColumn<>("ACTIONS");
        col.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getRouteId())));
        col.setCellFactory(cc -> new TableCell<>() {
            private final Button edit = Ui.outlineButton("Edit");
            private final Button delete = Ui.outlineButton("Delete");
            private final HBox box = new HBox(8, edit, delete);

            {
                box.setAlignment(Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(String id, boolean empty) {
                super.updateItem(id, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }
                Route route = getTableView().getItems().get(getIndex());
                edit.setOnAction(e -> openDialog(route));
                delete.setOnAction(e -> deleteRoute(route));
                setGraphic(box);
            }
        });
        return col;
    }
}