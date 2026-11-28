package com.lostlink.client.ui;

import com.lostlink.common.dto.ReportDTO;
import com.lostlink.common.enums.ReportType;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

public final class ReportCard {

    private ReportCard() {}

    public static Node create(ReportDTO report) {
        return createWithActions(report, null);
    }

    /** actions may be null. It is shown at the right end of the card. */
    public static Node createWithActions(ReportDTO report, Node actions) {
        Label badge = new Label(Labels.type(report.type()).toUpperCase());
        badge.getStyleClass().addAll("badge", report.type() == ReportType.LOST ? "badge-lost" : "badge-found");

        Label title = new Label(report.title());
        title.getStyleClass().add("card-title");
        Label meta = new Label(report.categoryName() + "   ·   " + report.locationName()
                + "   ·   " + Labels.date(report.eventDate()));
        meta.getStyleClass().add("muted");
        VBox text = new VBox(4, title, meta);
        HBox.setHgrow(text, Priority.ALWAYS);

        Label status = new Label(Labels.status(report.status()));
        status.getStyleClass().addAll("chip", "chip-" + report.status().name().toLowerCase());

        HBox card = new HBox(16, badge, text, status);
        if (actions != null) {
            card.getChildren().add(actions);
        }
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("report-card");
        return card;
    }
}