package com.lostlink.client.ui;

import com.lostlink.client.service.Async;
import com.lostlink.client.service.RmiClient;
import com.lostlink.client.service.Session;
import com.lostlink.common.dto.CategoryDTO;
import com.lostlink.common.dto.LocationDTO;
import com.lostlink.common.dto.ReportDTO;
import com.lostlink.common.dto.ReportSearchCriteria;
import com.lostlink.common.enums.ReportType;
import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public final class ExplorerPage {

    private record RefData(List<CategoryDTO> categories, List<LocationDTO> locations) {}

    private static final CategoryDTO ALL_CATEGORIES = new CategoryDTO(0, "Toutes les catégories");
    private static final LocationDTO ALL_LOCATIONS = new LocationDTO(0, "Tous les lieux", "");

    private ExplorerPage() {}

    public static Node create() {
        Label heading = new Label("Explorer");
        heading.getStyleClass().add("page-title");
        Label sub = new Label("Parcourez les objets perdus et trouvés au sein de la faculté.");
        sub.getStyleClass().add("muted");

        // ----- filters -----
        TextField keyword = new TextField();
        keyword.setPromptText("Rechercher : téléphone, clés, Samsung...");
        keyword.setMaxWidth(Double.MAX_VALUE);

        ToggleButton all = new ToggleButton("Tous");
        ToggleButton lost = new ToggleButton("Perdus");
        ToggleButton found = new ToggleButton("Trouvés");
        all.getStyleClass().addAll("seg-button", "seg-left");
        lost.getStyleClass().addAll("seg-button", "seg-mid");
        found.getStyleClass().addAll("seg-button", "seg-right");
        ToggleGroup group = new ToggleGroup();
        all.setToggleGroup(group);
        lost.setToggleGroup(group);
        found.setToggleGroup(group);
        all.setSelected(true);
        HBox typeRow = new HBox(all, lost, found);

        ComboBox<CategoryDTO> category = new ComboBox<>();
        category.setPrefWidth(230);
        category.setConverter(new StringConverter<>() {
            @Override public String toString(CategoryDTO c) { return c == null ? "" : c.name(); }
            @Override public CategoryDTO fromString(String s) { return null; }
        });
        ComboBox<LocationDTO> location = new ComboBox<>();
        location.setPrefWidth(230);
        location.setConverter(new StringConverter<>() {
            @Override public String toString(LocationDTO l) { return l == null ? "" : l.name(); }
            @Override public LocationDTO fromString(String s) { return null; }
        });

        Button reset = new Button("Réinitialiser");
        reset.getStyleClass().addAll("btn-secondary", "btn-small");

        HBox filters = new HBox(12, typeRow, category, location, reset);
        filters.setAlignment(Pos.CENTER_LEFT);

        // ----- results -----
        Label count = new Label();
        count.getStyleClass().add("result-count");
        Label error = Ui.errorLabel();
        VBox list = new VBox(10);

        ReportType[] typeFilter = {null};
        AtomicInteger requestId = new AtomicInteger();

        Runnable search = () -> {
            int id = requestId.incrementAndGet();
            Ui.hideError(error);
            Integer categoryId = category.getValue() == null || category.getValue().id() == 0
                    ? null : category.getValue().id();
            Integer locationId = location.getValue() == null || location.getValue().id() == 0
                    ? null : location.getValue().id();
            String text = keyword.getText() == null || keyword.getText().isBlank()
                    ? null : keyword.getText().trim();
            ReportSearchCriteria criteria =
                    new ReportSearchCriteria(text, typeFilter[0], categoryId, locationId, null);

            Async.run(
                    () -> RmiClient.reports().searchReports(Session.token(), criteria),
                    reports -> {
                        if (id != requestId.get()) return; // an newer search is already running
                        render(reports, list, count);
                    },
                    message -> {
                        if (id != requestId.get()) return;
                        Ui.showError(error, message);
                    });
        };

        // ----- events -----
        PauseTransition debounce = new PauseTransition(Duration.millis(350));
        debounce.setOnFinished(e -> search.run());
        keyword.textProperty().addListener((obs, oldText, newText) -> debounce.playFromStart());

        group.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null) {          // clicking the selected button must not unselect it
                oldToggle.setSelected(true);
                return;
            }
            typeFilter[0] = newToggle == lost ? ReportType.LOST : newToggle == found ? ReportType.FOUND : null;
            search.run();
        });

        reset.setOnAction(e -> {
            keyword.clear();
            all.setSelected(true);
            category.setValue(ALL_CATEGORIES);
            location.setValue(ALL_LOCATIONS);
            search.run();
        });

        // ----- load the filter lists, then listen to them -----
        Async.run(
                () -> new RefData(RmiClient.reports().getCategories(), RmiClient.reports().getLocations()),
                ref -> {
                    category.getItems().add(ALL_CATEGORIES);
                    category.getItems().addAll(ref.categories());
                    category.setValue(ALL_CATEGORIES);
                    location.getItems().add(ALL_LOCATIONS);
                    location.getItems().addAll(ref.locations());
                    location.setValue(ALL_LOCATIONS);
                    category.valueProperty().addListener((o, a, b) -> search.run());
                    location.valueProperty().addListener((o, a, b) -> search.run());
                },
                message -> Ui.showError(error, message));

        search.run(); // first display, without waiting for the filter lists

        VBox content = new VBox(20, new VBox(4, heading, sub), keyword, filters, error, count, list);
        content.setPadding(new Insets(32));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("page-scroll");
        return scroll;
    }

    private static void render(List<ReportDTO> reports, VBox list, Label count) {
        list.getChildren().clear();
        int n = reports.size();
        count.setText(n == 0 ? "" : n + (n > 1 ? " résultats" : " résultat"));
        if (n == 0) {
            list.getChildren().add(emptyState());
            return;
        }
        for (ReportDTO r : reports) {
            list.getChildren().add(
                    ReportCard.open(ReportCard.create(r), () -> MainShell.openDetail(r, "explore")));
        }
    }

    private static VBox emptyState() {
        Label t = new Label("Aucun résultat");
        t.getStyleClass().add("card-title");
        Label h = new Label("Essayez d'autres mots-clés ou retirez un filtre.");
        h.getStyleClass().add("muted");
        VBox box = new VBox(6, t, h);
        box.getStyleClass().add("empty-box");
        return box;
    }
}