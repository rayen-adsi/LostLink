package com.lostlink.client.ui;

import com.lostlink.client.service.Async;
import com.lostlink.client.service.RmiClient;
import com.lostlink.client.service.Session;
import com.lostlink.common.dto.NotificationDTO;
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

public final class NotificationsPage {

    private NotificationsPage() {}

    public static Node create() {
        Label heading = new Label("Notifications");
        heading.getStyleClass().add("page-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button markAll = new Button("Tout marquer comme lu");
        markAll.getStyleClass().addAll("btn-secondary", "btn-small");
        HBox header = new HBox(heading, spacer, markAll);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox list = new VBox(10);

        markAll.setOnAction(e -> {
            String token = Session.token();
            Async.run(() -> {
                RmiClient.notifications().markAllAsRead(token);
                return null;
            }, x -> {
                load(list);
                MainShell.refreshBadge();
            }, MainShell::toast);
        });

        load(list);

        VBox content = new VBox(24, header, list);
        content.setPadding(new Insets(32));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("page-scroll");
        return scroll;
    }

    private static void load(VBox list) {
        String token = Session.token();
        Async.run(
                () -> RmiClient.notifications().getMyNotifications(token),
                items -> {
                    list.getChildren().clear();
                    if (items.isEmpty()) {
                        list.getChildren().add(emptyState());
                        return;
                    }
                    for (NotificationDTO n : items) {
                        list.getChildren().add(card(n, list));
                    }
                },
                message -> {
                    Label error = Ui.errorLabel();
                    Ui.showError(error, message);
                    list.getChildren().setAll(error);
                });
    }

    private static Node card(NotificationDTO n, VBox list) {
        Label dot = new Label("●");
        dot.getStyleClass().add(n.read() ? "notif-dot-read" : "notif-dot-unread");

        Label message = new Label(n.message());
        message.setWrapText(true);
        message.getStyleClass().add(n.read() ? "muted" : "card-title");
        Label when = new Label(Labels.dateTime(n.createdAt()));
        when.getStyleClass().add("hint");
        VBox text = new VBox(4, message, when);
        HBox.setHgrow(text, Priority.ALWAYS);

        HBox card = new HBox(14, dot, text);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("report-card");
        if (!n.read()) {
            card.getStyleClass().add("notif-unread");
        }

        return ReportCard.open(card, () -> {
            String token = Session.token();
            if (!n.read()) {
                Async.run(() -> {
                    RmiClient.notifications().markAsRead(token, n.id());
                    return null;
                }, x -> MainShell.refreshBadge(), m -> { });
            }
            if (n.matchId() != null) {
                MainShell.openMatch(n.matchId());
            } else if (!n.read()) {
                load(list);
            }
        });
    }

    private static VBox emptyState() {
        Label t = new Label("Aucune notification");
        t.getStyleClass().add("card-title");
        Label h = new Label("Vous serez prévenu ici dès qu'une correspondance est détectée.");
        h.getStyleClass().add("muted");
        VBox box = new VBox(6, t, h);
        box.getStyleClass().add("empty-box");
        return box;
    }
}