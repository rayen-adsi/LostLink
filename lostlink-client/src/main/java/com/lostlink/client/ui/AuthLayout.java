package com.lostlink.client.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public final class AuthLayout {

    private AuthLayout() {}

    public static Parent build(VBox form) {
        // ----- Left: brand panel -----
        Label lost = new Label("Lost");
        lost.getStyleClass().add("brand-title");
        Label link = new Label("Link");
        link.getStyleClass().addAll("brand-title", "brand-title-accent");
        HBox title = new HBox(lost, link);

        Region line = new Region();
        line.getStyleClass().add("brand-line");
        line.setMinHeight(2);
        line.setPrefHeight(2);
        line.setMaxHeight(2);
        line.setMaxWidth(64);

        Label slogan = new Label("Connecting Lost Items with Their Owners.");
        slogan.getStyleClass().add("brand-slogan");
        slogan.setWrapText(true);

        VBox features = new VBox(14,
                feature("Rapprochement automatique des objets"),
                feature("Notifications en temps réel"),
                feature("Messagerie privée et sécurisée"));
        VBox.setMargin(features, new Insets(28, 0, 0, 0));

        VBox brand = new VBox(20, title, line, slogan, features);
        brand.setAlignment(Pos.CENTER_LEFT);
        brand.getStyleClass().add("brand-panel");

        // ----- Right: form -----
        form.setMaxWidth(420);
        StackPane centered = new StackPane(form);
        centered.getStyleClass().add("form-panel");

        ScrollPane scroll = new ScrollPane(centered);
        scroll.getStyleClass().add("form-scroll");
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        // ----- 45% / 55% split -----
        GridPane grid = new GridPane();
        ColumnConstraints left = new ColumnConstraints();
        left.setPercentWidth(45);
        ColumnConstraints right = new ColumnConstraints();
        right.setPercentWidth(55);
        grid.getColumnConstraints().addAll(left, right);
        RowConstraints row = new RowConstraints();
        row.setPercentHeight(100);
        grid.getRowConstraints().add(row);
        grid.add(brand, 0, 0);
        grid.add(scroll, 1, 0);
        return grid;
    }

    private static HBox feature(String text) {
        Region dot = new Region();
        dot.getStyleClass().add("brand-dot");
        dot.setMinSize(8, 8);
        dot.setPrefSize(8, 8);
        dot.setMaxSize(8, 8);
        Label label = new Label(text);
        label.getStyleClass().add("brand-feature");
        HBox box = new HBox(12, dot, label);
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }
}