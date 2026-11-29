package com.lostlink.client.ui;

import com.lostlink.client.service.Async;
import com.lostlink.client.service.RmiClient;
import com.lostlink.client.service.Session;
import com.lostlink.common.dto.MatchDTO;
import com.lostlink.common.dto.ReportDTO;
import com.lostlink.common.enums.MatchLevel;
import com.lostlink.common.enums.ReportStatus;
import com.lostlink.common.enums.ReportType;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public final class MatchDetailPage {

    private MatchDetailPage() {}

    public static Node create(MatchDTO m, Runnable onBack) {
        long me = Session.user().id();

        Button back = Ui.linkButton("← Retour");
        back.setOnAction(e -> onBack.run());

        Label title = new Label("Correspondance à " + Math.round(m.score()) + " %");
        title.getStyleClass().add("page-title");
        Label level = new Label(Labels.level(m.level()));
        level.getStyleClass().addAll("chip", m.level() == MatchLevel.VERY_LIKELY ? "chip-active" : "chip-matched");
        HBox titleRow = new HBox(16, title, level);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label notice = new Label("Une correspondance automatique est une suggestion, pas une preuve de "
                + "propriété. Vérifiez les informations avec l'autre personne avant toute restitution.");
        notice.getStyleClass().add("notice");
        notice.setWrapText(true);

        // ----- score breakdown -----
        Label breakdownTitle = new Label("Détail du score");
        breakdownTitle.getStyleClass().add("section-title");
        VBox breakdown = new VBox(12, breakdownTitle,
                scoreRow("Catégorie (20 %)", m.scoreCategory()),
                scoreRow("Description (25 %)", m.scoreDescription()),
                scoreRow("Lieu (25 %)", m.scoreLocation()),
                scoreRow("Date (15 %)", m.scoreDate()),
                scoreRow("Caractéristiques (15 %)", m.scoreFeatures()));
        breakdown.getStyleClass().add("detail-card");

        // ----- the two reports side by side -----
        VBox lostPanel = reportPanel("Objet perdu", m.lostReport(), me, m.id());
        VBox foundPanel = reportPanel("Objet trouvé", m.foundReport(), me, m.id());
        HBox panels = new HBox(18, lostPanel, foundPanel);
        HBox.setHgrow(lostPanel, Priority.ALWAYS);
        HBox.setHgrow(foundPanel, Priority.ALWAYS);

        Button contact = new Button("Contacter l'autre personne");
        contact.getStyleClass().add("btn-primary");
        contact.setOnAction(e -> MainShell.openChat(m.id()));
        HBox contactRow = new HBox(contact);

        VBox page = new VBox(18, back, titleRow, notice, breakdown, panels, contactRow);
        page.setPadding(new Insets(32));
        page.setMaxWidth(1000);

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("page-scroll");
        return scroll;
    }

    private static HBox scoreRow(String label, double value) {
        Label name = new Label(label);
        name.getStyleClass().add("info-value");
        name.setMinWidth(190);

        ProgressBar bar = new ProgressBar(value / 100.0);
        bar.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(bar, Priority.ALWAYS);

        Label number = new Label(Math.round(value) + " / 100");
        number.getStyleClass().add("muted");
        number.setMinWidth(70);
        number.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(14, name, bar, number);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static VBox reportPanel(String heading, ReportDTO r, long me, long matchId) {
        boolean mine = r.ownerId() == me;

        Label head = new Label(heading.toUpperCase() + (mine ? "  ·  VOTRE DÉCLARATION" : ""));
        head.getStyleClass().add("field-label");
        Label title = new Label(r.title());
        title.getStyleClass().add("card-title");
        title.setWrapText(true);
        Label statusChip = new Label(Labels.status(r.status()));
        statusChip.getStyleClass().addAll("chip", "chip-" + r.status().name().toLowerCase());

        VBox box = new VBox(10, head, title, statusChip,
                line("Catégorie", r.categoryName()),
                line("Lieu", r.locationName()),
                line("Date", Labels.date(r.eventDate())),
                line("Couleur", orDash(r.color())),
                line("Marque", orDash(r.brand())),
                line("Description", r.description()),
                line("Publiée par", mine ? r.ownerName() + " (vous)" : r.ownerName()));

        if (r.privateDetails() != null && !r.privateDetails().isBlank()) {
            Label t = new Label("DÉTAILS PRIVÉS (VISIBLES PAR VOUS UNIQUEMENT)");
            t.getStyleClass().add("private-title");
            Label v = new Label(r.privateDetails());
            v.getStyleClass().add("info-value");
            v.setWrapText(true);
            VBox priv = new VBox(6, t, v);
            priv.getStyleClass().add("private-box");
            box.getChildren().add(priv);
        }

        // Each owner can close their own report once the object has been returned
        if (mine && r.status() != ReportStatus.RETURNED) {
            boolean isFound = r.type() == ReportType.FOUND;
            Button close = new Button(isFound ? "Marquer comme restitué" : "J'ai récupéré mon objet");
            close.getStyleClass().addAll("btn-secondary", "btn-small");
            close.setOnAction(e -> {
                boolean ok = Dialogs.confirm(
                        isFound ? "Objet restitué ?" : "Objet récupéré ?",
                        isFound
                                ? "Confirmez-vous que « " + r.title() + " » a été remis à son propriétaire ?\n"
                                + "Cette action est définitive."
                                : "Confirmez-vous avoir récupéré « " + r.title() + " » ?\n"
                                + "Cette action est définitive.",
                        "Confirmer");
                if (!ok) {
                    return;
                }
                String token = Session.token();
                Async.run(() -> {
                    RmiClient.reports().markAsReturned(token, r.id());
                    return null;
                }, x -> {
                    MainShell.toast(isFound ? "Objet marqué comme restitué." : "Objet marqué comme récupéré.");
                    MainShell.openMatch(matchId); // reload the match with the new statuses
                }, MainShell::toast);
            });
            box.getChildren().add(close);
        }

        box.getStyleClass().add("detail-card");
        box.setPrefWidth(0);
        return box;
    }

    private static VBox line(String label, String value) {
        Label l = new Label(label.toUpperCase());
        l.getStyleClass().add("field-label");
        Label v = new Label(value);
        v.getStyleClass().add("info-value");
        v.setWrapText(true);
        return new VBox(2, l, v);
    }

    private static String orDash(String s) {
        return s == null || s.isBlank() ? "—" : s;
    }
}