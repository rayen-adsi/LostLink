package com.lostlink.client.ui;

import com.lostlink.client.service.Async;
import com.lostlink.client.service.RmiClient;
import com.lostlink.client.service.Session;
import com.lostlink.common.dto.MatchDTO;
import com.lostlink.common.dto.ReportDTO;
import com.lostlink.common.enums.MatchLevel;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import com.lostlink.common.enums.ReportStatus;

public final class MatchesPage {

    private MatchesPage() {}

    public static Node create() {
        Label heading = new Label("Correspondances");
        heading.getStyleClass().add("page-title");
        Label sub = new Label("Ce sont des suggestions automatiques : elles ne prouvent pas la propriété d'un objet.");
        sub.getStyleClass().add("muted");

        VBox list = new VBox(10);
        Label loading = new Label("Chargement...");
        loading.getStyleClass().add("muted");
        list.getChildren().add(loading);

        String token = Session.token();
        Async.run(
                () -> RmiClient.matches().getMyMatches(token),
                matches -> {
                    list.getChildren().clear();
                    if (matches.isEmpty()) {
                        list.getChildren().add(emptyState());
                        return;
                    }
                    for (MatchDTO m : matches) {
                        list.getChildren().add(card(m));
                    }
                },
                message -> {
                    Label error = Ui.errorLabel();
                    Ui.showError(error, message);
                    list.getChildren().setAll(error);
                });

        VBox content = new VBox(24, new VBox(4, heading, sub), list);
        content.setPadding(new Insets(32));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("page-scroll");
        return scroll;
    }

    private static Node card(MatchDTO m) {
        long me = Session.user().id();
        boolean iLost = m.lostReport().ownerId() == me;
        ReportDTO mine = iLost ? m.lostReport() : m.foundReport();
        ReportDTO other = iLost ? m.foundReport() : m.lostReport();

        Label percent = new Label(Math.round(m.score()) + " %");
        percent.getStyleClass().add("score-value");
        VBox scoreBox = new VBox(percent);
        scoreBox.getStyleClass().add("score-box");

        Label yours = new Label("Votre déclaration : " + mine.title());
        yours.getStyleClass().add("card-title");
        Label match = new Label((iLost ? "Objet trouvé : " : "Objet perdu : ") + other.title()
                + "   ·   " + other.locationName() + "   ·   " + Labels.date(other.eventDate()));
        match.getStyleClass().add("muted");
        VBox text = new VBox(4, yours, match);
        HBox.setHgrow(text, Priority.ALWAYS);

        boolean closed = m.lostReport().status() == ReportStatus.RETURNED
                || m.foundReport().status() == ReportStatus.RETURNED;
        Label level = new Label(closed ? "Clôturée" : Labels.level(m.level()));
        level.getStyleClass().addAll("chip", closed ? "chip-returned"
                : m.level() == MatchLevel.VERY_LIKELY ? "chip-active" : "chip-matched");
        HBox card = new HBox(16, scoreBox, text, level);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("report-card");
        return ReportCard.open(card, () -> MainShell.openMatch(m));
    }

    private static VBox emptyState() {
        Label t = new Label("Aucune correspondance pour le moment");
        t.getStyleClass().add("card-title");
        Label h = new Label("Dès qu'une déclaration correspond à la vôtre, elle apparaît ici.");
        h.getStyleClass().add("muted");
        VBox box = new VBox(6, t, h);
        box.getStyleClass().add("empty-box");
        return box;
    }
}