package com.lostlink.client.ui;

import com.lostlink.client.service.Async;
import com.lostlink.client.service.RmiClient;
import com.lostlink.client.service.Session;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

public final class LoginView {

    private LoginView() {}

    public static Parent create() {
        Label title = new Label("Bon retour");
        title.getStyleClass().add("form-title");
        Label subtitle = new Label("Connectez-vous pour retrouver vos objets.");
        subtitle.getStyleClass().add("form-subtitle");

        TextField email = new TextField();
        email.setPromptText("prenom.nom@exemple.tn");
        PasswordField password = new PasswordField();
        password.setPromptText("Votre mot de passe");

        Label error = Ui.errorLabel();
        Button login = Ui.primaryButton("Se connecter");
        login.setDefaultButton(true);

        Label question = new Label("Pas encore de compte ?");
        question.getStyleClass().add("muted");
        Button toRegister = Ui.linkButton("Créer un compte");
        toRegister.setOnAction(e -> SceneManager.showRegister());
        HBox footer = new HBox(4, question, toRegister);
        footer.setAlignment(Pos.CENTER);

        login.setOnAction(e -> {
            Ui.hideError(error);
            String mail = email.getText().trim();
            String pwd = password.getText();
            if (mail.isEmpty() || pwd.isEmpty()) {
                Ui.showError(error, "Veuillez saisir votre email et votre mot de passe.");
                return;
            }
            login.setDisable(true);
            login.setText("Connexion...");
            Async.run(
                    () -> RmiClient.auth().login(mail, pwd),
                    result -> {
                        Session.start(result);
                        SceneManager.showHome();
                    },
                    message -> {
                        Ui.showError(error, message);
                        login.setDisable(false);
                        login.setText("Se connecter");
                    });
        });

        VBox form = new VBox(18,
                title, subtitle,
                Ui.field("Email", email),
                Ui.field("Mot de passe", password),
                error, login, footer);
        form.setPadding(new Insets(8));
        VBox.setMargin(subtitle, new Insets(-8, 0, 10, 0));
        return AuthLayout.build(form);
    }
}