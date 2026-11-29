package com.lostlink.client.ui;

import com.lostlink.client.service.Async;
import com.lostlink.client.service.RmiClient;
import com.lostlink.client.service.Session;
import com.lostlink.common.dto.UserDTO;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public final class ProfilePage {

    private ProfilePage() {}

    public static Node create() {
        UserDTO user = Session.user();

        Label heading = new Label("Mon profil");
        heading.getStyleClass().add("page-title");
        Label sub = new Label("Gérez vos informations personnelles.");
        sub.getStyleClass().add("muted");

        // ----- identity block -----
        Label avatar = new Label(Labels.initials(user.fullName()));
        avatar.getStyleClass().add("avatar-large");
        Label displayName = new Label(user.fullName());
        displayName.getStyleClass().add("section-title");
        Label since = new Label("Membre depuis le " + Labels.date(user.createdAt().toLocalDate()));
        since.getStyleClass().add("muted");
        HBox identity = new HBox(18, avatar, new VBox(4, displayName, since));
        identity.setAlignment(Pos.CENTER_LEFT);

        // ----- fields -----
        TextField name = new TextField(user.fullName());
        TextField email = new TextField(user.email());
        email.setDisable(true);
        TextField phone = new TextField(user.phone() == null ? "" : user.phone());
        phone.setPromptText("Optionnel");
        TextField status = new TextField(Labels.userType(user.userType()));
        status.setDisable(true);

        Label hint = new Label("L'email et le statut ne peuvent pas être modifiés.");
        hint.getStyleClass().add("hint");

        Label error = Ui.errorLabel();
        Button save = new Button("Enregistrer les modifications");
        save.getStyleClass().add("btn-primary");
        save.setOnAction(e -> {
            Ui.hideError(error);
            String newName = name.getText().trim();
            String newPhone = phone.getText().trim();
            if (newName.length() < 2) {
                Ui.showError(error, "Le nom doit contenir au moins 2 caractères.");
                return;
            }
            String token = Session.token();
            save.setDisable(true);
            save.setText("Enregistrement...");
            Async.run(
                    () -> RmiClient.auth().updateProfile(token, newName, newPhone),
                    updated -> {
                        Session.updateUser(updated);
                        displayName.setText(updated.fullName());
                        avatar.setText(Labels.initials(updated.fullName()));
                        phone.setText(updated.phone() == null ? "" : updated.phone());
                        MainShell.refreshUser();
                        MainShell.toast("Profil mis à jour.");
                        save.setDisable(false);
                        save.setText("Enregistrer les modifications");
                    },
                    message -> {
                        Ui.showError(error, message);
                        save.setDisable(false);
                        save.setText("Enregistrer les modifications");
                    });
        });

        VBox card = new VBox(18, identity,
                Ui.field("Nom complet", name),
                Ui.field("Email", email),
                Ui.row(Ui.field("Téléphone", phone), Ui.field("Statut", status)),
                hint, error, save);
        card.getStyleClass().add("detail-card");
        card.setMaxWidth(640);

        VBox content = new VBox(24, new VBox(4, heading, sub), card);
        content.setPadding(new Insets(32));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("page-scroll");
        return scroll;
    }
}