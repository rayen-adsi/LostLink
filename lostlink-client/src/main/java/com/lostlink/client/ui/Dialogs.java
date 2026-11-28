package com.lostlink.client.ui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;

public final class Dialogs {

    private Dialogs() {}

    /** Returns true if the user clicked the confirm button. */
    public static boolean confirm(String header, String message, String confirmLabel) {
        ButtonType ok = new ButtonType(confirmLabel, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = new Alert(Alert.AlertType.NONE, message, ok, cancel);
        alert.setTitle("LostLink");
        alert.setHeaderText(header);
        alert.initOwner(SceneManager.stage());
        alert.getDialogPane().getStylesheets().add(SceneManager.stylesheet());
        return alert.showAndWait().filter(b -> b == ok).isPresent();
    }
}