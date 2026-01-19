package com.kida.ris_projet.dicom;

import com.kida.ris_projet.models.Examen;
import com.kida.ris_projet.repository.ExamenRepository;
import org.dcm4che3.data.Attributes;
import org.dcm4che3.data.Tag;
import org.dcm4che3.net.*;
import org.dcm4che3.net.pdu.PresentationContext;
import org.dcm4che3.net.service.BasicMPPSSCP;

import java.io.IOException;

public class MppsScp extends BasicMPPSSCP {

    private final ExamenRepository examenRepo;

    public MppsScp(ExamenRepository repo) {
        this.examenRepo = repo;
    }

    @Override
    public void onDimseRQ(Association as, PresentationContext pc, Dimse dimse,
                          Attributes cmd, Attributes data) throws IOException {

        // Vérifier si c'est bien du MPPS (N-CREATE ou N-SET)
        if (dimse != Dimse.N_CREATE_RQ && dimse != Dimse.N_SET_RQ) {
            super.onDimseRQ(as, pc, dimse, cmd, data);
            return;
        }

        System.out.println("📡 [MPPS] Message reçu : " + dimse);

        // 1. Récupérer les données
        String accessionNumber = null;
        String status = null;

        if (data != null) {
            accessionNumber = data.getString(Tag.AccessionNumber);
            status = data.getString(Tag.PerformedProcedureStepStatus); // "IN PROGRESS" ou "COMPLETED"
        }

        System.out.println("   -> Accession : " + accessionNumber);
        System.out.println("   -> Nouveau Statut : " + status);

        if (accessionNumber != null && !accessionNumber.isEmpty()) {
            try {
                // 2. Trouver l'examen en base
                Examen examen = examenRepo.findExamenByAccessionNumber(accessionNumber);

                if (examen != null) {
                    boolean updated = false;

                    // 3. Mettre à jour le statut
                    if ("IN PROGRESS".equalsIgnoreCase(status)) {
                        examen.setStatut("EN_COURS");
                        updated = true;
                        System.out.println("   ✅ Examen passé à EN_COURS");
                    } else if ("COMPLETED".equalsIgnoreCase(status)) {
                        examen.setStatut("TERMINE");
                        updated = true;
                        System.out.println("   ✅ Examen passé à TERMINE");
                    } else if ("DISCONTINUED".equalsIgnoreCase(status)) {
                        examen.setStatut("ANNULE");
                        updated = true;
                    }

                    // 4. Sauvegarder
                    if (updated) {
                        examenRepo.save(examen);
                    }
                } else {
                    System.err.println("   ⚠️ Examen introuvable pour Accession: " + accessionNumber);
                }
            } catch (Exception e) {
                System.err.println("   ❌ Erreur BDD lors du MPPS : " + e.getMessage());
                e.printStackTrace();
            }
        }

        // 5. Répondre "Succès" au robot (CORRECTION ICI)
        Attributes responseCmd;
        if (dimse == Dimse.N_CREATE_RQ) {
            responseCmd = Commands.mkNCreateRSP(cmd, Status.Success);
        } else {
            responseCmd = Commands.mkNSetRSP(cmd, Status.Success);
        }

        as.writeDimseRSP(pc, responseCmd, null);
    }
}