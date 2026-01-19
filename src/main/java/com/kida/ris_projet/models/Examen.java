package com.kida.ris_projet.models;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime; // IMPORTANT : Utilisez java.time, pas Joda Time

@Data
@Builder
@Entity
@AllArgsConstructor
@NoArgsConstructor
public class Examen {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String accessionNumber; // Le numéro unique (ex: ACC-2026-001)

    // --- Détails Techniques (SPS - Vu sur le tableau) ---
    private String modality;        // ex: CT, MR, US
    private String region;          // ex: Abdomen, Chest
    private String lateralite;      // ex: Gauche, Droite, Bilatéral

    // --- Gestion du Contraste ---
    private boolean avecContraste;  // Case à cocher (OUI/NON)
    private String typeContraste;   // ex: IV Iodine
    private String debitInjection;  // ex: 4 m/s

    private String procedureName;   // ex: CT Abdomen Embolie
    private LocalDateTime scheduledDate; // Date et heure du RDV
    private String statut;          // ex: SCHEDULED, COMPLETED

    @ManyToOne
    @JoinColumn(name = "patient_id") // Optionnel mais plus propre en SQL
    private Patient patient;

    @OneToOne(mappedBy = "examen", cascade = CascadeType.ALL)
    private Rapport rapport;

    // Dans com.kida.ris_projet.models.Examen

    @Column(name = "est_envoye_mwl")
    private boolean estEnvoyeMwl = false; // Par défaut, non visible

    // Générez les Getters et Setters
    public boolean isEstEnvoyeMwl() { return estEnvoyeMwl; }
    public void setEstEnvoyeMwl(boolean estEnvoyeMwl) { this.estEnvoyeMwl = estEnvoyeMwl; }


    // GETTER ET SETTER pour le rapport
    public Rapport getRapport() {
        return rapport;
    }

    public void setRapport(Rapport rapport) {
        this.rapport = rapport;
        // Important pour la cohérence bidirectionnelle
        if (rapport != null) {
            rapport.setExamen(this);
        }
    }
}