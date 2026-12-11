package com.example.airporttimetable;

import com.example.airporttimetable.views.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.*;
import javafx.scene.shape.SVGPath;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public class MainShell extends BorderPane {

    private static final String ICON_TIMETABLE =
            "M8 2v4M16 2v4M3 10h18M5 4h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2z";

    private static final String ICON_AIRCRAFTS =
            "M17.8 19.2 16 11l3.5-3.5C21 6 21.5 4 21 3c-1-.5-3 0-4.5 1.5L13 8 4.8 6.2c-.5-.1-.9.1-1.1.5l-.3.5c-.2.5-.1 1 .3 1.3L9 12l-2 3H4l-1 1 3 2 2 3 1-1v-3l3-2 3.5 5.3c.3.4.8.5 1.3.3l.5-.2c.4-.3.6-.7.5-1.2z";

    private static final String ICON_ROUTES =
            "M3 19a3 3 0 1 0 6 0a3 3 0 1 0-6 0"
                    + "M9 19h8.5a3.5 3.5 0 0 0 0-7h-11a3.5 3.5 0 0 1 0-7H15"
                    + "M15 5a3 3 0 1 0 6 0a3 3 0 1 0-6 0";

    private static final String ICON_AIRPORTS =
            "M18.2 12.27 20 6H4l1.8 6.27a1 1 0 0 0 .95.73h10.5a1 1 0 0 0 .96-.73z"
                    + "M8 13v9M16 22v-9M9 6l1 7M15 6l-1 7M12 6V2M13 2h-2";

    private static final String ICON_AIRPORT_SLOTS =
            "M2 12a10 10 0 1 0 20 0a10 10 0 1 0-20 0"
                    + "M12 6v6l4 2";

    private final StackPane content = new StackPane();
    private final Map<String, Button> navButtons = new LinkedHashMap<>();
    private final Label breadCrumbMain = new Label("Brighton Airline  /  ");
    private final Label breadCrumbCurrent = new Label();

    public MainShell() {
        getStyleClass().add("app-bg");
        setLeft(buildSidebar());
        setCenter(buildMain());
        navButtons.get("Timetable").fire();
    }

    private Node buildSidebar() {
        Label mark = new Label("BA");
        mark.getStyleClass().add("logo-mark");

        Label airportName = new Label("Brighton Airline");
        airportName.setStyle("-fx-font-weight: bold; -fx-font-size:15px;");

        HBox logo = new HBox(10, mark, airportName);
        logo.setAlignment(Pos.CENTER_LEFT);
        logo.setPadding(new Insets(4, 10, 20, 10));

        VBox sideBar = new VBox(2, logo);
        sideBar.getStyleClass().add("sidebar");
        sideBar.setPrefWidth(240);
        sideBar.setMinWidth(240);

        addNav(sideBar, "Timetable", ICON_TIMETABLE, TimetableView::new);
        addNav(sideBar, "Aircrafts", ICON_AIRCRAFTS, AirCraftView::new);
        addNav(sideBar, "Routes", ICON_ROUTES, RoutesCraftView::new);
        addNav(sideBar, "Airports", ICON_AIRPORTS, AirportsView::new);
        addNav(sideBar, "Airport slots", ICON_AIRPORT_SLOTS, AirportSlotView::new);
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label userAvatar = new Label("AP");
        userAvatar.getStyleClass().add("avatar");

        Label userName = new Label("Adarsha Pandey");
        userName.setStyle("-fx-font-weight:bold;");

        Label signOut = new Label("Sign out");
        signOut.getStyleClass().addAll("muted", "small");

        HBox userBox = new HBox(10, userAvatar, new VBox(userName, signOut));
        userBox.setAlignment(Pos.CENTER_LEFT);
        userBox.setPadding(new Insets(8, 10, 8, 10));

        sideBar.getChildren().addAll(spacer, userBox);
        return sideBar;

    }


    public void addNav(VBox sideBar, String label, Supplier<Node> page) {
        addNav(sideBar, label, null, page);
    }

    public void addNav(VBox sideBar, String label, String iconSvg, Supplier<Node> page) {
        Button sideBarButtons = new Button(label);
        sideBarButtons.getStyleClass().add("nav-item");
        sideBarButtons.setMaxWidth(Double.MAX_VALUE);
        sideBarButtons.setGraphicTextGap(10);
        if (iconSvg != null) {
            sideBarButtons.setGraphic(makeIcon(iconSvg, 16));
        }
        sideBarButtons.setOnAction(e -> {
            navButtons.values().forEach(x -> x.getStyleClass().remove("active"));
            sideBarButtons.getStyleClass().add("active");
            content.getChildren().setAll(page.get());
            breadCrumbCurrent.setText(label);
        });
        navButtons.put(label, sideBarButtons);
        sideBar.getChildren().add(sideBarButtons);
    }

    private Node makeIcon(String svgData, double size) {
        SVGPath path = new SVGPath();
        path.setContent(svgData);
        path.getStyleClass().add("svg-icon");
        double scale = size / 24.0;
        path.setScaleX(scale);
        path.setScaleY(scale);

        StackPane wrapper = new StackPane(new Group(path));
        wrapper.setMinSize(size, size);
        wrapper.setPrefSize(size, size);
        wrapper.setMaxSize(size, size);
        return wrapper;
    }

    ;


    private Node buildMain() {
        breadCrumbMain.getStyleClass().add("breadcrumb-main");
        breadCrumbCurrent.getStyleClass().add("breadcrumb-current");
        HBox breadCrumb = new HBox(0, breadCrumbMain, breadCrumbCurrent);
        breadCrumb.setAlignment(Pos.CENTER_LEFT);

        TextField search = new TextField();
        search.setPromptText("Search...");
        search.getStyleClass().add("input");
        search.setPrefWidth(260);
        search.setMaxWidth(260);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);


        HBox topBar = new HBox(breadCrumb, spacer, search);
        topBar.getStyleClass().add("topBar");
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setMinHeight(60);
        topBar.setPrefHeight(60);

        content.setAlignment(Pos.TOP_LEFT);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);

        VBox main = new VBox(topBar, scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return main;
    }

    private Node placeholder(String name) {
        Label l = new Label(name + " page (coming soon)");
        l.getStyleClass().add("h1");
        l.setPadding(new Insets(28, 32, 0, 32));
        return l;
    }

}
