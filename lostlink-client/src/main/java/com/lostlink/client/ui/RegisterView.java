package com.lostlink.client.ui;

import com.lostlink.client.service.Async;
import com.lostlink.client.service.RmiClient;
import com.lostlink.client.service.Session;
import com.lostlink.common.enums.UserType;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

public final class RegisterView {

    private RegisterView() {}

    public static Parent create() {
        Label title = new Label("Créer un compte");
        title.getStyleClass().add("form-title");
        Label subtitle = new Label("Rejoignez LostLink avec votre email de la faculté.");
        subtitle.getStyleClass().add("form-subtitle");

        TextField name = new TextField();
        name.setPromptText("Prénom et nom");
        TextField email = new TextField();
        email.setPromptText("prenom.nom@exemple.tn");
        TextField phone = new TextField();
        phone.setPromptText("Optionnel");

        ComboBox<UserType> status = new ComboBox<>();
        status.getItems().addAll(UserType.values());
        status.setValue(UserType.STUDENT);
        status.setConverter(new StringConverter<>() {
            @Override
            public String toString(UserType type) {
                if (type == null) return "";
                return switch (type) {
                    case STUDENT -> "Étudiant";
                    case TEACHER -> "Enseignant";
                    case STAFF -> "Personnel";
                };
            }

            @Override
            public UserType fromString(String s) {
                return null;
            }
        });

        PasswordField password = new PasswordField();
        password.setPromptText("8 caractères minimum");
        PasswordField confirm = new PasswordField();
        confirm.setPromptText("Confirmer");

        Label error = Ui.errorLabel();
        Button register = Ui.primaryButton("Créer mon compte");
        register.setDefaultButton(true);

        Label question = new Label("Déjà inscrit ?");
        question.getStyleClass().add("muted");
        Button toLogin = Ui.linkButton("Se connecter");
        toLogin.setOnAction(e -> SceneManager.showLogin());
        HBox footer = new HBox(4, question, toLogin);
        footer.setAlignment(Pos.CENTER);

        register.setOnAction(e -> {
            Ui.hideError(error);
            String fullName = name.getText().trim();
            String mail = email.getText().trim();
            String tel = phone.getText().trim();
            String pwd = password.getText();
            UserType type = status.getValue();

            if (fullName.isEmpty() || mail.isEmpty() || pwd.isEmpty()) {
                Ui.showError(error, "Veuillez remplir tous les champs obligatoires.");
                return;
            }
            if (pwd.length() < 8) {
                Ui.showError(error, "Le mot de passe doit contenir au moins 8 caractères.");
                return;
            }
            if (!pwd.equals(confirm.getText())) {
                Ui.showError(error, "Les mots de passe ne correspondent pas.");
                return;
            }

            register.setDisable(true);
            register.setText("Création...");
            Async.run(
                    () -> {
                        RmiClient.auth().register(fullName, mail, pwd, type, tel.isEmpty() ? null : tel);
                        return RmiClient.auth().login(mail, pwd); // log in right after registering
                    },
                    result -> {
                        Session.start(result);
                        SceneManager.showHome();
                    },
                    message -> {
                        Ui.showError(error, message);
                        register.setDisable(false);
                        register.setText("Créer mon compte");
                    });
        });

        VBox form = new VBox(16,
                title, subtitle,
                Ui.field("Nom complet", name),
                Ui.field("Email", email),
                Ui.row(Ui.field("Téléphone", phone), Ui.field("Statut", status)),
                Ui.row(Ui.field("Mot de passe", password), Ui.field("Confirmation", confirm)),
                error, register, footer);
        form.setPadding(new Insets(8));
        VBox.setMargin(subtitle, new Insets(-8, 0, 6, 0));
        return AuthLayout.build(form);
    }
}