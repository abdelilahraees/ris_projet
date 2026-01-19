package com.kida.ris_projet.dicom;

import com.kida.ris_projet.models.Examen;
import com.kida.ris_projet.repository.ExamenRepository;
import org.dcm4che3.data.*;
import org.dcm4che3.net.*;
import org.dcm4che3.net.pdu.PresentationContext;
import org.dcm4che3.net.service.BasicCFindSCP;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class MwlFindScp extends BasicCFindSCP {

    private final ExamenRepository examenRepo;
    private final DateTimeFormatter daFormat = DateTimeFormatter.ofPattern("yyyyMMdd");
    private final DateTimeFormatter tmFormat = DateTimeFormatter.ofPattern("HHmmss");

    public MwlFindScp(ExamenRepository repo) {
        super(UID.ModalityWorklistInformationModelFind);
        this.examenRepo = repo;
    }

    @Override
    public void onDimseRQ(Association as, PresentationContext pc, Dimse dimse,
                          Attributes cmd, Attributes keys) throws IOException {

        System.out.println("🔍 [SCP] Requête Worklist (C-FIND) reçue...");

        if (dimse != Dimse.C_FIND_RQ) {
            throw new IOException("Commande DICOM non supportée : " + dimse);
        }

        try {
            // --- MODIFICATION CLÉ ---
            // Au lieu de findAll(), on cherche SEULEMENT ceux marqués comme "Envoyés"
            // Cela permet de simuler une Worklist où l'on pousse les examens manuellement
            List<Examen> examens = examenRepo.findByEstEnvoyeMwlTrue();

            System.out.println("   -> Examens disponibles pour la modalité : " + examens.size());

            for (Examen exam : examens) {
                // Sécurité : Si l'examen ou le patient est incomplet, on ignore
                if (exam == null || exam.getPatient() == null) {
                    continue;
                }

                Attributes mwlItem = new Attributes();

                // --- 1. Informations Patient ---
                String nom = (exam.getPatient().getNom() != null) ? exam.getPatient().getNom() : "INCONNU";
                String prenom = (exam.getPatient().getPrenom() != null) ? exam.getPatient().getPrenom() : "";
                mwlItem.setString(Tag.PatientName, VR.PN, nom + "^" + prenom);

                mwlItem.setString(Tag.PatientID, VR.LO, exam.getPatient().getIpp());
                mwlItem.setString(Tag.PatientSex, VR.CS, exam.getPatient().getSexe());

                if (exam.getPatient().getDateNaissance() != null) {
                    mwlItem.setString(Tag.PatientBirthDate, VR.DA, exam.getPatient().getDateNaissance().format(daFormat));
                }

                // --- 2. Informations Examen ---
                mwlItem.setString(Tag.AccessionNumber, VR.SH, exam.getAccessionNumber());
                mwlItem.setString(Tag.StudyInstanceUID, VR.UI, "1.2.840.10008.5.1.4.1.1.1." + exam.getId());
                mwlItem.setString(Tag.RequestedProcedureDescription, VR.LO, exam.getProcedureName());

                // --- 3. Informations SPS (Scheduled Procedure Step) ---
                Sequence spsSeq = mwlItem.newSequence(Tag.ScheduledProcedureStepSequence, 1);
                Attributes spsItem = new Attributes();

                spsItem.setString(Tag.ScheduledStationAETitle, VR.AE, "ANY-MODALITY");
                spsItem.setString(Tag.Modality, VR.CS, exam.getModality());
                spsItem.setString(Tag.ScheduledProcedureStepID, VR.SH, "SPS-" + exam.getId());

                // Gestion des dates planifiées
                if (exam.getScheduledDate() != null) {
                    spsItem.setString(Tag.ScheduledProcedureStepStartDate, VR.DA, exam.getScheduledDate().format(daFormat));
                    spsItem.setString(Tag.ScheduledProcedureStepStartTime, VR.TM, exam.getScheduledDate().format(tmFormat));
                }

                // Description technique (ex: Région anatomique + Contraste)
                String desc = (exam.getRegion() != null) ? exam.getRegion() : "";
                if (exam.isAvecContraste()) {
                    desc += " | +CONTRASTE";
                }
                spsItem.setString(Tag.ScheduledProcedureStepDescription, VR.LO, desc);

                spsSeq.add(spsItem);

                // Envoi de la réponse partielle (Pending) pour cet examen
                as.writeDimseRSP(pc, Commands.mkCFindRSP(cmd, Status.Pending), mwlItem);
                System.out.println("   ✅ Item envoyé : " + nom + " (Acc: " + exam.getAccessionNumber() + ")");
            }

            // Fin de la transmission (Success)
            as.writeDimseRSP(pc, Commands.mkCFindRSP(cmd, Status.Success), null);

        } catch (Exception e) {
            System.err.println("❌ ERREUR CRITIQUE DANS MwlFindScp : ");
            e.printStackTrace();
            // En cas d'erreur, on envoie un statut d'échec
            as.writeDimseRSP(pc, Commands.mkCFindRSP(cmd, Status.ProcessingFailure), null);
        }
    }
}