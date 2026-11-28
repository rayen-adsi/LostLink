package com.lostlink.client.ui;

import com.lostlink.client.service.Async;
import com.lostlink.client.service.RmiClient;
import com.lostlink.client.service.Session;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public final class HomeView {

    private HomeView() {}

    public static Parent create() {
        Label logo = new Label("LostLink");
        logo.getStyleClass().add("topbar-logo");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label who = new Label(Session.user().fullName());
        who.getStyleClass().add("muted");

        Button logout = new Button("Déconnexion");
        logout.getStyleClass().add("btn-secondary");
        logout.setOnAction(e -> {
            String token = Session.token();
            Async.run(() -> {
                RmiClient.auth().logout(token);
                return null;
            }, r -> {}, m -> {});
            Session.clear();
            SceneManager.showLogin();
        });

        HBox topbar = new HBox(16, logo, spacer, who, logout);
        topbar.setAlignment(Pos.CENTER_LEFT);
        topbar.getStyleClass().add("topbar");

        Label welcome = new Label("Bienvenue, " + Session.user().fullName());
        welcome.getStyleClass().add("page-title");
        Label soon = new Label("Le tableau de bord arrive à l'étape suivante.");
        soon.getStyleClass().add("muted");
        VBox center = new VBox(10, welcome, soon);
        center.setAlignment(Pos.CENTER);

        BorderPane root = new BorderPane();
        root.setTop(topbar);
        root.setCenter(center);
        return root;
    }
}