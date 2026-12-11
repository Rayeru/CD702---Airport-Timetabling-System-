package com.example.airporttimetable.views;

import com.example.airporttimetable.components.AirportDialog;
import com.example.airporttimetable.components.Ui;
import com.example.airporttimetable.models.Airport;
import com.example.airporttimetable.services.AirportService;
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

public class AirportsView extends VBox {

    private final AirportService service = new AirportService();

    private final ObservableList<Airport> airports = FXCollections.observableArrayList();
    private final FilteredList<Airport> visibleAirports = new FilteredList<>(airports);
    private final TextField searchField = new TextField();

    public AirportsView() {
        super(20);
        setPadding(new Insets(28, 32, 28, 32));
        getChildren().addAll(header(), search(), table());
        loadAirports();
    }

    private void loadAirports() {
        try {
            airports.setAll(service.getAllAirports());
        } catch (SQLException ex) {
            showError("Could not load airports", ex);
        }
    }

    private void openDialog(Airport existing) {
        boolean saved = AirportDialog.show(getScene().getWindow(), service, existing);
        if (saved) loadAirports();
    }

    private void deleteAirport(Airport airport) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete airport " + airport.getCode() + " (" + airport.getName() + ")?",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;

        try {
            service.deleteAirport(airport.getAirportId());
            loadAirports();
        } catch (SQLException ex) {
            showError("Could not delete airport. It may still be used by a route or slot", ex);
        }
    }

    private void showError(String message, Exception ex) {
        ex.printStackTrace();
        new Alert(Alert.AlertType.ERROR, message + ":\n" + ex.getMessage()).showAndWait();
    }

    private Node header() {
        Label title = new Label("Airports");
        title.getStyleClass().add("h1");
        Label subHeading = new Label("Airports served by Brighton Airline");
        subHeading.getStyleClass().add("muted");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addButton = Ui.primaryButton("+ Add Airport");
        addButton.setOnAction(e -> openDialog(null));

        HBox row = new HBox(new VBox(4, title, subHeading), spacer, addButton);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private Node search() {
        searchField.setPromptText("Search code, name or location");
        searchField.getStyleClass().add("input");
        searchField.setPrefWidth(320);
        searchField.setMaxWidth(320);

        searchField.textProperty().addListener((obs, oldValue, newValue) -> {
            String q = newValue.toLowerCase().trim();
            visibleAirports.setPredicate(a -> q.isEmpty()
                    || (a.getCode() + " " + a.getName() + " " + a.getLocation()).toLowerCase().contains(q));
        });

        return new HBox(searchField);
    }

    private Node table() {
        TableView<Airport> table = new TableView<>(visibleAirports);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setFixedCellSize(54);

        var height = Bindings.max(150, Bindings.size(visibleAirports).multiply(54).add(46));
        table.prefHeightProperty().bind(height);
        table.minHeightProperty().bind(height);

        table.setPlaceholder(new Label("No airports found"));

        table.getColumns().addAll(
                textCol("CODE", Airport::getCode, true),
                textCol("NAME", Airport::getName, false),
                textCol("LOCATION", Airport::getLocation, false),
                actionCol());
        return table;
    }

    private TableColumn<Airport, String> textCol(String title, Function<Airport, String> value, boolean bold) {
        TableColumn<Airport, String> col = new TableColumn<>(title);
        col.setCellValueFactory(c -> new SimpleStringProperty(value.apply(c.getValue())));
        if (bold) col.setStyle("-fx-font-weight:bold;");
        return col;
    }

    private TableColumn<Airport, String> actionCol() {
        TableColumn<Airport, String> col = new TableColumn<>("ACTIONS");
        col.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCode()));
        col.setCellFactory(cc -> new TableCell<>() {
            private final Button edit = Ui.outlineButton("Edit");
            private final Button delete = Ui.outlineButton("Delete");
            private final HBox box = new HBox(8, edit, delete);

            {
                box.setAlignment(Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(String code, boolean empty) {
                super.updateItem(code, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }
                Airport airport = getTableView().getItems().get(getIndex());
                edit.setOnAction(e -> openDialog(airport));
                delete.setOnAction(e -> deleteAirport(airport));
                setGraphic(box);
            }
        });
        return col;
    }
}