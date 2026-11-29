package com.lostlink.client.ui;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public final class SceneManager {

    private static Stage stage;

    private SceneManager() {}

    public static void init(Stage primaryStage) {
        stage = primaryStage;
        stage.setTitle("LostLink");
        stage.setMinWidth(1000);
        stage.setMinHeight(660);
        stage.setMaximized(true);
    }

    public static Stage stage() {
        return stage;
    }

    public static String stylesheet() {
        return SceneManager.class.getResource("/css/lostlink.css").toExternalForm();
    }

    private static void show(Parent root) {
        Scene scene = stage.getScene();
        if (scene == null) {
            scene = new Scene(root, 1150, 720);
            scene.getStylesheets().add(stylesheet());
            stage.setScene(scene);
        } else {
            scene.setRoot(root);
        }
    }

    public static void showLogin()    { show(LoginView.create()); }
    public static void showRegister() { show(RegisterView.create()); }
    public static void showHome()     { show(MainShell.create()); }
}