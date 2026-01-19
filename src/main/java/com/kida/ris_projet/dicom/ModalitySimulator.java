//package com.kida.ris_projet.dicom;
//
//import org.dcm4che3.data.*;
//import org.dcm4che3.net.*;
//import org.dcm4che3.net.pdu.AAssociateRQ;
//import org.dcm4che3.net.pdu.PresentationContext;
//import org.dcm4che3.util.UIDUtils;
//
//import java.io.IOException;
//import java.security.GeneralSecurityException;
//import java.time.LocalDateTime;
//import java.time.format.DateTimeFormatter;
//import java.util.concurrent.Executors;
//
//public class ModalitySimulator {
//
//    // Configuration
//    private static final String RIS_HOST = "localhost";
//    private static final int RIS_PORT = 11112;
//    private static final String ORTHANC_HOST = "localhost";
//    private static final int ORTHANC_PORT = 4242; // Port DICOM d'Orthanc
//
//    public static void main(String[] args) throws Exception {
//        System.out.println("🤖 --- DÉMARRAGE DU SIMULATEUR DE MODALITÉ ---");
//
//        // ÉTAPE 1 : Interroger le RIS (Worklist)
//        // -------------------------------------------------
//        System.out.println("1️⃣ Connexion au RIS pour récupérer la Worklist...");
//        Attributes worklistResult = queryWorklist();
//
//        if (worklistResult == null) {
//            System.out.println("❌ Aucune tâche trouvée dans la Worklist. Arrêt.");
//            return;
//        }
//
//        // Extraction des données du RIS
//        String patientName = worklistResult.getString(Tag.PatientName);
//        String patientID = worklistResult.getString(Tag.PatientID);
//        String accessionNum = worklistResult.getString(Tag.AccessionNumber);
//        String studyUID = worklistResult.getString(Tag.StudyInstanceUID);
//
//        System.out.println("   ✅ Tâche trouvée pour : " + patientName);
//        System.out.println("   -> Préparation de l'examen (Scan)...");
//
//        // ÉTAPE 2 : Générer une fausse image DICOM
//        // -------------------------------------------------
//        Attributes dicomImage = generateFakeDicom(patientName, patientID, accessionNum, studyUID);
//
//        // ÉTAPE 3 : Envoyer l'image au PACS (Orthanc)
//        // -------------------------------------------------
//        System.out.println("2️⃣ Envoi de l'image au PACS (Orthanc)...");
//        sendToPacs(dicomImage);
//
//        System.out.println("🤖 --- FIN DE LA SIMULATION ---");
//    }
//
//    // --- Méthode : Récupérer la Worklist (C-FIND) ---
//    private static Attributes queryWorklist() throws IOException, InterruptedException, GeneralSecurityException, IncompatibleConnectionException {
//        Device device = new Device("SIM_MODALITY");
//        ApplicationEntity ae = new ApplicationEntity("MODALITY");
//        Connection conn = new Connection();
//        device.addConnection(conn);
//        device.addApplicationEntity(ae);
//        ae.addConnection(conn);
//        device.setExecutor(Executors.newSingleThreadExecutor());
//        device.setScheduledExecutor(Executors.newSingleThreadScheduledExecutor());
//
//        Connection remote = new Connection(null, RIS_HOST, RIS_PORT);
//        AAssociateRQ rq = new AAssociateRQ();
//        rq.addPresentationContext(new PresentationContext(1, UID.ModalityWorklistInformationModelFind, UID.ImplicitVRLittleEndian));
//        rq.setCalledAET("RIS_SCP");
//
//        Association as = ae.connect(remote, rq);
//
//        // Filtre de recherche (Tous les patients)
//        Attributes keys = new Attributes();
//        keys.setString(Tag.PatientName, VR.PN, "*");
//        keys.setString(Tag.ScheduledProcedureStepSequence, VR.SQ, "");
//
//        final Attributes[] result = {null}; // Wrapper pour stocker le résultat
//
//        as.cfind(UID.ModalityWorklistInformationModelFind, Priority.NORMAL, keys, null, new DimseRSPHandler(as.nextMessageID()) {
//            @Override
//            public void onDimseRSP(Association as, Attributes cmd, Attributes data) {
//                super.onDimseRSP(as, cmd, data);
//                if (data != null && result[0] == null) {
//                    result[0] = data; // On prend le premier résultat
//                }
//            }
//        });
//
//        Thread.sleep(1000); // Attente réponse
//        if (as.isReadyForDataTransfer()) as.release();
//        return result[0];
//    }
//
//    // --- Méthode : Générer un DICOM en mémoire ---
//    private static Attributes generateFakeDicom(String name, String pid, String accNum, String studyUid) {
//        Attributes dcm = new Attributes();
//
//        // Métadonnées obligatoires (Venant du RIS)
//        dcm.setString(Tag.PatientName, VR.PN, name);
//        dcm.setString(Tag.PatientID, VR.LO, pid);
//        dcm.setString(Tag.AccessionNumber, VR.SH, accNum);
//        dcm.setString(Tag.StudyInstanceUID, VR.UI, studyUid);
//
//        // Métadonnées générées par la modalité
//        dcm.setString(Tag.SOPClassUID, VR.UI, UID.SecondaryCaptureImageStorage);
//        dcm.setString(Tag.SOPInstanceUID, VR.UI, UIDUtils.createUID());
//        dcm.setString(Tag.SeriesInstanceUID, VR.UI, UIDUtils.createUID());
//        dcm.setDate(Tag.StudyDate, VR.DA, new java.util.Date());
//        dcm.setString(Tag.Modality, VR.CS, "OT"); // OT = Other
//
//        return dcm;
//    }
//
//    // --- Méthode : Envoyer au PACS (C-STORE) ---
//    private static void sendToPacs(Attributes dcm) throws IOException, InterruptedException, GeneralSecurityException, IncompatibleConnectionException {
//        Device device = new Device("SIM_MODALITY");
//        ApplicationEntity ae = new ApplicationEntity("MODALITY");
//        Connection conn = new Connection();
//        device.addConnection(conn);
//        device.addApplicationEntity(ae);
//        ae.addConnection(conn);
//        device.setExecutor(Executors.newSingleThreadExecutor());
//        device.setScheduledExecutor(Executors.newSingleThreadScheduledExecutor());
//
//        // Connexion à Orthanc (Port 4242)
//        Connection remote = new Connection(null, ORTHANC_HOST, ORTHANC_PORT);
//        AAssociateRQ rq = new AAssociateRQ();
//        // On déclare qu'on veut envoyer une image "Secondary Capture"
//        rq.addPresentationContext(new PresentationContext(1, UID.SecondaryCaptureImageStorage, UID.ImplicitVRLittleEndian));
//        rq.setCalledAET("ORTHANC");
//
//        Association as = ae.connect(remote, rq);
//
//        // Envoi C-STORE
//        String sopClassUID = dcm.getString(Tag.SOPClassUID);
//        String sopInstanceUID = dcm.getString(Tag.SOPInstanceUID);
//
//        as.cstore(sopClassUID, sopInstanceUID, Priority.NORMAL, new DataWriterAdapter(dcm), "0", new DimseRSPHandler(as.nextMessageID()));
//
//        System.out.println("   ✅ Image envoyée avec succès (C-STORE) !");
//
//        if (as.isReadyForDataTransfer()) as.release();
//    }
//}