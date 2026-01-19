package com.kida.ris_projet.views;

import com.kida.ris_projet.layouts.MainLayout;
import com.kida.ris_projet.models.Examen;
import com.kida.ris_projet.repository.ExamenRepository;
import com.vaadin.flow.component.HtmlComponent;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.splitlayout.SplitLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.theme.lumo.LumoUtility;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

@Route(value = "resultats", layout = MainLayout.class)
public class ResultView extends VerticalLayout {

    private final ExamenRepository examenRepo;
    private final Grid<Examen> grid = new Grid<>(Examen.class);

    // Zone d'affichage du rapport (Panneau de droite)
    private VerticalLayout reportPreview;
    private Div reportContentDiv; // Conteneur pour le texte

    private H2 patientNameHeader;
    private Span examDateSpan;
    private Paragraph contentParagraph;
    private Paragraph conclusionParagraph;

    @Autowired
    public ResultView(ExamenRepository examenRepo) {
        this.examenRepo = examenRepo;
        setSizeFull();

        add(new H2("Consultation des Rapports"));

        // 1. Configuration de la Grille (Gauche)
        configureGrid();

        // 2. Configuration de la Prévisualisation (Droite)
        configureReportPreview();

        // 3. Layout Principal (Split)
        SplitLayout splitLayout = new SplitLayout(grid, reportPreview);
        splitLayout.setSizeFull();
        splitLayout.setSplitterPosition(30); // 30% pour la liste

        add(splitLayout);

        // Charger uniquement les examens avec un rapport validé
        refreshGrid();
    }

    private void configureGrid() {
        grid.removeAllColumns();

        // Colonne Date
        grid.addColumn(exam -> exam.getScheduledDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                .setHeader("Date")
                .setSortable(true)
                .setWidth("120px").setFlexGrow(0);

        // Colonne Patient
        grid.addColumn(exam -> exam.getPatient().getNom() + " " + exam.getPatient().getPrenom())
                .setHeader("Patient")
                .setSortable(true);

        // Colonne Examen
        grid.addColumn(Examen::getProcedureName).setHeader("Examen");

        // Listener
        grid.asSingleSelect().addValueChangeListener(event -> showReport(event.getValue()));
    }

    private void configureReportPreview() {
        reportPreview = new VerticalLayout();
        reportPreview.setPadding(true);
        reportPreview.setSpacing(true);
        reportPreview.getStyle().set("background-color", "#f5f5f5"); // Fond gris léger style papier

        // Création de la "Feuille" blanche
        reportContentDiv = new Div();
        reportContentDiv.addClassNames(
                LumoUtility.Background.BASE,
                LumoUtility.Padding.LARGE,
                LumoUtility.BoxShadow.MEDIUM,
                LumoUtility.BorderRadius.MEDIUM
        );
        reportContentDiv.setWidthFull();
        reportContentDiv.setVisible(false); // Caché par défaut

        // En-tête du rapport
        H3 hospitalTitle = new H3("CENTRE HOSPITALIER KIDA SYSTEM");
        hospitalTitle.getStyle().set("text-align", "center").set("color", "#2c3e50");

        patientNameHeader = new H2();
        examDateSpan = new Span();

        H4 sectionRapport = new H4("COMPTE RENDU RADIOLOGIQUE");
        sectionRapport.getStyle().set("text-decoration", "underline");

        contentParagraph = new Paragraph();
        contentParagraph.getStyle().set("white-space", "pre-line"); // Garde les sauts de ligne

        H4 sectionConclusion = new H4("CONCLUSION");
        sectionConclusion.getStyle().set("text-decoration", "underline");

        conclusionParagraph = new Paragraph();
        conclusionParagraph.getStyle().set("font-weight", "bold");

        // Bouton d'impression
        Button printButton = new Button("Imprimer / PDF", VaadinIcon.PRINT.create());
        printButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        printButton.addClickListener(e -> {
            this.getUI().ifPresent(ui -> ui.getPage().executeJs("window.print();"));
        });

        // Assemblage de la feuille
        reportContentDiv.add(
                hospitalTitle,
                new Hr(), // Ligne horizontale
                new HorizontalLayout(new Span("Patient : "), patientNameHeader),
                new HorizontalLayout(new Span("Date d'examen : "), examDateSpan),
                new HtmlComponent("br"), // CORRECTION ICI (au lieu de new Br())
                sectionRapport,
                contentParagraph,
                new HtmlComponent("br"), // CORRECTION ICI
                sectionConclusion,
                conclusionParagraph,
                new HtmlComponent("br"), // CORRECTION ICI
                new HtmlComponent("br"), // CORRECTION ICI
                new Span("Signé électroniquement par le Radiologue.")
        );

        reportPreview.add(printButton, reportContentDiv);
    }

    private void showReport(Examen exam) {
        if (exam != null && exam.getRapport() != null) {
            // Remplissage des données
            patientNameHeader.setText(exam.getPatient().getNom().toUpperCase() + " " + exam.getPatient().getPrenom());
            examDateSpan.setText(exam.getScheduledDate().format(DateTimeFormatter.ofPattern("dd MMMM yyyy à HH:mm")));

            contentParagraph.setText(exam.getRapport().getContenu());
            conclusionParagraph.setText(exam.getRapport().getConclusion());

            reportContentDiv.setVisible(true);
        } else {
            reportContentDiv.setVisible(false);
        }
    }

    private void refreshGrid() {
        // Filtre : On ne veut que les examens qui ont un rapport (Statut COMPLETED)
        var completedExams = examenRepo.findAll().stream()
                .filter(e -> "COMPLETED".equals(e.getStatut()) && e.getRapport() != null)
                .collect(Collectors.toList());

        grid.setItems(completedExams);
    }
}