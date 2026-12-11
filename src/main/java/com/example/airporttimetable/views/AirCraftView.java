package com.example.airporttimetable.views;

import com.example.airporttimetable.components.AircraftDialog;
import com.example.airporttimetable.components.Ui;
import com.example.airporttimetable.models.Aircraft;
import com.example.airporttimetable.services.AircraftService;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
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
import java.util.Optional;
import java.util.function.Function;

public class AirCraftView extends VBox {

    private final AircraftService service = new AircraftService();

    private final ObservableList<Aircraft> aircrafts = FXCollections.observableArrayList();
    private final FilteredList<Aircraft> visibleAircrafts = new FilteredList<>(aircrafts);

    private final TextField searchField = new TextField();
    private final HBox kpiRow = new HBox(16);

    public AirCraftView() {
        super(20);
        setPadding(new Insets(28, 32, 28, 32));

        aircrafts.addListener((ListChangeListener<Aircraft>) c -> refreshKpis());

        getChildren().addAll(header(), kpiRow, search(), table());
        loadAircraft();
    }

    private void loadAircraft() {
        try {
            aircrafts.setAll(service.getAllAircraft());
        } catch (SQLException ex) {
            showError("Could not load aircraft", ex);
        }
        refreshKpis(); // also covers the case where the list is empty
    }

    private void openDialog(Aircraft existing) {
        Optional<Aircraft> result = AircraftDialog.show(getScene().getWindow(), existing);
        result.ifPresent(updated -> {
            try {
                if (existing == null) {
                    service.addAircraft(updated.getModel(), updated.getStatus());
                } else {
                    service.updateAircraft(existing.getAircraftId(), updated.getModel(), updated.getStatus());
                }
                loadAircraft();
            } catch (SQLException ex) {
                showError("Could not save aircraft", ex);
            }
        });
    }

    private void showError(String message, Exception ex) {
        ex.printStackTrace();
        new Alert(Alert.AlertType.ERROR, message + ":\n" + ex.getMessage()).showAndWait();
    }


    private Node header() {
        Label title = new Label("Aircraft");
        title.getStyleClass().add("h1");
        Label subHeading = new Label("Fleet used for flight assignments");
        subHeading.getStyleClass().add("muted");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addButton = Ui.primaryButton("+ Add aircraft");
        addButton.setOnAction(e -> openDialog(null));

        HBox row = new HBox(new VBox(4, title, subHeading), spacer, addButton);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void refreshKpis() {
        long inService = aircrafts.stream().filter(a -> "ACTIVE".equals(a.getStatus())).count();
        long maintenance = aircrafts.stream().filter(a -> "DORMANT".equals(a.getStatus())).count();

        kpiRow.getChildren().setAll(
                kpiCard("Fleet size", String.valueOf(aircrafts.size())),
                kpiCard("In service", String.valueOf(inService)),
                kpiCard("Maintenance", String.valueOf(maintenance)));
    }

    private Node kpiCard(String label, String value) {
        Label l = new Label(label);
        l.getStyleClass().add("muted");
        Label n = new Label(value);
        n.getStyleClass().add("kpi-number");

        VBox card = Ui.card();
        card.getStyleClass().add("kpi-card");
        card.setSpacing(4);
        card.getChildren().addAll(l, n);

        card.setPrefWidth(10);
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private Node search() {
        searchField.setPromptText("Search aircraft or model...");
        searchField.getStyleClass().add("input");
        searchField.setPrefWidth(320);
        searchField.setMaxWidth(320);

        searchField.textProperty().addListener((obs, oldValue, newValue) -> {
            String q = newValue.toLowerCase().trim();
            visibleAircrafts.setPredicate(a ->
                    q.isEmpty() || (a.getAircraftId() + " " + a.getModel()).toLowerCase().contains(q));
        });

        return new HBox(searchField);
    }

    private Node table() {
        TableView<Aircraft> table = new TableView<>(visibleAircrafts);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setFixedCellSize(54);
        table.prefHeightProperty().bind(Bindings.size(visibleAircrafts).multiply(54).add(46));
        table.minHeightProperty().bind(table.prefHeightProperty());
        table.setPlaceholder(new Label("No aircraft found"));

        table.getColumns().addAll(
                textCol("ID", a -> String.valueOf(a.getAircraftId()), true),
                textCol("MODEL", Aircraft::getModel, false),
                statusCol(),
                editCol());
        return table;
    }

    private TableColumn<Aircraft, String> textCol(String title, Function<Aircraft, String> value, boolean bold) {
        TableColumn<Aircraft, String> col = new TableColumn<>(title);
        col.setCellValueFactory(c -> new SimpleStringProperty(value.apply(c.getValue())));
        if (bold) col.setStyle("-fx-font-weight:bold;");
        return col;
    }

    private TableColumn<Aircraft, String> statusCol() {
        TableColumn<Aircraft, String> col = new TableColumn<>("STATUS");
        col.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));
        col.setCellFactory(cc -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    return;
                }
                String color = status.equals("DORMANT") ? "amber" : "green";
                setGraphic(Ui.badge(status, color));
            }
        });
        return col;
    }

    private TableColumn<Aircraft, String> editCol() {
        TableColumn<Aircraft, String> col = new TableColumn<>("ACTIONS");
        col.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getAircraftId())));
        col.setCellFactory(cc -> new TableCell<>() {
            private final Button edit = Ui.outlineButton("Edit");

            @Override
            protected void updateItem(String id, boolean empty) {
                super.updateItem(id, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }
                edit.setOnAction(e -> openDialog(getTableView().getItems().get(getIndex())));
                setGraphic(edit);
            }
        });
        return col;
    }
}