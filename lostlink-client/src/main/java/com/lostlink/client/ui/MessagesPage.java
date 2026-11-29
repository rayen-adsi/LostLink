package com.lostlink.client.ui;

import com.lostlink.client.service.Async;
import com.lostlink.client.service.ChatClient;
import com.lostlink.client.service.RmiClient;
import com.lostlink.client.service.Session;
import com.lostlink.common.chat.ChatProtocol;
import com.lostlink.common.dto.MatchDTO;
import com.lostlink.common.dto.ReportDTO;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class MessagesPage {

    // The conversation currently displayed (used by the shell to decide whether to show a toast)
    private static Long openMatchId;
    private static Node openPane;

    private MessagesPage() {}

    public static boolean isOpen(long matchId) {
        return openMatchId != null && openMatchId == matchId && openPane != null && openPane.getScene() != null;
    }

    /** initialMatchId: the conversation to open directly, or null. */
    public static Node create(Long initialMatchId) {
        StackPane holder = new StackPane(PlaceholderPage.create("Sélectionnez une conversation",
                "Vos conversations apparaissent dès qu'une correspondance est détectée."));
        HBox.setHgrow(holder, Priority.ALWAYS);

        VBox list = new VBox(10);
        Label loading = new Label("Chargement...");
        loading.getStyleClass().add("muted");
        list.getChildren().add(loading);

        ScrollPane listScroll = new ScrollPane(list);
        listScroll.setFitToWidth(true);
        listScroll.getStyleClass().add("page-scroll");
        listScroll.setPrefWidth(310);
        listScroll.setMinWidth(310);
        listScroll.setMaxWidth(310);

        List<Node> rows = new ArrayList<>();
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
                        Node row = conversationRow(m);
                        rows.add(row);
                        row.setOnMouseClicked(e -> select(m, row, rows, holder));
                        list.getChildren().add(row);
                        if (initialMatchId != null && initialMatchId == m.id()) {
                            select(m, row, rows, holder);
                        }
                    }
                },
                message -> {
                    Label error = Ui.errorLabel();
                    Ui.showError(error, message);
                    list.getChildren().setAll(error);
                });

        HBox root = new HBox(18, listScroll, holder);
        root.setPadding(new Insets(24));
        return root;
    }

    private static void select(MatchDTO m, Node row, List<Node> rows, StackPane holder) {
        for (Node r : rows) {
            r.getStyleClass().remove("conv-selected");
        }
        row.getStyleClass().add("conv-selected");
        holder.getChildren().setAll(conversation(m));
    }

    // ---------- left column ----------

    private static Node conversationRow(MatchDTO m) {
        long me = Session.user().id();
        boolean iLost = m.lostReport().ownerId() == me;
        ReportDTO mine = iLost ? m.lostReport() : m.foundReport();
        ReportDTO other = iLost ? m.foundReport() : m.lostReport();

        Label name = new Label(other.ownerName());
        name.getStyleClass().add("card-title");
        Label about = new Label(mine.title() + "  ·  " + Math.round(m.score()) + " %");
        about.getStyleClass().add("muted");
        about.setWrapText(true);

        VBox row = new VBox(4, name, about);
        row.getStyleClass().add("conv-item");
        return row;
    }

    // ---------- right column: one conversation ----------

    private static Node conversation(MatchDTO m) {
        long me = Session.user().id();
        long matchId = m.id();
        boolean iLost = m.lostReport().ownerId() == me;
        ReportDTO other = iLost ? m.foundReport() : m.lostReport();

        // ----- header -----
        Label name = new Label(other.ownerName());
        name.getStyleClass().add("card-title");
        Label about = new Label("Correspondance à " + Math.round(m.score()) + " %  ·  " + Labels.level(m.level()));
        about.getStyleClass().add("muted");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button seeMatch = Ui.linkButton("Voir la correspondance");
        seeMatch.setOnAction(e -> MainShell.openMatch(m));
        HBox header = new HBox(12, new VBox(2, name, about), spacer, seeMatch);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("chat-header");

        // ----- messages -----
        VBox messages = new VBox(8);
        messages.setPadding(new Insets(16));
        Label loading = new Label("Chargement...");
        loading.getStyleClass().add("muted");
        messages.getChildren().add(loading);

        ScrollPane scroll = new ScrollPane(messages);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("page-scroll");
        messages.heightProperty().addListener((obs, oldValue, newValue) -> scroll.setVvalue(1.0));
        VBox.setVgrow(scroll, Priority.ALWAYS);

        Label status = Ui.errorLabel();
        status.setPadding(new Insets(0, 16, 6, 16));

        // ----- input -----
        TextField input = new TextField();
        input.setPromptText("Écrire un message...");
        input.textProperty().addListener((obs, oldText, newText) -> {
            if (newText != null && newText.length() > ChatProtocol.MAX_MESSAGE_LENGTH) {
                input.setText(oldText);
            }
        });
        HBox.setHgrow(input, Priority.ALWAYS);
        Button send = new Button("Envoyer");
        send.getStyleClass().add("btn-primary");
        HBox inputBar = new HBox(10, input, send);
        inputBar.setAlignment(Pos.CENTER);
        inputBar.getStyleClass().add("chat-input-bar");

        VBox pane = new VBox(header, scroll, status, inputBar);
        pane.getStyleClass().add("chat-panel");

        // ----- sending -----
        Runnable sendAction = () -> {
            String text = input.getText().replaceAll("[\\r\\n]+", " ").strip();
            if (text.isEmpty()) {
                return;
            }
            Ui.hideError(status);
            input.clear();
            Async.run(() -> {
                ChatClient.connect(); // reconnects if the line was lost
                ChatClient.send(matchId, text);
                return null;
            }, r -> { }, message -> {
                Ui.showError(status, message);
                input.setText(text); // give the text back so nothing is lost
            });
        };
        send.setOnAction(e -> sendAction.run());
        input.setOnAction(e -> sendAction.run());

        // ----- receiving -----
        Set<Long> shown = new HashSet<>(); // message ids already displayed (history and live can overlap)
        ChatClient.Listener listener = new ChatClient.Listener() {
            @Override
            public void onMessage(ChatClient.ChatMessage msg) {
                if (pane.getScene() == null) {
                    ChatClient.removeListener(this); // this conversation is no longer displayed
                    return;
                }
                if (msg.matchId() != matchId || !shown.add(msg.id())) {
                    return;
                }
                Ui.hideError(status);
                messages.getChildren().remove(loading);
                messages.getChildren().add(bubble(msg, msg.senderId() == me));
            }

            @Override
            public void onHistoryEnd(long id) {
                if (pane.getScene() == null) {
                    ChatClient.removeListener(this);
                    return;
                }
                if (id != matchId) {
                    return;
                }
                messages.getChildren().remove(loading);
                if (shown.isEmpty()) {
                    Label hint = new Label("Aucun message pour le moment. Écrivez le premier !");
                    hint.getStyleClass().add("muted");
                    messages.getChildren().add(hint);
                }
            }

            @Override
            public void onError(String message) {
                if (pane.getScene() == null) {
                    ChatClient.removeListener(this);
                    return;
                }
                Ui.showError(status, message);
            }

            @Override
            public void onDisconnected() {
                if (pane.getScene() == null) {
                    ChatClient.removeListener(this);
                    return;
                }
                Ui.showError(status, "Connexion à la messagerie perdue. Reconnexion automatique...");
            }
        };

        openMatchId = matchId;   // before requesting the history, so the shell does not show a toast
        openPane = pane;
        ChatClient.addListener(listener);
        Async.run(() -> {
            ChatClient.connect();
            ChatClient.requestHistory(matchId);
            return null;
        }, r -> { }, message -> {
            messages.getChildren().remove(loading);
            Ui.showError(status, message);
        });

        return pane;
    }

    private static Node bubble(ChatClient.ChatMessage msg, boolean mine) {
        Label text = new Label(msg.text());
        text.setWrapText(true);
        text.setMaxWidth(440);
        text.getStyleClass().add("bubble-text");
        Label time = new Label(Labels.dateTime(msg.sentAt()));
        time.getStyleClass().add("bubble-time");

        VBox bubble = new VBox(4, text, time);
        bubble.getStyleClass().addAll("bubble", mine ? "bubble-mine" : "bubble-other");
        bubble.setMaxWidth(Region.USE_PREF_SIZE);

        HBox row = new HBox(bubble);
        row.setAlignment(mine ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        return row;
    }

    private static VBox emptyState() {
        Label t = new Label("Aucune conversation");
        t.getStyleClass().add("card-title");
        Label h = new Label("Elles apparaissent dès qu'une correspondance est détectée.");
        h.getStyleClass().add("muted");
        h.setWrapText(true);
        VBox box = new VBox(6, t, h);
        box.getStyleClass().add("empty-box");
        return box;
    }
}