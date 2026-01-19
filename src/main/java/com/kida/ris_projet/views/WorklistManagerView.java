package com.kida.ris_projet.views;

import com.kida.ris_projet.layouts.MainLayout;
import com.kida.ris_projet.models.Examen;
import com.kida.ris_projet.repository.ExamenRepository;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

@Route(value = "worklist-manager", layout = MainLayout.class)
public class WorklistManagerView extends VerticalLayout {

    private final ExamenRepository examenRepo;
    private final Grid<Examen> grid = new Grid<>(Examen.class);
    private final DatePicker dateFilter = new DatePicker("Filtrer par date");
    private final Button searchButton = new Button("Rechercher", VaadinIcon.SEARCH.create());
    private final Button sendButton = new Button("Envoyer à la Modalité (MWL)");

    @Autowired
    public WorklistManagerView(ExamenRepository examenRepo) {
        this.examenRepo = examenRepo;
        setSizeFull();

        add(new H2("Gestionnaire de Worklist (Console RIS)"));

        // 1. Barre d'outils (Filtres)
        configureToolbar();

        // 2. Grille
        configureGrid();

        // 3. Bouton d'action principal
        configureSendButton();

        add(createFilterLayout(), grid, sendButton);

        // Charger les données d'aujourd'hui par défaut
        dateFilter.setValue(LocalDate.now());
        refreshGrid();
    }

    private HorizontalLayout createFilterLayout() {
        HorizontalLayout layout = new HorizontalLayout(dateFilter, searchButton);
        layout.setAlignItems(Alignment.BASELINE);
        return layout;
    }

    private void configureToolbar() {
        searchButton.addClickListener(e -> refreshGrid());

        // Bouton pour tout sélectionner
        Button selectAllBtn = new Button("Tout sélectionner");
        selectAllBtn.addClickListener(e -> grid.select((Examen) grid.getGenericDataView().getItems().toList()));
    }

    private void configureGrid() {
        grid.setSizeFull();
        // Activer la sélection multiple (Checkboxes)
        grid.setSelectionMode(Grid.SelectionMode.MULTI);

        grid.setColumns("accessionNumber", "modality", "procedureName");

        grid.addColumn(exam -> exam.getPatient().getNom() + " " + exam.getPatient().getPrenom())
                .setHeader("Patient");

        grid.addColumn(exam -> exam.getScheduledDate().toLocalTime())
                .setHeader("Heure Prévue");

        // Colonne pour voir si déjà envoyé
        grid.addComponentColumn(exam -> {
            if (exam.isEstEnvoyeMwl()) {
                Span badge = new Span("Dispo sur Modalité");
                badge.getElement().getThemeList().add("badge success");
                return badge;
            } else {
                Span badge = new Span("En attente");
                badge.getElement().getThemeList().add("badge contrast");
                return badge;
            }
        }).setHeader("Statut MWL");
    }

    private void configureSendButton() {
        sendButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_LARGE);
        sendButton.setWidthFull();

        sendButton.addClickListener(e -> {
            Set<Examen> selectedItems = grid.getSelectedItems();
            if (selectedItems.isEmpty()) {
                Notification.show("Veuillez sélectionner au moins un examen.");
                return;
            }

            // Mettre à jour le flag
            for (Examen exam : selectedItems) {
                exam.setEstEnvoyeMwl(true); // C'est ici qu'on "envoie" virtuellement
            }
            examenRepo.saveAll(selectedItems);

            Notification.show(selectedItems.size() + " examen(s) envoyés à la Worklist DICOM !")
                    .addThemeVariants(NotificationVariant.LUMO_SUCCESS);

            refreshGrid();
        });
    }

    private void refreshGrid() {
        LocalDate selectedDate = dateFilter.getValue();
        if (selectedDate != null) {
            // Chercher entre 00:00:00 et 23:59:59 du jour sélectionné
            List<Examen> exams = examenRepo.findByScheduledDateBetween(
                    selectedDate.atStartOfDay(),
                    selectedDate.atTime(LocalTime.MAX)
            );
            grid.setItems(exams);
        } else {
            grid.setItems(examenRepo.findAll());
        }
    }
}