package com.kida.ris_projet.views;

import com.kida.ris_projet.layouts.MainLayout;
import com.kida.ris_projet.models.Examen;
import com.kida.ris_projet.models.Patient;
import com.kida.ris_projet.repository.ExamenRepository;
import com.kida.ris_projet.repository.PatientRepository;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Route;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.UUID;

@Route(value = "secretaire", layout = MainLayout.class) // Accessible via http://localhost:8080/secretaire
public class SecretaryView extends HorizontalLayout {

    private final PatientRepository patientRepo;
    private final ExamenRepository examenRepo;

    // Composants UI - Liste des patients (Gauche)
    private Grid<Patient> gridPatient = new Grid<>(Patient.class);
    private TextField filterText = new TextField();

    // Composants UI - Formulaire Examen (Droite)
    private TextField procedureName = new TextField("Nom Procédure / Protocole");
    private ComboBox<String> modality = new ComboBox<>("Modalité");
    private ComboBox<String> region = new ComboBox<>("Région");
    private ComboBox<String> lateralite = new ComboBox<>("Latéralité");

    // Section Contraste
    private Checkbox avecContraste = new Checkbox("Injection de Contraste ?");
    private TextField typeContraste = new TextField("Type de Produit");
    private TextField debitInjection = new TextField("Débit (m/s)");

    private Button saveButton = new Button("Valider & Envoyer vers MWL");

    // Patient sélectionné actuellement
    private Patient selectedPatient;

    @Autowired
    public SecretaryView(PatientRepository patientRepo, ExamenRepository examenRepo) {
        this.patientRepo = patientRepo;
        this.examenRepo = examenRepo;

        setSizeFull();
        configureGrid();

        // --- COLONNE GAUCHE : Gestion Patients ---
        VerticalLayout leftLayout = new VerticalLayout();
        leftLayout.setWidth("40%");

        Button addPatientBtn = new Button("Nouveau Patient", e -> openPatientDialog());
        HorizontalLayout toolbar = new HorizontalLayout(filterText, addPatientBtn);
        filterText.setPlaceholder("Rechercher par nom...");

        leftLayout.add(new H3("Liste des Patients"), toolbar, gridPatient);

        // --- COLONNE DROITE : Création Examen (SPS) ---
        VerticalLayout rightLayout = new VerticalLayout();
        rightLayout.setWidth("60%");
        rightLayout.getStyle().set("border-left", "1px solid #ddd").set("padding-left", "20px");

        FormLayout formLayout = new FormLayout();

        // Configuration des listes déroulantes selon votre tableau
        modality.setItems("CT", "US", "CR", "MR");
        region.setItems("Abdomen", "Head", "Chest", "Hand");
        lateralite.setItems("N/A", "Gauche", "Droite", "Bilatéral");

        // Logique d'affichage du contraste
        typeContraste.setVisible(false);
        debitInjection.setVisible(false);
        avecContraste.addValueChangeListener(e -> {
            boolean isChecked = e.getValue();
            typeContraste.setVisible(isChecked);
            debitInjection.setVisible(isChecked);
        });

        // Remplissage rapide (Protocoles) - Comme sur votre flèche dans le tableau
        ComboBox<String> protocolTemplate = new ComboBox<>("Protocoles Rapides");
        protocolTemplate.setItems("CT Abdomen Embolie", "CT Abdomen Rachis", "Radio Thorax");
        protocolTemplate.addValueChangeListener(e -> applyProtocol(e.getValue()));

        formLayout.add(
                protocolTemplate,
                procedureName, modality, region, lateralite,
                avecContraste, typeContraste, debitInjection
        );

        saveButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        saveButton.addClickListener(e -> saveExamen());
        saveButton.setEnabled(false); // Désactivé tant qu'aucun patient n'est choisi

        rightLayout.add(new H3("Nouvel Examen (SPS)"), formLayout, saveButton);

        // Assemblage
        add(leftLayout, rightLayout);
        updateList();
    }

    // --- LOGIQUE METIER ---

    private void configureGrid() {
        gridPatient.setColumns("ipp", "nom", "prenom", "dateNaissance", "sexe");
        gridPatient.asSingleSelect().addValueChangeListener(event -> {
            selectedPatient = event.getValue();
            saveButton.setEnabled(selectedPatient != null);
            if(selectedPatient != null) {
                Notification.show("Patient sélectionné : " + selectedPatient.getNom());
            }
        });
    }

    private void applyProtocol(String protoName) {
        if (protoName == null) return;
        procedureName.setValue(protoName);

        if (protoName.contains("CT")) modality.setValue("CT");
        if (protoName.contains("Radio")) modality.setValue("CR");

        if (protoName.contains("Abdomen")) region.setValue("Abdomen");
        if (protoName.contains("Thorax")) region.setValue("Chest");

        if (protoName.contains("Embolie")) {
            avecContraste.setValue(true);
            typeContraste.setValue("IV Iodine");
            debitInjection.setValue("4 m/s");
        } else {
            avecContraste.setValue(false);
        }
    }

    private void saveExamen() {
        if (selectedPatient == null) return;

        Examen examen = Examen.builder()
                .patient(selectedPatient)
                .accessionNumber("ACC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .procedureName(procedureName.getValue())
                .modality(modality.getValue())
                .lateralite(lateralite.getValue())
                .avecContraste(avecContraste.getValue())
                .typeContraste(typeContraste.getValue())
                .debitInjection(debitInjection.getValue())
                .scheduledDate(LocalDateTime.now())
                .statut("SCHEDULED")
                .build();

        examenRepo.save(examen);

        Notification.show("✅ Examen sauvegardé et ajouté à la Worklist DICOM !");

        // Reset form
        procedureName.clear();
        avecContraste.setValue(false);
    }

    private void updateList() {
        gridPatient.setItems(patientRepo.findAll());
    }

    // Petite fenêtre popup pour créer un patient rapidement
    private void openPatientDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Nouveau Patient");

        TextField nom = new TextField("Nom");
        TextField prenom = new TextField("Prénom");
        TextField ipp = new TextField("IPP (ID Hôpital)");
        DatePicker dob = new DatePicker("Date de Naissance");
        ComboBox<String> sexe = new ComboBox<>("Sexe");
        sexe.setItems("M", "F", "O");

        Button save = new Button("Enregistrer", e -> {
            Patient p = Patient.builder()
                    .nom(nom.getValue())
                    .prenom(prenom.getValue())
                    .ipp(ipp.getValue())
                    .dateNaissance(dob.getValue())
                    .sexe(sexe.getValue())
                    .build();
            patientRepo.save(p);
            updateList();
            dialog.close();
            Notification.show("Patient créé !");
        });

        VerticalLayout layout = new VerticalLayout(ipp, nom, prenom, dob, sexe, save);
        dialog.add(layout);
        dialog.open();
    }
}