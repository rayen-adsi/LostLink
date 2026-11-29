package com.lostlink.client.ui;

import com.lostlink.client.service.Async;
import com.lostlink.client.service.RmiClient;
import com.lostlink.client.service.Session;
import com.lostlink.common.enums.ReportStatus;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public final class DashboardPage {

    private DashboardPage() {}

    public static Node create(Runnable onDeclareLost, Runnable onDeclareFound, Runnable onSeeAll) {
        String firstName = Session.user().fullName().trim().split("\\s+")[0];
        Label hello = new Label("Bonjour, " + firstName);
        hello.getStyleClass().add("page-title");
        Label sub = new Label("Voici un aperçu de vos déclarations.");
        sub.getStyleClass().add("muted");

        Button lost = new Button("Déclarer un objet perdu");
        lost.getStyleClass().add("btn-primary");
        lost.setOnAction(e -> onDeclareLost.run());
        Button found = new Button("Déclarer un objet trouvé");
        found.getStyleClass().add("btn-secondary");
        found.setOnAction(e -> onDeclareFound.run());
        HBox actions = new HBox(12, lost, found);

        Label active = statValue();
        Label matched = statValue();
        Label returned = statValue();
        HBox stats = new HBox(16,
                statCard("Déclarations actives", active),
                statCard("Correspondances", matched),
                statCard("Objets restitués", returned));
        for (Node n : stats.getChildren()) {
            HBox.setHgrow(n, Priority.ALWAYS);
        }

        Label sectionTitle = new Label("Mes dernières déclarations");
        sectionTitle.getStyleClass().add("section-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button seeAll = Ui.linkButton("Voir tout");
        seeAll.setOnAction(e -> onSeeAll.run());
        HBox sectionHeader = new HBox(sectionTitle, spacer, seeAll);
        sectionHeader.setAlignment(Pos.CENTER_LEFT);

        VBox list = new VBox(10);
        Label loading = new Label("Chargement...");
        loading.getStyleClass().add("muted");
        list.getChildren().add(loading);

        Async.run(
                () -> RmiClient.reports().getMyReports(Session.token()),
                reports -> {
                    active.setText(String.valueOf(
                            reports.stream().filter(r -> r.status() == ReportStatus.ACTIVE).count()));
                    matched.setText(String.valueOf(
                            reports.stream().filter(r -> r.status() == ReportStatus.MATCHED).count()));
                    returned.setText(String.valueOf(
                            reports.stream().filter(r -> r.status() == ReportStatus.RETURNED).count()));

                    list.getChildren().clear();
                    if (reports.isEmpty()) {
                        list.getChildren().add(emptyState());
                    } else {
                        reports.stream().limit(5).forEach(r -> list.getChildren().add(
                                ReportCard.open(ReportCard.create(r), () -> MainShell.openDetail(r, "dashboard"))));
                    }
                },
                message -> {
                    Label error = Ui.errorLabel();
                    Ui.showError(error, message);
                    list.getChildren().setAll(error);
                });

        VBox content = new VBox(24, new VBox(4, hello, sub), actions, stats, sectionHeader, list);
        content.setPadding(new Insets(32));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("page-scroll");
        return scroll;
    }

    private static VBox statCard(String label, Label value) {
        Label l = new Label(label);
        l.getStyleClass().add("stat-label");
        VBox card = new VBox(6, value, l);
        card.getStyleClass().add("stat-card");
        card.setPrefWidth(0);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private static Label statValue() {
        Label value = new Label("–");
        value.getStyleClass().add("stat-value");
        return value;
    }

    private static VBox emptyState() {
        Label title = new Label("Aucune déclaration pour le moment");
        title.getStyleClass().add("card-title");
        Label hint = new Label("Déclarez un objet perdu ou trouvé pour commencer.");
        hint.getStyleClass().add("muted");
        VBox box = new VBox(6, title, hint);
        box.getStyleClass().add("empty-box");
        return box;
    }
}