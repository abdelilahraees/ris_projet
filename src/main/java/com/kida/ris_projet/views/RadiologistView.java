package com.kida.ris_projet.views;

import com.kida.ris_projet.layouts.MainLayout;
import com.kida.ris_projet.models.Examen;
import com.kida.ris_projet.models.Rapport;
import com.kida.ris_projet.repository.ExamenRepository;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.IFrame;
import com.vaadin.flow.component.html.Span; // Pour les badges de couleur
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.splitlayout.SplitLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.Route;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;

@Route(value = "radiologue", layout = MainLayout.class)
public class RadiologistView extends VerticalLayout {

    private final ExamenRepository examenRepo;

    // UI Components
    private final Grid<Examen> grid = new Grid<>(Examen.class);
    private final TextArea rapportField = new TextArea("Compte-rendu détaillé");
    private final TextArea conclusionField = new TextArea("Conclusion");
    private final Button saveButton = new Button("Valider le Rapport");
    private final Button viewImagesButton = new Button("Voir Images (OHIF)");

    private Examen selectedExamen;

    @Autowired
    public RadiologistView(ExamenRepository examenRepo) {
        this.examenRepo = examenRepo;
        setSizeFull();

        // 1. En-tête
        add(new H2("Espace Radiologue - Interprétation"));

        // 2. Configuration de la Grille
        configureGrid();

        // 3. Zone d'édition
        VerticalLayout editorLayout = createEditorLayout();

        // 4. Mise en page
        SplitLayout splitLayout = new SplitLayout(grid, editorLayout);
        splitLayout.setSizeFull();
        splitLayout.setSplitterPosition(40);

        add(splitLayout);

        // Charger les données
        refreshGrid();
    }

    private void configureGrid() {
        grid.setColumns("accessionNumber", "modality", "procedureName", "scheduledDate");

        grid.addColumn(exam -> exam.getPatient().getNom() + " " + exam.getPatient().getPrenom())
                .setHeader("Patient");

        // Affichage du statut avec des Couleurs (Badges)
        grid.addColumn(new ComponentRenderer<>(exam -> {
            String statut = exam.getStatut();
            Span badge = new Span();

            // Texte du badge
            badge.setText(statut != null ? statut : "INCONNU");

            // Style de base Vaadin Badge
            badge.getElement().getThemeList().add("badge");

            // Logique des couleurs
            if ("COMPLETED".equalsIgnoreCase(statut) || "TERMINE".equalsIgnoreCase(statut)) {
                badge.getElement().getThemeList().add("success"); // Vert
            } else if ("EN_COURS".equalsIgnoreCase(statut) || "IN_PROGRESS".equalsIgnoreCase(statut)) {
                badge.getElement().getThemeList().add("primary"); // Bleu
            } else {
                badge.getElement().getThemeList().add("contrast"); // Gris (Planifié ou autre)
            }

            return badge;
        })).setHeader("État");

        grid.asSingleSelect().addValueChangeListener(event -> selectExamen(event.getValue()));
    }

    private VerticalLayout createEditorLayout() {
        VerticalLayout layout = new VerticalLayout();

        rapportField.setWidthFull();
        rapportField.setHeight("300px");
        rapportField.setPlaceholder("Décrivez vos observations ici...");

        conclusionField.setWidthFull();
        conclusionField.setPlaceholder("Conclusion clinique...");

        viewImagesButton.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
        viewImagesButton.setIcon(VaadinIcon.FILM.create());
        viewImagesButton.setEnabled(false);
        viewImagesButton.addClickListener(e -> openOhifViewer());

        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.setEnabled(false);
        saveButton.addClickListener(e -> saveRapport());

        HorizontalLayout buttons = new HorizontalLayout(viewImagesButton, saveButton);

        layout.add(viewImagesButton, rapportField, conclusionField, buttons);
        return layout;
    }

    private void selectExamen(Examen exam) {
        selectedExamen = exam;
        if (exam != null) {
            if (exam.getRapport() != null) {
                rapportField.setValue(exam.getRapport().getContenu());
                conclusionField.setValue(exam.getRapport().getConclusion());
                saveButton.setText("Modifier le Rapport");
            } else {
                rapportField.clear();
                conclusionField.clear();
                saveButton.setText("Valider le Rapport");
            }
            saveButton.setEnabled(true);
            viewImagesButton.setEnabled(true);
        } else {
            rapportField.clear();
            conclusionField.clear();
            saveButton.setEnabled(false);
            viewImagesButton.setEnabled(false);
        }
    }

    private void saveRapport() {
        if (selectedExamen == null) return;
        Rapport rapport = selectedExamen.getRapport();
        if (rapport == null) {
            rapport = new Rapport();
            selectedExamen.setRapport(rapport);
        }
        rapport.setContenu(rapportField.getValue());
        rapport.setConclusion(conclusionField.getValue());
        rapport.setValide(true);
        rapport.setDateRedaction(LocalDateTime.now());

        // On force le statut à COMPLETED après validation du rapport
        selectedExamen.setStatut("COMPLETED");

        examenRepo.save(selectedExamen);
        Notification.show("✅ Rapport validé et sauvegardé !").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
        refreshGrid();
    }

    // --- CORRECTION MAJEURE ICI : Utilisation du port 8042 (Orthanc) ---
    private void openOhifViewer() {
        if (selectedExamen == null) return;

        String statut = selectedExamen.getStatut();

        // Condition : Si PAS terminé -> On bloque l'ouverture
        boolean isReady = "COMPLETED".equalsIgnoreCase(statut) || "TERMINE".equalsIgnoreCase(statut);

        if (!isReady) {
            Notification notification = Notification.show(
                    "⚠️ Impossible d'afficher les images : L'examen n'est pas encore terminé (Statut: " + statut + ")",
                    4000,
                    Notification.Position.MIDDLE
            );
            notification.addThemeVariants(NotificationVariant.LUMO_WARNING);
            return;
        }

        // On construit l'UID (Doit correspondre à celui envoyé par le robot Python)
        String studyUid = "1.2.840.10008.5.1.4.1.1.1." + selectedExamen.getId();

        // URL Correcte pour Orthanc + Plugin OHIF
        String url = "http://localhost:8042/ohif/viewer?StudyInstanceUIDs=" + studyUid;

        Dialog viewerDialog = new Dialog();
        viewerDialog.getElement().getThemeList().add("no-padding");
        viewerDialog.setWidth("100vw");
        viewerDialog.setHeight("100vh");
        viewerDialog.setResizable(false);
        viewerDialog.setDraggable(false);
        viewerDialog.setHeaderTitle("Visualisation : " + selectedExamen.getPatient().getNom());

        IFrame iframe = new IFrame(url);
        iframe.setSizeFull();
        iframe.getStyle().set("border", "none");
        iframe.getStyle().set("display", "block");

        viewerDialog.add(iframe);

        Button closeBtn = new Button("Fermer", e -> viewerDialog.close());
        closeBtn.addThemeVariants(ButtonVariant.LUMO_ERROR);
        viewerDialog.getFooter().add(closeBtn);

        viewerDialog.open();
    }

    private void refreshGrid() {
        grid.setItems(examenRepo.findAll());
    }
}