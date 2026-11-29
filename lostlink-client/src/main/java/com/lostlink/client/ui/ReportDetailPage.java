package com.lostlink.client.ui;

import com.lostlink.client.service.Async;
import com.lostlink.client.service.RmiClient;
import com.lostlink.client.service.Session;
import com.lostlink.common.dto.ReportDTO;
import com.lostlink.common.enums.ReportStatus;
import com.lostlink.common.enums.ReportType;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

import java.io.ByteArrayInputStream;

public final class ReportDetailPage {

    private static final double IMG_W = 340;
    private static final double IMG_H = 260;

    private ReportDetailPage() {}

    public static Node create(ReportDTO r, Runnable onBack, Runnable onEdit) {
        boolean mine = r.ownerId() == Session.user().id();
        boolean lost = r.type() == ReportType.LOST;

        Button back = Ui.linkButton("← Retour");
        back.setOnAction(e -> onBack.run());
        HBox backRow = new HBox(back);
        backRow.setAlignment(Pos.CENTER_LEFT);

        // ----- photo -----
        Label noPhoto = new Label("Aucune photo");
        noPhoto.getStyleClass().add("muted");
        ImageView photo = new ImageView();
        photo.setFitWidth(IMG_W);
        photo.setFitHeight(IMG_H);
        photo.setPreserveRatio(true);
        StackPane imageBox = new StackPane(noPhoto, photo);
        imageBox.getStyleClass().add("image-box");
        imageBox.setMinSize(IMG_W, IMG_H);
        imageBox.setPrefSize(IMG_W, IMG_H);
        imageBox.setMaxSize(IMG_W, IMG_H);
        Rectangle clip = new Rectangle(IMG_W, IMG_H);
        clip.setArcWidth(32);
        clip.setArcHeight(32);
        imageBox.setClip(clip);

        if (r.hasImage()) {
            noPhoto.setText("Chargement...");
            Async.run(
                    () -> RmiClient.reports().getReportImage(Session.token(), r.id()),
                    bytes -> {
                        photo.setImage(new Image(new ByteArrayInputStream(bytes)));
                        noPhoto.setVisible(false);
                    },
                    message -> noPhoto.setText("Image indisponible"));
        }

        // ----- badges and title -----
        Label typeBadge = new Label(Labels.type(r.type()).toUpperCase());
        typeBadge.getStyleClass().addAll("badge", lost ? "badge-lost" : "badge-found");
        Label status = new Label(Labels.status(r.status()));
        status.getStyleClass().addAll("chip", "chip-" + r.status().name().toLowerCase());
        HBox badges = new HBox(10, typeBadge, status);
        badges.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label(r.title());
        title.getStyleClass().add("page-title");
        title.setWrapText(true);

        // ----- information grid -----
        GridPane grid = new GridPane();
        grid.setHgap(36);
        grid.setVgap(16);
        grid.add(info("Catégorie", r.categoryName()), 0, 0);
        grid.add(info(lost ? "Lieu de la perte" : "Lieu de la découverte", r.locationName()), 1, 0);
        grid.add(info(lost ? "Date de la perte" : "Date de la découverte", Labels.date(r.eventDate())), 0, 1);
        grid.add(info("Publiée le", Labels.date(r.createdAt().toLocalDate())), 1, 1);
        grid.add(info("Couleur", orDash(r.color())), 0, 2);
        grid.add(info("Marque", orDash(r.brand())), 1, 2);
        grid.add(info("Publiée par", mine ? r.ownerName() + " (vous)" : r.ownerName()), 0, 3);

        // ----- description -----
        Label descTitle = new Label("DESCRIPTION");
        descTitle.getStyleClass().add("field-label");
        Label desc = new Label(r.description());
        desc.getStyleClass().add("info-value");
        desc.setWrapText(true);
        VBox descBox = new VBox(6, descTitle, desc);

        VBox details = new VBox(16, badges, title, grid, descBox);
        details.getChildren().add(privacyBlock(r, mine));

        if (mine && r.status() != ReportStatus.RETURNED) {
            Button edit = new Button("Modifier la déclaration");
            edit.getStyleClass().add("btn-secondary");
            edit.setOnAction(e -> onEdit.run());
            details.getChildren().add(edit);
        }
        HBox.setHgrow(details, Priority.ALWAYS);

        HBox card = new HBox(28, imageBox, details);
        card.getStyleClass().add("detail-card");
        card.setAlignment(Pos.TOP_LEFT);

        VBox page = new VBox(18, backRow, card);
        page.setPadding(new Insets(32));
        page.setMaxWidth(1000);

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("page-scroll");
        return scroll;
    }

    /** The owner sees the private details; everybody else only sees a privacy notice. */
    private static Node privacyBlock(ReportDTO r, boolean mine) {
        if (mine) {
            Label t = new Label("DÉTAILS PRIVÉS (VISIBLES PAR VOUS UNIQUEMENT)");
            t.getStyleClass().add("private-title");
            String text = r.privateDetails() == null || r.privateDetails().isBlank()
                    ? "Aucun détail privé renseigné."
                    : r.privateDetails();
            Label v = new Label(text);
            v.getStyleClass().add("info-value");
            v.setWrapText(true);
            VBox box = new VBox(6, t, v);
            box.getStyleClass().add("private-box");
            return box;
        }
        Label notice = new Label("Les informations permettant de vérifier la propriété de l'objet ne sont pas "
                + "affichées publiquement. Si une correspondance est détectée avec l'une de vos déclarations, "
                + "vous pourrez échanger avec cette personne par la messagerie.");
        notice.getStyleClass().add("notice");
        notice.setWrapText(true);
        return notice;
    }

    private static VBox info(String label, String value) {
        Label l = new Label(label.toUpperCase());
        l.getStyleClass().add("field-label");
        Label v = new Label(value);
        v.getStyleClass().add("info-value");
        v.setWrapText(true);
        return new VBox(4, l, v);
    }

    private static String orDash(String s) {
        return s == null || s.isBlank() ? "—" : s;
    }
}