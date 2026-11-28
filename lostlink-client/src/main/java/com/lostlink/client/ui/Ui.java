package com.lostlink.client.ui;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public final class Ui {

    private Ui() {}

    public static VBox field(String labelText, Control control) {
        Label label = new Label(labelText.toUpperCase());
        label.getStyleClass().add("field-label");
        control.setMaxWidth(Double.MAX_VALUE);
        return new VBox(6, label, control);
    }

    /** Puts nodes side by side with equal width. */
    public static HBox row(Node... nodes) {
        HBox box = new HBox(14, nodes);
        for (Node n : nodes) {
            HBox.setHgrow(n, Priority.ALWAYS);
            if (n instanceof VBox v) {
                v.setPrefWidth(0);
                v.setMaxWidth(Double.MAX_VALUE);
            }
        }
        return box;
    }

    public static Label errorLabel() {
        Label label = new Label();
        label.getStyleClass().add("error-label");
        label.setWrapText(true);
        hideError(label);
        return label;
    }

    public static void showError(Label label, String message) {
        label.setText(message);
        label.setManaged(true);
        label.setVisible(true);
    }

    public static void hideError(Label label) {
        label.setText("");
        label.setManaged(false);
        label.setVisible(false);
    }

    public static Button primaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("btn-primary");
        button.setMaxWidth(Double.MAX_VALUE);
        return button;
    }

    public static Button linkButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("btn-link");
        return button;
    }
}