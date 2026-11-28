package com.lostlink.client.ui;

import com.lostlink.client.service.Async;
import com.lostlink.client.service.RmiClient;
import com.lostlink.client.service.Session;
import com.lostlink.common.dto.CategoryDTO;
import com.lostlink.common.dto.LocationDTO;
import com.lostlink.common.dto.ReportDTO;
import com.lostlink.common.dto.ReportRequest;
import com.lostlink.common.enums.ReportType;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.StringConverter;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;

public final class ReportFormPage {

    private static final int MAX_IMAGE_BYTES = 2 * 1024 * 1024; // 2 MB, the server checks it too

    private record RefData(List<CategoryDTO> categories, List<LocationDTO> locations) {}

    private ReportFormPage() {}

    /**
     * @param preset   type preselected when creating (ignored when editing)
     * @param existing the report to edit, or null to create a new one
     */
    public static Node create(ReportType preset, ReportDTO existing, Runnable onSaved, Runnable onCancel) {
        boolean editing = existing != null;
        ReportType[] type = {editing ? existing.type() : (preset != null ? preset : ReportType.LOST)};
        byte[][] imageData = {null};

        // ----- heading -----
        Label heading = new Label(editing ? "Modifier la déclaration" : "Nouvelle déclaration");
        heading.getStyleClass().add("page-title");
        Label sub = new Label(editing
                ? "Mettez à jour les informations de votre déclaration."
                : "Plus la description est précise, meilleures seront les correspondances.");
        sub.getStyleClass().add("muted");

        // ----- type selector -----
        ToggleButton lostBtn = new ToggleButton("J'ai perdu un objet");
        ToggleButton foundBtn = new ToggleButton("J'ai trouvé un objet");
        lostBtn.getStyleClass().addAll("seg-button", "seg-left");
        foundBtn.getStyleClass().addAll("seg-button", "seg-right");
        ToggleGroup group = new ToggleGroup();
        lostBtn.setToggleGroup(group);
        foundBtn.setToggleGroup(group);
        (type[0] == ReportType.LOST ? lostBtn : foundBtn).setSelected(true);
        HBox typeRow = new HBox(lostBtn, foundBtn);
        typeRow.setDisable(editing);

        // ----- fields -----
        TextField title = new TextField();
        title.setPromptText("Ex : Téléphone Samsung noir");

        ComboBox<CategoryDTO> category = new ComboBox<>();
        category.setPromptText("Choisir une catégorie");
        category.setConverter(new StringConverter<>() {
            @Override public String toString(CategoryDTO c) { return c == null ? "" : c.name(); }
            @Override public CategoryDTO fromString(String s) { return null; }
        });

        ComboBox<LocationDTO> location = new ComboBox<>();
        location.setPromptText("Choisir un lieu");
        location.setConverter(new StringConverter<>() {
            @Override public String toString(LocationDTO l) { return l == null ? "" : l.name(); }
            @Override public LocationDTO fromString(String s) { return null; }
        });

        DatePicker date = new DatePicker(LocalDate.now());
        date.setEditable(false);
        date.setDayCellFactory(p -> new DateCell() {
            @Override
            public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setDisable(empty || item.isAfter(LocalDate.now()));
            }
        });

        TextField color = new TextField();
        color.setPromptText("Ex : noir");
        TextField brand = new TextField();
        brand.setPromptText("Ex : Samsung");

        TextArea description = new TextArea();
        description.setPromptText("Décrivez l'objet : aspect, état, particularités...");
        description.setPrefRowCount(4);
        description.setWrapText(true);

        TextArea privateDetails = new TextArea();
        privateDetails.setPromptText("Ex : fond d'écran, rayure, contenu précis...");
        privateDetails.setPrefRowCount(3);
        privateDetails.setWrapText(true);
        Label privateHint = new Label("Visible par vous uniquement. Sert à vérifier le propriétaire "
                + "avant une restitution.");
        privateHint.getStyleClass().add("hint");
        privateHint.setWrapText(true);

        // ----- labels that depend on the type -----
        Label dateLabel = fieldLabel("");
        Label locationLabel = fieldLabel("");
        Runnable refreshLabels = () -> {
            boolean lost = type[0] == ReportType.LOST;
            dateLabel.setText(lost ? "DATE DE LA PERTE" : "DATE DE LA DÉCOUVERTE");
            locationLabel.setText(lost ? "LIEU DE LA PERTE" : "LIEU DE LA DÉCOUVERTE");
        };
        group.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle == null) {          // clicking the selected button must not unselect it
                oldToggle.setSelected(true);
                return;
            }
            type[0] = newToggle == lostBtn ? ReportType.LOST : ReportType.FOUND;
            refreshLabels.run();
        });
        refreshLabels.run();

        // ----- photo -----
        ImageView preview = new ImageView();
        preview.setFitHeight(130);
        preview.setPreserveRatio(true);
        preview.managedProperty().bind(preview.imageProperty().isNotNull());
        preview.visibleProperty().bind(preview.imageProperty().isNotNull());

        String defaultImageText = editing && existing.hasImage()
                ? "Image actuelle conservée (choisissez-en une autre pour la remplacer)"
                : "Aucune image";
        Label imageName = new Label(defaultImageText);
        imageName.getStyleClass().add("muted");

        Button chooseImage = new Button("Choisir une image");
        chooseImage.getStyleClass().addAll("btn-secondary", "btn-small");
        Button removeImage = Ui.linkButton("Retirer");
        removeImage.setVisible(false);
        removeImage.setManaged(false);

        Label error = Ui.errorLabel();

        chooseImage.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Choisir une photo");
            chooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("Images (PNG, JPEG)", "*.png", "*.jpg", "*.jpeg"));
            File file = chooser.showOpenDialog(SceneManager.stage());
            if (file == null) {
                return;
            }
            Ui.hideError(error);
            if (file.length() > MAX_IMAGE_BYTES) {
                Ui.showError(error, "L'image ne doit pas dépasser 2 Mo.");
                return;
            }
            try {
                byte[] bytes = Files.readAllBytes(file.toPath());
                Image image = new Image(new ByteArrayInputStream(bytes));
                if (image.isError()) {
                    Ui.showError(error, "Impossible de lire cette image.");
                    return;
                }
                imageData[0] = bytes;
                preview.setImage(image);
                imageName.setText(file.getName());
                removeImage.setVisible(true);
                removeImage.setManaged(true);
            } catch (IOException ex) {
                Ui.showError(error, "Impossible de lire ce fichier.");
            }
        });
        removeImage.setOnAction(e -> {
            imageData[0] = null;
            preview.setImage(null);
            imageName.setText(defaultImageText);
            removeImage.setVisible(false);
            removeImage.setManaged(false);
        });

        HBox imageRow = new HBox(12, chooseImage, imageName, removeImage);
        imageRow.setAlignment(Pos.CENTER_LEFT);
        Label imageHint = new Label("PNG ou JPEG, 2 Mo maximum.");
        imageHint.getStyleClass().add("hint");

        // ----- buttons -----
        Button cancel = new Button("Annuler");
        cancel.getStyleClass().add("btn-secondary");
        cancel.setOnAction(e -> onCancel.run());
        Button save = new Button(editing ? "Enregistrer les modifications" : "Publier la déclaration");
        save.getStyleClass().add("btn-primary");
        save.setDisable(true); // enabled once categories and places are loaded
        HBox buttons = new HBox(12, cancel, save);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        // ----- pre-fill when editing -----
        if (editing) {
            title.setText(existing.title());
            description.setText(existing.description());
            color.setText(existing.color() == null ? "" : existing.color());
            brand.setText(existing.brand() == null ? "" : existing.brand());
            privateDetails.setText(existing.privateDetails() == null ? "" : existing.privateDetails());
            date.setValue(existing.eventDate());
        }

        // ----- load categories and places -----
        Async.run(
                () -> new RefData(RmiClient.reports().getCategories(), RmiClient.reports().getLocations()),
                ref -> {
                    category.getItems().setAll(ref.categories());
                    location.getItems().setAll(ref.locations());
                    if (editing) {
                        ref.categories().stream().filter(c -> c.id() == existing.categoryId())
                                .findFirst().ifPresent(category::setValue);
                        ref.locations().stream().filter(l -> l.id() == existing.locationId())
                                .findFirst().ifPresent(location::setValue);
                    }
                    save.setDisable(false);
                },
                message -> Ui.showError(error, message));

        // ----- save -----
        save.setOnAction(e -> {
            Ui.hideError(error);
            CategoryDTO cat = category.getValue();
            LocationDTO loc = location.getValue();
            if (title.getText().isBlank() || description.getText().isBlank()
                    || cat == null || loc == null || date.getValue() == null) {
                Ui.showError(error, "Veuillez remplir le titre, la description, la catégorie, le lieu et la date.");
                return;
            }
            ReportRequest request = new ReportRequest(
                    type[0], title.getText().trim(), description.getText().trim(), cat.id(),
                    blankToNull(color.getText()), blankToNull(brand.getText()), loc.id(),
                    date.getValue(), blankToNull(privateDetails.getText()), imageData[0]);

            save.setDisable(true);
            save.setText("Enregistrement...");
            Async.run(
                    () -> editing
                            ? RmiClient.reports().updateReport(Session.token(), existing.id(), request)
                            : RmiClient.reports().createReport(Session.token(), request),
                    saved -> {
                        MainShell.toast(editing ? "Déclaration modifiée." : "Déclaration publiée.");
                        onSaved.run();
                    },
                    message -> {
                        Ui.showError(error, message);
                        save.setDisable(false);
                        save.setText(editing ? "Enregistrer les modifications" : "Publier la déclaration");
                    });
        });

        // ----- layout -----
        VBox form = new VBox(18,
                new VBox(4, heading, sub),
                typeRow,
                field(fieldLabel("Titre"), title),
                Ui.row(field(fieldLabel("Catégorie"), category), field(locationLabel, location)),
                Ui.row(field(dateLabel, date), field(fieldLabel("Couleur"), color), field(fieldLabel("Marque"), brand)),
                field(fieldLabel("Description"), description),
                new VBox(6, fieldLabel("Détails privés (optionnel)"), privateDetails, privateHint),
                new VBox(8, fieldLabel("Photo (optionnelle)"), imageRow, preview, imageHint),
                error,
                buttons);
        form.setMaxWidth(780);

        VBox page = new VBox(form);
        page.setPadding(new Insets(32));

        ScrollPane scroll = new ScrollPane(page);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("page-scroll");
        return scroll;
    }

    private static Label fieldLabel(String text) {
        Label label = new Label(text.toUpperCase());
        label.getStyleClass().add("field-label");
        return label;
    }

    private static VBox field(Label label, javafx.scene.layout.Region control) {
        control.setMaxWidth(Double.MAX_VALUE);
        return new VBox(6, label, control);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}