package com.example.airporttimetable.views;

import com.example.airporttimetable.components.AirportSlotDialog;
import com.example.airporttimetable.components.Ui;
import com.example.airporttimetable.models.AirportSlot;
import com.example.airporttimetable.services.AirportSlotService;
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
import java.util.List;
import java.util.function.Function;

public class AirportSlotView extends VBox {

    private final AirportSlotService service = new AirportSlotService();

    private void openDialog(AirportSlot existing) {
        boolean saved = AirportSlotDialog.show(getScene().getWindow(), service, existing);
        if (saved) loadSlots();
    }
    private final ObservableList<AirportSlot> slots = FXCollections.observableArrayList();
    private final FilteredList<AirportSlot> visibleSlots = new FilteredList<>(slots);

    private final TextField searchField = new TextField();
    private final HBox kpiRow = new HBox(16);

    public AirportSlotView() {
        super(20);
        setPadding(new Insets(28, 32, 28, 32));

        slots.addListener((ListChangeListener<AirportSlot>) c -> refreshKpis());

        getChildren().addAll(header(), kpiRow, search(), table());
        loadSlots();
    }


    private void loadSlots() {
        try {
            slots.setAll(service.getAllSlots());
        } catch (SQLException ex) {
            showError("Could not load airport slots", ex);
        }
        refreshKpis();
    }

    private void deleteSlot(AirportSlot slot) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete slot " + slot.getSlotId() + " for flight " + slot.getFlightNumber() + "?",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;

        try {
            service.deleteSlot(slot.getSlotId());
            loadSlots();
        } catch (SQLException ex) {
            showError("Could not delete slot", ex);
        }
    }

    private void showError(String message, Exception ex) {
        ex.printStackTrace();
        new Alert(Alert.AlertType.ERROR, message + ":\n" + ex.getMessage()).showAndWait();
    }

    private Node header() {
        Label title = new Label("Airport Slots");
        title.getStyleClass().add("h1");
        Label subHeading = new Label("Each slot fits one arrival or departure");
        subHeading.getStyleClass().add("muted");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addButton = Ui.primaryButton("+ Add slot");
        addButton.setOnAction(e -> openDialog(null));

        HBox row = new HBox(new VBox(4, title, subHeading), spacer, addButton);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void refreshKpis() {
        long departures = slots.stream().filter(s -> "DEPARTURE".equals(s.getSlotType())).count();
        long arrivals = slots.stream().filter(s -> "ARRIVAL".equals(s.getSlotType())).count();
        long flights = slots.stream().map(AirportSlot::getFlightId).distinct().count();
        long conflicts = countOverlaps(slots);

        kpiRow.getChildren().setAll(
                kpiCard("Departure slots", String.valueOf(departures),
                        "Scheduled departure windows", "dark", false),
                kpiCard("Arrival slots", String.valueOf(arrivals),
                        "Scheduled arrival windows", "blue", false),
                kpiCard("Flights with slots", String.valueOf(flights),
                        "Distinct flights allocated", "green", false),
                kpiCard("Double bookings", String.valueOf(conflicts),
                        conflicts > 0 ? "Overlapping slots at one airport" : "No scheduling conflicts",
                        conflicts > 0 ? "red" : "muted", conflicts > 0));
    }

    /** Slots that overlap another slot of the same type at the same airport. */
    private long countOverlaps(List<AirportSlot> list) {
        return list.stream()
                .filter(s -> list.stream().anyMatch(o ->
                        o != s
                                && o.getAirportId() == s.getAirportId()
                                && o.getSlotType().equals(s.getSlotType())
                                && o.getStartTime().isBefore(s.getEndTime())
                                && o.getEndTime().isAfter(s.getStartTime())))
                .count();
    }

    private Node kpiCard(String label, String value, String subtitle, String dotColor, boolean red) {
        Label labelCard = new Label(label);
        labelCard.getStyleClass().add("kpi-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Region dot = new Region();
        dot.getStyleClass().addAll("kpi-dot", "kpi-dot-" + dotColor);

        HBox topRow = new HBox(8, labelCard, spacer, dot);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label valueCard = new Label(value);
        valueCard.getStyleClass().add("kpi-number");
        if (red) valueCard.getStyleClass().add("kpi-red");

        Label subCard = new Label(subtitle);
        subCard.getStyleClass().add("kpi-sub");
        if (red) subCard.getStyleClass().add("kpi-red");

        VBox card = Ui.card();
        card.getStyleClass().add("kpi-card");
        if (red) card.getStyleClass().add("kpi-card-alert");
        card.setSpacing(6);
        card.getChildren().addAll(topRow, valueCard, subCard);

        card.setPrefWidth(10);
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private Node search() {
        searchField.setPromptText("Search slot, airport, flight or type...");
        searchField.getStyleClass().add("input");
        searchField.setPrefWidth(320);
        searchField.setMaxWidth(320);

        searchField.textProperty().addListener((obs, oldValue, newValue) -> {
            String q = newValue.toLowerCase().trim();
            visibleSlots.setPredicate(s -> q.isEmpty()
                    || (s.getSlotId() + " " + s.getSlotType() + " " + s.getAirportCode() + " "
                    + s.getFlightNumber() + " " + s.getStartTimeText() + " " + s.getEndTimeText())
                    .toLowerCase().contains(q));
        });

        return new HBox(searchField);
    }

    private Node table() {
        TableView<AirportSlot> table = new TableView<>(visibleSlots);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setFixedCellSize(54);

        var height = Bindings.max(150, Bindings.size(visibleSlots).multiply(54).add(46));
        table.prefHeightProperty().bind(height);
        table.minHeightProperty().bind(height);

        table.setPlaceholder(new Label("No slots found"));

        table.getColumns().addAll(
                textCol("ID", s -> String.valueOf(s.getSlotId()), true),
                slotTypeCol(),
                textCol("AIRPORT", AirportSlot::getAirportCode, false),
                flightCol(),
                textCol("START", AirportSlot::getStartTimeText, false),
                textCol("END", AirportSlot::getEndTimeText, false),
                actionCol());
        return table;
    }

    private TableColumn<AirportSlot, String> textCol(String title, Function<AirportSlot, String> value, boolean bold) {
        TableColumn<AirportSlot, String> col = new TableColumn<>(title);
        col.setCellValueFactory(c -> new SimpleStringProperty(value.apply(c.getValue())));
        if (bold) col.setStyle("-fx-font-weight:bold;");
        return col;
    }

    private TableColumn<AirportSlot, String> slotTypeCol() {
        TableColumn<AirportSlot, String> col = new TableColumn<>("SLOT TYPE");
        col.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSlotType()));
        col.setCellFactory(cc -> new TableCell<>() {
            @Override
            protected void updateItem(String type, boolean empty) {
                super.updateItem(type, empty);
                if (empty || type == null) {
                    setGraphic(null);
                    return;
                }
                boolean arrival = type.equals("ARRIVAL");
                setGraphic(Ui.badge(arrival ? "Arrival" : "Departure", arrival ? "blue" : "grey"));
            }
        });
        return col;
    }

    private TableColumn<AirportSlot, String> flightCol() {
        TableColumn<AirportSlot, String> col = new TableColumn<>("FLIGHT");
        col.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFlightNumber()));
        col.setCellFactory(cc -> new TableCell<>() {
            @Override
            protected void updateItem(String flight, boolean empty) {
                super.updateItem(flight, empty);
                if (empty || flight == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label l = new Label(flight);
                l.setStyle("-fx-font-weight:bold;");
                setText(null);
                setGraphic(l);
            }
        });
        return col;
    }

    private TableColumn<AirportSlot, String> actionCol() {
        TableColumn<AirportSlot, String> col = new TableColumn<>("ACTIONS");
        col.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getSlotId())));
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
                AirportSlot slot = getTableView().getItems().get(getIndex());
                edit.setOnAction(e -> openDialog(slot));
                delete.setOnAction(e -> deleteSlot(slot));
                setGraphic(box);
            }
        });
        return col;
    }
}