package com.kida.ris_projet.hl7;

import ca.uhn.hl7v2.DefaultHapiContext;
import ca.uhn.hl7v2.HapiContext;
import ca.uhn.hl7v2.app.HL7Service;
import ca.uhn.hl7v2.model.Message;
import ca.uhn.hl7v2.model.v23.group.ORM_O01_ORDER;
import ca.uhn.hl7v2.model.v23.group.ORM_O01_PATIENT;
import ca.uhn.hl7v2.model.v23.message.ORM_O01;
import ca.uhn.hl7v2.model.v23.segment.OBR;
import ca.uhn.hl7v2.model.v23.segment.ORC;
import ca.uhn.hl7v2.model.v23.segment.PID;
import ca.uhn.hl7v2.protocol.ReceivingApplication;
import ca.uhn.hl7v2.protocol.ReceivingApplicationException;
import com.kida.ris_projet.models.Examen;
import com.kida.ris_projet.models.Patient;
import com.kida.ris_projet.repository.ExamenRepository;
import com.kida.ris_projet.repository.PatientRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
// On utilise java.time (Standard Java 8+)
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;

@Component
public class Hl7Listener implements ReceivingApplication<Message> {

    @Autowired private PatientRepository patientRepo;
    @Autowired private ExamenRepository examenRepo;

    private HL7Service server;

    @PostConstruct
    public void start() throws InterruptedException {
        HapiContext context = new DefaultHapiContext();
        // Port 2575 est le standard pour recevoir du HL7
        server = context.newServer(2575, false);
        server.registerApplication("ORM", "O01", this);
        server.startAndWait();
        System.out.println("✅ Serveur HL7 (RIS) démarré sur le port 2575");
    }

    @PreDestroy
    public void stop() {
        if (server != null) server.stop();
    }

    @Override
    public Message processMessage(Message theMessage, Map<String, Object> theMetadata)
            throws ReceivingApplicationException, ca.uhn.hl7v2.HL7Exception {

        if (theMessage instanceof ORM_O01) {
            System.out.println("📩 Message HL7 ORM^O01 reçu ! Traitement en cours...");
            ORM_O01 msg = (ORM_O01) theMessage;

            try {
                // --- 1. Extraire les données du PATIENT (PID) ---
                ORM_O01_PATIENT patientGroup = msg.getPATIENT();
                PID pid = patientGroup.getPID();

                String ipp = pid.getPatientIDInternalID(0).getID().getValue(); // Identifiant unique
                String nom = pid.getPatientName(0).getFamilyName().getValue();
                String prenom = pid.getPatientName(0).getGivenName().getValue();

                // Gestion des doublons : On cherche si le patient existe déjà
                Patient patient = patientRepo.findByIpp(ipp);

                if (patient == null) {
                    // Création d'un nouveau patient
                    patient = Patient.builder()
                            .ipp(ipp)
                            .nom(nom)
                            .prenom(prenom)
                            .sexe("I") // I = Inconnu par défaut si non fourni
                            .build();
                    patientRepo.save(patient);
                    System.out.println("   👤 Nouveau patient créé : " + nom + " " + prenom);
                } else {
                    System.out.println("   👤 Patient existant trouvé : " + patient.getNom());
                }

                // --- 2. Extraire les données de la COMMANDE (ORDER -> OBR) ---
                // Attention à la hiérarchie HAPI : ORDER -> ORDER_DETAIL -> OBR
                ORM_O01_ORDER orderGroup = msg.getORDER(0);
                ORC orc = orderGroup.getORC();
                OBR obr = orderGroup.getORDER_DETAIL().getOBR();

                String accNum = orc.getPlacerOrderNumber(0).getEntityIdentifier().getValue();
                String procedureName = obr.getUniversalServiceIdentifier().getIdentifier().getValue(); // Ex: "Scanner Crane"
                String modality = obr.getUniversalServiceIdentifier().getText().getValue(); // Ex: "CT", "MR"

                // Parsing de la date (Format HL7 standard: yyyyMMddHHmm)
                String dateStr = obr.getRequestedDateTime().getTimeOfAnEvent().getValue();
                LocalDateTime scheduledDate = LocalDateTime.now(); // Par défaut maintenant
                if (dateStr != null && !dateStr.isEmpty()) {
                    try {
                        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
                        scheduledDate = LocalDateTime.parse(dateStr.substring(0, 12), formatter);
                    } catch (Exception e) {
                        System.err.println("   ⚠️ Erreur format date (" + dateStr + "), utilisation heure actuelle.");
                    }
                }

                // --- 3. Sauvegarder l'EXAMEN ---
                Examen examen = Examen.builder()
                        .accessionNumber(accNum)
                        .modality(modality != null ? modality : "OT") // OT = Other par défaut
                        .procedureName(procedureName)
                        .region(procedureName) // On utilise le nom comme région par simplicité
                        .statut("SCHEDULED")
                        .scheduledDate(scheduledDate)
                        .patient(patient)
                        .build();

                examenRepo.save(examen);
                System.out.println("   ✅ Examen planifié : " + procedureName + " (" + modality + ") pour " + scheduledDate);

            } catch (Exception e) {
                e.printStackTrace();
                // En cas d'erreur métier, on pourrait renvoyer un NACK (Negative ACK), mais ici on log juste.
            }
        }

        // On répond toujours ACK (Succès) au système émetteur
        try { return theMessage.generateACK(); } catch (IOException e) { throw new RuntimeException(e); }
    }

    @Override
    public boolean canProcess(Message theMessage) { return true; }
}