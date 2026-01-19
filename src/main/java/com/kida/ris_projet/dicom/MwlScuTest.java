//package com.kida.ris_projet.dicom;
//
//import org.dcm4che3.data.*;
//import org.dcm4che3.net.*;
//import org.dcm4che3.net.pdu.AAssociateRQ;
//import org.dcm4che3.net.pdu.PresentationContext;
//import org.dcm4che3.net.service.DicomServiceRegistry;
//
//import java.io.IOException;
//import java.security.GeneralSecurityException;
//import java.util.concurrent.Executors;
//
//public class MwlScuTest {
//
//    public static void main(String[] args) throws IOException, InterruptedException, GeneralSecurityException {
//        System.out.println("🤖 Lancement du SIMULATEUR DE MODALITE (Boucle Infinie)...");
//
//        // 1. Configuration du Client (faite une seule fois au début)
//        Device device = new Device("SIMULATOR_CT");
//        ApplicationEntity ae = new ApplicationEntity("CT_SCANNER");
//        Connection conn = new Connection();
//        device.addConnection(conn);
//        device.addApplicationEntity(ae);
//        ae.addConnection(conn);
//        ae.setAssociationAcceptor(true);
//        ae.setDimseRQHandler(new DicomServiceRegistry());
//        device.setExecutor(Executors.newCachedThreadPool());
//        device.setScheduledExecutor(Executors.newSingleThreadScheduledExecutor());
//
//        // --- DÉBUT DE LA BOUCLE INFINIE ---
//        while (true) {
//            try {
//                System.out.println("\n⏳ Nouvelle vérification de la Worklist (Polling)...");
//
//                // 2. Préparation de la connexion
//                Connection remoteConn = new Connection(null, "localhost", 11112);
//                AAssociateRQ rq = new AAssociateRQ();
//                rq.addPresentationContext(new PresentationContext(1, UID.ModalityWorklistInformationModelFind, UID.ImplicitVRLittleEndian));
//                rq.setCalledAET("RIS_SCP");
//
//                // 3. Connexion
//                Association as = ae.connect(remoteConn, rq);
//
//                // 4. Critères de recherche
//                Attributes keys = new Attributes();
//                keys.setString(Tag.PatientName, VR.PN, "*"); // Tous les noms
//                keys.setString(Tag.AccessionNumber, VR.SH, "");
//                keys.setString(Tag.PatientID, VR.LO, "");
//
//                Sequence seq = keys.newSequence(Tag.ScheduledProcedureStepSequence, 1);
//                Attributes sps = new Attributes();
//                sps.setString(Tag.Modality, VR.CS, "");
//                sps.setString(Tag.ScheduledProcedureStepStartDate, VR.DA, "");
//                seq.add(sps);
//
//                // 5. Envoi de la requête
//                as.cfind(UID.ModalityWorklistInformationModelFind, Priority.NORMAL, keys, null, new DimseRSPHandler(as.nextMessageID()) {
//                    @Override
//                    public void onDimseRSP(Association as, Attributes cmd, Attributes data) {
//                        super.onDimseRSP(as, cmd, data);
//                        int status = cmd.getInt(Tag.Status, -1);
//
//                        if (status == Status.Pending || status == Status.PendingWarning) {
//                            if (data != null) {
//                                String nom = data.getString(Tag.PatientName, "Inconnu");
//                                String acc = data.getString(Tag.AccessionNumber, "N/A");
//                                System.out.println("   👉 Tâche trouvée : " + nom + " [" + acc + "]");
//                            }
//                        }
//                    }
//                });
//
//                // 6. Fermeture propre de la connexion pour ce tour
//                if (as.isReadyForDataTransfer()) {
//                    as.waitForOutstandingRSP();
//                    as.release();
//                }
//
//            } catch (Exception e) {
//                System.err.println("⚠️ Erreur de connexion (Le serveur est-il allumé ?) : " + e.getMessage());
//            }
//
//            // 7. Pause de 5 secondes avant de recommencer
//            System.out.println("💤 Pause de 5 secondes...");
//            Thread.sleep(5000);
//        }
//    }
//}