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
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

public final class MyReportsPage {

    private MyReportsPage() {}

    public static Node create(Runnable onNew, Consumer<ReportDTO> onEdit) {
        Label title = new Label("Mes déclarations");
        title.getStyleClass().add("page-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button add = new Button("Nouvelle déclaration");
        add.getStyleClass().add("btn-primary");
        add.setOnAction(e -> onNew.run());
        HBox header = new HBox(title, spacer, add);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox list = new VBox(10);
        load(list, onEdit);

        VBox content = new VBox(24, header, list);
        content.setPadding(new Insets(32));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("page-scroll");
        return scroll;
    }

    private static void load(VBox list, Consumer<ReportDTO> onEdit) {
        Label loading = new Label("Chargement...");
        loading.getStyleClass().add("muted");
        list.getChildren().setAll(loading);

        Async.run(
                () -> RmiClient.reports().getMyReports(Session.token()),
                reports -> {
                    list.getChildren().clear();
                    if (reports.isEmpty()) {
                        list.getChildren().add(emptyState());
                        return;
                    }
                    for (ReportDTO r : reports) {
                        Node card = ReportCard.createWithActions(r, actions(r, list, onEdit));
                        list.getChildren().add(ReportCard.open(card, () -> MainShell.openDetail(r, "mine")));
                    }
                },
                message -> {
                    Label error = Ui.errorLabel();
                    Ui.showError(error, message);
                    list.getChildren().setAll(error);
                });
    }

    private static Node actions(ReportDTO r, VBox list, Consumer<ReportDTO> onEdit) {
        HBox box = new HBox(8);
        box.setAlignment(Pos.CENTER_RIGHT);

        if (r.status() != ReportStatus.RETURNED) {
            Button edit = small("Modifier", "btn-secondary");
            edit.setOnAction(e -> onEdit.accept(r));
            box.getChildren().add(edit);

            boolean isFound = r.type() == ReportType.FOUND;
            Button close = small(isFound ? "Marquer restitué" : "J'ai récupéré mon objet", "btn-secondary");
            close.setOnAction(e -> {
                boolean ok = Dialogs.confirm(
                        isFound ? "Objet restitué ?" : "Objet récupéré ?",
                        isFound
                                ? "Confirmez-vous que « " + r.title() + " » a été remis à son propriétaire ?\n"
                                + "Cette action est définitive."
                                : "Confirmez-vous avoir récupéré « " + r.title() + " » ?\n"
                                + "Cette action est définitive.",
                        "Confirmer");
                if (!ok) return;
                Async.run(() -> {
                    RmiClient.reports().markAsReturned(Session.token(), r.id());
                    return null;
                }, x -> {
                    MainShell.toast(isFound ? "Objet marqué comme restitué." : "Objet marqué comme récupéré.");
                    load(list, onEdit);
                }, MainShell::toast);
            });
            box.getChildren().add(close);
        }

        Button delete = small("Supprimer", "btn-danger");
        delete.setOnAction(e -> {
            boolean ok = Dialogs.confirm("Supprimer la déclaration ?",
                    "« " + r.title() + " » sera supprimée définitivement.", "Supprimer");
            if (!ok) return;
            Async.run(() -> {
                RmiClient.reports().deleteReport(Session.token(), r.id());
                return null;
            }, x -> {
                MainShell.toast("Déclaration supprimée.");
                load(list, onEdit);
            }, MainShell::toast);
        });
        box.getChildren().add(delete);
        return box;
    }

    private static Button small(String text, String styleClass) {
        Button b = new Button(text);
        b.getStyleClass().addAll(styleClass, "btn-small");
        return b;
    }

    private static VBox emptyState() {
        Label t = new Label("Vous n'avez encore publié aucune déclaration");
        t.getStyleClass().add("card-title");
        Label h = new Label("Cliquez sur « Nouvelle déclaration » pour commencer.");
        h.getStyleClass().add("muted");
        VBox box = new VBox(6, t, h);
        box.getStyleClass().add("empty-box");
        return box;
    }
}