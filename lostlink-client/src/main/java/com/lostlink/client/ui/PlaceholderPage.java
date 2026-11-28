package com.lostlink.client.ui;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public final class PlaceholderPage {

    private PlaceholderPage() {}

    public static Node create(String title, String text) {
        Label t = new Label(title);
        t.getStyleClass().add("placeholder-title");
        Label s = new Label(text);
        s.getStyleClass().add("muted");
        VBox box = new VBox(10, t, s);
        box.setAlignment(Pos.CENTER);
        return box;
    }
}