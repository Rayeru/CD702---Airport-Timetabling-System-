package com.example.airporttimetable.views;

import com.example.airporttimetable.components.FlightDialog;
import com.example.airporttimetable.components.Ui;
import com.example.airporttimetable.models.Conflict;
import com.example.airporttimetable.models.Flight;
import com.example.airporttimetable.services.ConflictDetectionService;
import com.example.airporttimetable.services.FlightService;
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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

public class TimetableView extends VBox {

    private static final String CONFLICT = "CONFLICT";

    private final FlightService service = new FlightService();
    private final ConflictDetectionService conflictService = new ConflictDetectionService();

    private final ObservableList<Flight> flights = FXCollections.observableArrayList();
    private final FilteredList<Flight> visibleFlights = new FilteredList<>(flights);

    private final List<Conflict> conflicts = new ArrayList<>();
    private final Set<String> conflictedFlights = new HashSet<>();

    private final TextField searchField = new TextField();
    private final ComboBox<String> statusFilter = new ComboBox<>(
            FXCollections.observableArrayList("All statuses", "SCHEDULED", "DEPARTED", "CANCELLED", CONFLICT));
    private final HBox kpiRow = new HBox(16);
    private final VBox conflictBox = new VBox(6);

    private int activeAircraftCount = 0;

    public TimetableView() {
        super(20);
        setPadding(new Insets(28, 32, 28, 32));
        getChildren().addAll(header(), kpiRow, conflictBox, filters(), table());
        loadFlights();
    }


    private void loadFlights() {
        loadConflicts();
        try {
            flights.setAll(service.getAllFlights());
            activeAircraftCount = service.getActiveAircraft().size();
        } catch (SQLException ex) {
            showError("Could not load flights", ex);
        }
        refreshKpis();
        refreshConflictBox();
    }

    private void loadConflicts() {
        conflicts.clear();
        conflictedFlights.clear();
        try {
            conflicts.addAll(conflictService.detectAll());
            for (Conflict c : conflicts) {
                for (String number : flightNumbersOf(c)) {
                    conflictedFlights.add(number);
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    private List<String> flightNumbersOf(Conflict c) {
        List<String> numbers = new ArrayList<>();
        String raw = String.valueOf(c.getFlights()).replace("[", "").replace("]", "");
        for (String part : raw.split(",")) {
            String n = part.trim().toUpperCase();
            if (!n.isEmpty()) numbers.add(n);
        }
        return numbers;
    }

    private boolean isInConflict(Flight f) {
        return !"CANCELLED".equals(f.getStatus())
                && conflictedFlights.contains(f.getFlightNumber().toUpperCase());
    }

    private String effectiveStatus(Flight f) {
        return isInConflict(f) ? CONFLICT : f.getStatus();
    }

    private String conflictDetailsFor(Flight f) {
        StringBuilder sb = new StringBuilder();
        for (Conflict c : conflicts) {
            if (flightNumbersOf(c).contains(f.getFlightNumber().toUpperCase())) {
                if (sb.length() > 0) sb.append("\n\n");
                sb.append(c.getType()).append(": ").append(c.getDetails());
            }
        }
        return sb.toString();
    }

    private void openDialog(Flight existing) {
        boolean saved = FlightDialog.show(getScene().getWindow(), service, existing);
        if (saved) loadFlights();
    }

    private void deleteFlight(Flight flight) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete flight " + flight.getFlightNumber() + "?\nIts airport slots will be deleted too.",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;

        try {
            service.deleteFlight(flight.getFlightId());
            loadFlights();
        } catch (SQLException ex) {
            showError("Could not delete flight", ex);
        }
    }

    private void showError(String message, Exception ex) {
        ex.printStackTrace();
        new Alert(Alert.AlertType.ERROR, message + ":\n" + ex.getMessage()).showAndWait();
    }

    private Node header() {
        Label title = new Label("Flight timetable");
        title.getStyleClass().add("h1");
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.UK));
        Label subHeading = new Label(today + " · create, search and modify flights");
        subHeading.getStyleClass().add("muted");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button newFlight = Ui.primaryButton("+ New flight");
        newFlight.setOnAction(e -> openDialog(null));

        HBox row = new HBox(new VBox(4, title, subHeading), spacer, newFlight);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void refreshKpis() {
        long departed = flights.stream().filter(f -> "DEPARTED".equals(f.getStatus())).count();
        long aircraftInUse = flights.stream()
                .filter(f -> !"CANCELLED".equals(f.getStatus()))
                .map(Flight::getAircraftId).distinct().count();

        kpiRow.getChildren().setAll(
                kpiCard("Total flights", String.valueOf(flights.size()), false),
                kpiCard("Departed", String.valueOf(departed), false),
                kpiCard("Conflicts", String.valueOf(conflicts.size()), !conflicts.isEmpty()),
                kpiCard("Aircraft in use", aircraftInUse + " / " + activeAircraftCount, false));
    }

    /** Lists each detected conflict under the cards and hidden when there are none. */
    private void refreshConflictBox() {
        conflictBox.getChildren().clear();
        boolean any = !conflicts.isEmpty();
        conflictBox.setVisible(any);
        conflictBox.setManaged(any);
        if (!any) return;

        Label heading = new Label("Detected conflicts");
        heading.setStyle("-fx-font-weight:bold;");
        conflictBox.getChildren().add(heading);

        for (Conflict c : conflicts) {
            Label l = new Label(c.getType() + " [" + String.join(", ", flightNumbersOf(c)) + "]: " + c.getDetails());
            l.setWrapText(true);
            l.getStyleClass().add("kpi-red");
            conflictBox.getChildren().add(l);
        }
    }

    private Node kpiCard(String label, String value, boolean red) {
        Label l = new Label(label);
        l.getStyleClass().add("muted");
        Label n = new Label(value);
        n.getStyleClass().add("kpi-number");
        if (red) n.getStyleClass().add("kpi-red");

        VBox card = Ui.card();
        card.getStyleClass().add("kpi-card");
        if (red) card.getStyleClass().add("kpi-card-alert");
        card.setSpacing(4);
        card.getChildren().addAll(l, n);

        card.setPrefWidth(10);
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private Node filters() {
        searchField.setPromptText("Search flight, route or aircraft...");
        searchField.getStyleClass().add("input");
        searchField.setPrefWidth(320);

        statusFilter.setValue("All statuses");
        statusFilter.getStyleClass().add("input");
        statusFilter.setPrefWidth(160);

        searchField.textProperty().addListener((obs, o, n) -> applyFilter());
        statusFilter.valueProperty().addListener((obs, o, n) -> applyFilter());

        return new HBox(12, searchField, statusFilter);
    }

    private void applyFilter() {
        String q = searchField.getText().toLowerCase().trim();
        String status = statusFilter.getValue();

        visibleFlights.setPredicate(f -> {
            String text = (f.getFlightNumber() + " " + f.getRouteText() + " " + f.getAircraftModel()).toLowerCase();
            boolean matchesText = q.isEmpty() || text.contains(q);
            boolean matchesStatus = status == null || status.equals("All statuses")
                    || effectiveStatus(f).equals(status);
            return matchesText && matchesStatus;
        });
    }

    private Node table() {
        TableView<Flight> table = new TableView<>(visibleFlights);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setFixedCellSize(54);

        var height = Bindings.max(150, Bindings.size(visibleFlights).multiply(54).add(46));
        table.prefHeightProperty().bind(height);
        table.minHeightProperty().bind(height);

        table.setPlaceholder(new Label("No flights found"));

        table.getColumns().addAll(
                textCol("FLIGHT", Flight::getFlightNumber, true),
                textCol("ROUTE", Flight::getRouteText, false),
                textCol("DEPARTURE", Flight::getDepartureTimeText, false),
                textCol("ARRIVAL", Flight::getArrivalTimeText, false),
                textCol("AIRCRAFT", Flight::getAircraftModel, false),
                statusCol(),
                actionCol());

        table.setRowFactory(tv -> new TableRow<>() {
            @Override
            protected void updateItem(Flight f, boolean empty) {
                super.updateItem(f, empty);
                getStyleClass().remove("row-conflict");
                if (empty || f == null) {
                    setTooltip(null);
                    return;
                }
                if (isInConflict(f)) {
                    getStyleClass().add("row-conflict");
                    setTooltip(new Tooltip(conflictDetailsFor(f)));
                } else {
                    setTooltip(null);
                }
            }
        });
        return table;
    }

    private TableColumn<Flight, String> textCol(String title, Function<Flight, String> value, boolean bold) {
        TableColumn<Flight, String> col = new TableColumn<>(title);
        col.setCellValueFactory(c -> new SimpleStringProperty(value.apply(c.getValue())));
        if (bold) col.setStyle("-fx-font-weight:bold;");
        return col;
    }

    private TableColumn<Flight, String> statusCol() {
        TableColumn<Flight, String> col = new TableColumn<>("STATUS");
        col.setCellValueFactory(c -> new SimpleStringProperty(effectiveStatus(c.getValue())));
        col.setCellFactory(cc -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setGraphic(null);
                    return;
                }
                String color = switch (status) {
                    case "SCHEDULED" -> "green";
                    case CONFLICT, "CANCELLED" -> "red";
                    case "DEPARTED" -> "dark";
                    default -> "blue";
                };
                String label = status.charAt(0) + status.substring(1).toLowerCase();
                setGraphic(Ui.badge(label, color));
            }
        });
        return col;
    }

    private TableColumn<Flight, String> actionCol() {
        TableColumn<Flight, String> col = new TableColumn<>("ACTIONS");
        col.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFlightNumber()));
        col.setCellFactory(cc -> new TableCell<>() {
            private final Button edit = Ui.outlineButton("Edit");
            private final Button delete = Ui.outlineButton("Delete");
            private final HBox box = new HBox(8, edit, delete);

            {
                box.setAlignment(Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(String number, boolean empty) {
                super.updateItem(number, empty);
                if (empty || getIndex() < 0 || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                    return;
                }
                Flight flight = getTableView().getItems().get(getIndex());
                edit.setOnAction(e -> openDialog(flight));
                delete.setOnAction(e -> deleteFlight(flight));
                setGraphic(box);
            }
        });
        return col;
    }
}