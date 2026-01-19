package com.kida.ris_projet.views;

import com.kida.ris_projet.layouts.MainLayout; // Assurez-vous que l'import est correct
import com.kida.ris_projet.models.Examen;
import com.kida.ris_projet.repository.ExamenRepository;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.dnd.GridDragStartEvent;
import com.vaadin.flow.component.grid.dnd.GridDropMode;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.splitlayout.SplitLayout;
import com.vaadin.flow.router.Route;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Route(value = "worklist-dragdrop", layout = MainLayout.class)
public class WorklistDragDropView extends VerticalLayout {

    private final ExamenRepository examenRepo;

    private final Grid<Examen> leftGrid = new Grid<>(Examen.class);
    private final Grid<Examen> rightGrid = new Grid<>(Examen.class);

    // Stockage temporaire des items et de la source
    private List<Examen> draggedItems = new ArrayList<>();
    private Grid<Examen> dragSourceGrid; // <--- CORRECTION : On stocke la source ici

    @Autowired
    public WorklistDragDropView(ExamenRepository examenRepo) {
        this.examenRepo = examenRepo;
        setSizeFull();

        add(new H2("🔀 Gestion Worklist (Drag & Drop)"));

        // 1. Configuration des grilles
        configureGrid(leftGrid);  // Grille Gauche (Attente)
        configureGrid(rightGrid);  // Grille Droite (Active)

        // 2. Configuration du Drag & Drop
        setupDragAndDrop();

        // 3. Mise en page (Layout Split)
        VerticalLayout leftLayout = new VerticalLayout(new H3("📂 En Attente (Pool)"), leftGrid);
        VerticalLayout rightLayout = new VerticalLayout(new H3("📡 Worklist Active (MWL)"), rightGrid);

        leftLayout.setSizeFull();
        rightLayout.setSizeFull();

        // Ajout de style pour distinguer les zones
        rightLayout.getStyle().set("background-color", "#f0fdf4"); // Vert très clair pour l'actif

        SplitLayout splitLayout = new SplitLayout(leftLayout, rightLayout);
        splitLayout.setSizeFull();
        splitLayout.setSplitterPosition(50);

        add(splitLayout);

        refreshGrids();
    }

    private void configureGrid(Grid<Examen> grid) {
        grid.setSizeFull();
        grid.removeAllColumns();

        grid.addColumn(exam -> exam.getPatient().getNom() + " " + exam.getPatient().getPrenom())
                .setHeader("Patient");

        grid.addColumn(Examen::getModality)
                .setHeader("Mod")
                .setWidth("70px")
                .setFlexGrow(0);

        grid.addColumn(exam -> exam.getScheduledDate().format(DateTimeFormatter.ofPattern("HH:mm")))
                .setHeader("Heure");

        // Activer le Drag sur les lignes
        grid.setRowsDraggable(true);
        // Activer le Drop (zone de dépôt)
        grid.setDropMode(GridDropMode.BETWEEN);
    }

    private void setupDragAndDrop() {
        // --- ÉVÉNEMENTS GAUCHE (Départ) ---
        leftGrid.addDragStartListener(this::onDragStart);

        // --- ÉVÉNEMENTS DROITE (Départ) ---
        rightGrid.addDragStartListener(this::onDragStart);

        // --- DROP SUR LA DROITE (Activation) ---
        rightGrid.addDropListener(e -> {
            // CORRECTION : On vérifie la variable dragSourceGrid au lieu de e.getDragSourceComponent()
            if (dragSourceGrid == leftGrid) {
                transferItems(draggedItems, true); // true = vers MWL
            }
        });

        // --- DROP SUR LA GAUCHE (Désactivation) ---
        leftGrid.addDropListener(e -> {
            // CORRECTION : On vérifie la variable dragSourceGrid
            if (dragSourceGrid == rightGrid) {
                transferItems(draggedItems, false); // false = retirer de MWL
            }
        });
    }

    private void onDragStart(GridDragStartEvent<Examen> e) {
        draggedItems = e.getDraggedItems();
        dragSourceGrid = e.getSource(); // <--- On mémorise qui a commencé le drag
    }

    private void transferItems(List<Examen> items, boolean toActive) {
        if (items.isEmpty()) return;

        // Mise à jour en base
        for (Examen exam : items) {
            exam.setEstEnvoyeMwl(toActive);
        }
        examenRepo.saveAll(items);

        // Feedback utilisateur
        String msg = toActive ? " -> Envoyé au Serveur DICOM" : " <- Retiré de la Worklist";
        Notification.show(items.size() + " examen(s) " + msg)
                .addThemeVariants(toActive ? NotificationVariant.LUMO_SUCCESS : NotificationVariant.LUMO_CONTRAST);

        // Rafraîchir les deux listes et reset
        refreshGrids();
        draggedItems.clear();
        dragSourceGrid = null;
    }

    private void refreshGrids() {
        // Gauche : Ceux qui sont false
        leftGrid.setItems(examenRepo.findByEstEnvoyeMwlFalse());

        // Droite : Ceux qui sont true
        rightGrid.setItems(examenRepo.findByEstEnvoyeMwlTrue());
    }
}