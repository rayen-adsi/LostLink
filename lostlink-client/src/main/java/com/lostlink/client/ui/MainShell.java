package com.lostlink.client.ui;

import com.lostlink.client.service.Async;
import com.lostlink.client.service.ChatClient;
import com.lostlink.client.service.RmiClient;
import com.lostlink.client.service.Session;
import com.lostlink.common.dto.MatchDTO;
import com.lostlink.common.dto.ReportDTO;
import com.lostlink.common.enums.ReportType;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import javafx.scene.Cursor;

public final class MainShell {

    private static final int POLL_SECONDS = 5;

    private static MainShell current;

    private final BorderPane root = new BorderPane();
    private final StackPane content = new StackPane();
    private final Label toast = new Label();
    private final Label pageTitle = new Label();
    private final Label bellBadge = new Label("0");
    private final ToggleGroup navGroup = new ToggleGroup();
    private final Map<String, ToggleButton> navItems = new HashMap<>();
    private SequentialTransition toastAnimation;
    private Timeline poller;
    private int lastUnread = -1;
    private final Label avatar = new Label();
    private final Label userName = new Label();

    private MainShell() {
        root.setLeft(buildSidebar());

        toast.getStyleClass().add("toast");
        toast.setVisible(false);
        toast.setMouseTransparent(true);
        StackPane.setAlignment(toast, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(toast, new Insets(0, 28, 28, 0));
        StackPane body = new StackPane(content, toast);

        VBox right = new VBox(buildTopBar(), body);
        VBox.setVgrow(body, Priority.ALWAYS);
        root.setCenter(right);

        select("dashboard");
        setupChat();
        startPolling();
    }

    public static Parent create() {
        MainShell shell = new MainShell();
        current = shell;
        return shell.root;
    }

    // ---------- static helpers used by the pages ----------

    /** Shows a short message at the bottom right of the window. */
    public static void toast(String message) {
        if (current != null) {
            current.showToast(message);
        }
    }

    /** Asks the server for the unread count right now (after reading a notification, for example). */
    public static void refreshBadge() {
        if (current != null) {
            current.refreshUnread();
        }
    }
    /** Updates the name and the initials in the top bar after a profile change. */
    public static void refreshUser() {
        if (current != null) {
            current.avatar.setText(Labels.initials(Session.user().fullName()));
            current.userName.setText(Session.user().fullName());
        }
    }

    /** Opens the detail page of a report; backKey is the sidebar item to return to. */
    public static void openDetail(ReportDTO report, String backKey) {
        if (current != null) {
            current.showDetail(report, backKey);
        }
    }

    public static void openMatch(MatchDTO match) {
        if (current != null) {
            current.showMatch(match);
        }
    }

    /** Loads the match from the server, then opens it. */
    public static void openMatch(long matchId) {
        String token = Session.token();
        Async.run(
                () -> RmiClient.matches().getMatch(token, matchId),
                MainShell::openMatch,
                MainShell::toast);
    }

    /** Opens the Messages page directly on the conversation of this match. */
    public static void openChat(long matchId) {
        if (current != null) {
            current.showChat(matchId);
        }
    }

    // ---------- toast ----------

    private void showToast(String message) {
        if (toastAnimation != null) {
            toastAnimation.stop();
        }
        toast.setText(message);
        toast.setOpacity(0);
        toast.setVisible(true);
        FadeTransition in = new FadeTransition(Duration.millis(200), toast);
        in.setToValue(1);
        PauseTransition wait = new PauseTransition(Duration.seconds(2.5));
        FadeTransition out = new FadeTransition(Duration.millis(400), toast);
        out.setToValue(0);
        toastAnimation = new SequentialTransition(in, wait, out);
        toastAnimation.setOnFinished(e -> toast.setVisible(false));
        toastAnimation.play();
    }

    // ---------- chat connection ----------

    private void setupChat() {
        ChatClient.addListener(new ChatClient.Listener() {
            @Override
            public void onMessage(ChatClient.ChatMessage message) {
                boolean fromSomeoneElse = message.senderId() != Session.user().id();
                if (fromSomeoneElse && !MessagesPage.isOpen(message.matchId())) {
                    showToast("Nouveau message reçu.");
                }
            }
        });
        ensureChatConnection();
    }

    /** Silent: if the chat server is down, the next tick (5 seconds later) tries again. */
    private void ensureChatConnection() {
        if (ChatClient.isConnected() || Session.token() == null) {
            return;
        }
        Async.run(() -> {
            ChatClient.connect();
            return null;
        }, r -> { }, m -> { });
    }

    // ---------- notification polling ----------

    private void startPolling() {
        refreshUnread();
        poller = new Timeline(new KeyFrame(Duration.seconds(POLL_SECONDS), e -> {
            refreshUnread();
            ensureChatConnection();
        }));
        poller.setCycleCount(Animation.INDEFINITE);
        poller.play();
    }

    private void refreshUnread() {
        String token = Session.token();
        if (token == null) {
            return;
        }
        Async.run(
                () -> RmiClient.notifications().getUnreadCount(token),
                this::updateBadge,
                message -> { /* polling errors are silent: the next tick will retry */ });
    }

    private void updateBadge(int count) {
        bellBadge.setText(count > 99 ? "99+" : String.valueOf(count));
        bellBadge.setVisible(count > 0);
        if (lastUnread >= 0 && count > lastUnread) {
            showToast("Nouvelle notification.");
        }
        lastUnread = count;
    }

    // ---------- navigation ----------

    private void showPage(String title, Node page) {
        pageTitle.setText(title);
        content.getChildren().setAll(page);
    }

    private void select(String key) {
        navItems.get(key).fire();
    }

    private void openForm(ReportType type, ReportDTO existing) {
        String title = existing != null ? "Modifier la déclaration" : "Nouvelle déclaration";
        showPage(title, ReportFormPage.create(
                type, existing,
                () -> select("mine"),
                () -> select(existing != null ? "mine" : "dashboard")));
    }

    private void showDetail(ReportDTO report, String backKey) {
        navItems.get(backKey).setSelected(true); // keep the right sidebar item highlighted
        showPage("Détail de la déclaration", ReportDetailPage.create(
                report,
                () -> select(backKey),
                () -> openForm(report.type(), report)));
    }

    private void showMatch(MatchDTO match) {
        navItems.get("matches").setSelected(true);
        showPage("Correspondance", MatchDetailPage.create(match, () -> select("matches")));
    }

    private void showChat(Long matchId) {
        navItems.get("messages").setSelected(true);
        showPage("Messages", MessagesPage.create(matchId));
    }

    private ToggleButton navItem(String label, String key, Supplier<Node> page) {
        ToggleButton button = new ToggleButton(label);
        button.setToggleGroup(navGroup);
        button.getStyleClass().add("nav-item");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(e -> {
            button.setSelected(true); // clicking the active item must not unselect it
            showPage(label, page.get());
        });
        navItems.put(key, button);
        return button;
    }

    private void logout() {
        if (poller != null) {
            poller.stop();
        }
        ChatClient.disconnect();
        String token = Session.token();
        Async.run(() -> {
            RmiClient.auth().logout(token);
            return null;
        }, r -> { }, m -> { });
        Session.clear();
        SceneManager.showLogin();
    }

    // ---------- sidebar ----------

    private VBox buildSidebar() {
        Label lost = new Label("Lost");
        lost.getStyleClass().add("sidebar-logo");
        Label link = new Label("Link");
        link.getStyleClass().addAll("sidebar-logo", "brand-title-accent");
        HBox logo = new HBox(lost, link);
        VBox.setMargin(logo, new Insets(0, 0, 28, 8));

        VBox nav = new VBox(6,
                navItem("Tableau de bord", "dashboard", () -> DashboardPage.create(
                        () -> openForm(ReportType.LOST, null),
                        () -> openForm(ReportType.FOUND, null),
                        () -> select("mine"))),
                navItem("Explorer", "explore", ExplorerPage::create),
                navItem("Mes déclarations", "mine", () -> MyReportsPage.create(
                        () -> openForm(ReportType.LOST, null),
                        report -> openForm(report.type(), report))),
                navItem("Correspondances", "matches", MatchesPage::create),
                navItem("Messages", "messages", () -> MessagesPage.create(null)),
                navItem("Mon profil", "profile", ProfilePage::create));

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Button logout = new Button("Se déconnecter");
        logout.getStyleClass().add("nav-logout");
        logout.setMaxWidth(Double.MAX_VALUE);
        logout.setOnAction(e -> logout());

        VBox sidebar = new VBox(logo, nav, spacer, logout);
        sidebar.setPrefWidth(250);
        sidebar.setMinWidth(250);
        sidebar.setMaxWidth(250);
        sidebar.getStyleClass().add("sidebar");
        return sidebar;
    }

    // ---------- top bar ----------

    private HBox buildTopBar() {
        pageTitle.getStyleClass().add("topbar-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Notification bell with its unread counter
        SVGPath bellShape = new SVGPath();
        bellShape.setContent("M12 22c1.1 0 2-.9 2-2h-4c0 1.1.89 2 2 2zm6-6v-5c0-3.07-1.64-5.64-4.5-6.32V4"
                + "c0-.83-.67-1.5-1.5-1.5s-1.5.67-1.5 1.5v.68C7.63 5.36 6 7.92 6 11v5l-2 2v1h16v-1l-2-2z");
        bellShape.getStyleClass().add("bell-icon");
        bellBadge.getStyleClass().add("bell-badge");
        bellBadge.setVisible(false);
        bellBadge.setTranslateX(10);
        bellBadge.setTranslateY(-10);
        StackPane bell = new StackPane(bellShape, bellBadge);
        StackPane.setAlignment(bellBadge, Pos.TOP_RIGHT);
        bell.getStyleClass().add("icon-button");
        bell.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        bell.setOnMouseClicked(e -> {
            navGroup.selectToggle(null); // no sidebar item is highlighted on this page
            showPage("Notifications", NotificationsPage.create());
        });

        avatar.setText(Labels.initials(Session.user().fullName()));
        avatar.getStyleClass().add("avatar");
        userName.setText(Session.user().fullName());
        userName.getStyleClass().add("user-name");
        avatar.setCursor(Cursor.HAND);
        userName.setCursor(Cursor.HAND);
        avatar.setOnMouseClicked(e -> select("profile"));
        userName.setOnMouseClicked(e -> select("profile"));

        Button logoutTop = new Button("Déconnexion");
        logoutTop.getStyleClass().addAll("btn-secondary", "btn-small");
        logoutTop.setOnAction(e -> logout());

        HBox bar = new HBox(16, pageTitle, spacer, bell, avatar, userName, logoutTop);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("shell-topbar");
        return bar;
    }
}