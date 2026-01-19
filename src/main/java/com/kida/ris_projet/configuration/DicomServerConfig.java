package com.kida.ris_projet.configuration;

import com.kida.ris_projet.dicom.MwlFindScp;
import com.kida.ris_projet.dicom.MppsScp; // Assurez-vous d'avoir cet import
import com.kida.ris_projet.repository.ExamenRepository;
import org.dcm4che3.data.UID;
import org.dcm4che3.net.*;
import org.dcm4che3.net.service.DicomServiceRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.concurrent.Executors;

@Configuration
public class DicomServerConfig {

    @Autowired
    private ExamenRepository examenRepo;

    private Device device;

    @PostConstruct
    public void startDicomServer() throws IOException, GeneralSecurityException {
        device = new Device("SPRING_RIS");
        ApplicationEntity ae = new ApplicationEntity("RIS_SCP");
        Connection conn = new Connection();

        device.addConnection(conn);
        device.addApplicationEntity(ae);
        ae.setAssociationAcceptor(true);
        ae.addConnection(conn);

        // --- 1. CONFIGURATION WORKLIST ---
        ae.addTransferCapability(new TransferCapability(
                null,
                UID.ModalityWorklistInformationModelFind,
                TransferCapability.Role.SCP,
                UID.ImplicitVRLittleEndian
        ));

        // --- 2. CONFIGURATION MPPS (CORRECTION ICI) ---
        ae.addTransferCapability(new TransferCapability(
                null,
                UID.ModalityPerformedProcedureStep, // <-- Correction: UID correct
                TransferCapability.Role.SCP,
                UID.ImplicitVRLittleEndian
        ));

        // --- 3. Enregistrement des Services ---
        DicomServiceRegistry serviceRegistry = new DicomServiceRegistry();
        serviceRegistry.addDicomService(new MwlFindScp(examenRepo));
        serviceRegistry.addDicomService(new MppsScp(examenRepo)); // Enregistrement du MPPS
        ae.setDimseRQHandler(serviceRegistry);

        // Configuration Réseau
        conn.setPort(11112);
        conn.setBindAddress("0.0.0.0");

        device.setExecutor(Executors.newCachedThreadPool());
        device.setScheduledExecutor(Executors.newSingleThreadScheduledExecutor());
        device.bindConnections();

        System.out.println("☢️  RIS DICOM Server (MWL + MPPS) démarré sur 0.0.0.0:11112");
    }

    @PreDestroy
    public void stop() {
        if (device != null) {
            device.unbindConnections();
            System.out.println("🛑 Serveur DICOM arrêté.");
        }
    }
}