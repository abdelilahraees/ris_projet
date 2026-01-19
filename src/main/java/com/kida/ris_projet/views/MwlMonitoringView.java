package com.kida.ris_projet.views;

import com.kida.ris_projet.layouts.MainLayout;
import com.kida.ris_projet.models.Examen;
import com.kida.ris_projet.repository.ExamenRepository;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.Route;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.format.DateTimeFormatter;
import java.util.Set;

@Route(value = "mwl-monitoring", layout = MainLayout.class)
public class MwlMonitoringView extends VerticalLayout {

    private final ExamenRepository examenRepo;
    private final Grid<Examen> grid = new Grid<>(Examen.class);
    private final Button refreshButton = new Button("Actualiser", VaadinIcon.REFRESH.create());
    private final Button removeButton = new Button("Retirer de la Worklist (Cacher)");

    @Autowired
    public MwlMonitoringView(ExamenRepository examenRepo) {
        this.examenRepo = examenRepo;
        setSizeFull();

        // Titre + Compteur
        H2 title = new H2("📡 Monitoring MWL (Serveur DICOM)");
        Span subtitle = new Span("Liste des examens actuellement visibles par les modalités (C-FIND)");
        subtitle.getStyle().set("color", "gray");

        add(title, subtitle);

        // Configuration de la barre d'outils
        configureToolbar();

        // Configuration de la grille
        configureGrid();

        add(createToolbar(), grid);

        // Chargement initial
        refreshGrid();
    }

    private HorizontalLayout createToolbar() {
        return new HorizontalLayout(refreshButton, removeButton);
    }

    private void configureToolbar() {
        refreshButton.addClickListener(e -> refreshGrid());

        // Bouton pour retirer manuellement des examens de la worklist
        removeButton.addThemeVariants(ButtonVariant.LUMO_ERROR);
        removeButton.setEnabled(false);

        removeButton.addClickListener(e -> {
            Set<Examen> selected = grid.getSelectedItems();
            if (!selected.isEmpty()) {
                for (Examen exam : selected) {
                    exam.setEstEnvoyeMwl(false); // On le cache du MWL SCP
                }
                examenRepo.saveAll(selected);

                Notification.show(selected.size() + " examen(s) retiré(s) de la Worklist.")
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                refreshGrid();
            }
        });
    }

    private void configureGrid() {
        grid.setSizeFull();
        grid.setSelectionMode(Grid.SelectionMode.MULTI);

        // Colonnes spécifiques au DICOM
        grid.removeAllColumns();

        grid.addColumn(exam -> exam.getPatient().getNom() + " " + exam.getPatient().getPrenom())
                .setHeader("Patient")
                .setSortable(true);

        grid.addColumn(Examen::getAccessionNumber)
                .setHeader("Accession #")
                .setSortable(true);

        grid.addColumn(Examen::getModality)
                .setHeader("Mod")
                .setWidth("80px")
                .setFlexGrow(0);

        grid.addColumn(exam -> exam.getScheduledDate().format(DateTimeFormatter.ofPattern("dd/MM HH:mm")))
                .setHeader("Planifié le");

        // Badge Statut
        grid.addColumn(new ComponentRenderer<>(exam -> {
            Span badge = new Span("Visible MWL");
            badge.getElement().getThemeList().add("badge success primary");
            return badge;
        })).setHeader("Statut DICOM");

        // Gestion de la sélection pour activer le bouton supprimer
        grid.addSelectionListener(e -> {
            removeButton.setEnabled(!e.getAllSelectedItems().isEmpty());
            removeButton.setText("Retirer de la Worklist (" + e.getAllSelectedItems().size() + ")");
        });
    }

    private void refreshGrid() {
        // On ne charge QUE ceux qui sont true (Visibles par le robot)
        grid.setItems(examenRepo.findByEstEnvoyeMwlTrue());
    }
}