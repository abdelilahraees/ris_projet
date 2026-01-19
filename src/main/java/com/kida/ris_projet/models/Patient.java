package com.kida.ris_projet.models;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate; // IMPORTANT : Utilisez java.time

@Data
@Builder
@Entity
@AllArgsConstructor
@NoArgsConstructor
public class Patient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // --- Identifiants ---
    @Column(unique = true) // L'IPP doit être unique
    private String ipp;    // Patient Id (ex: 12345)

    private String cin;    // Piece Identité (ex: AB123456)

    // --- État Civil ---
    private String nom;
    private String prenom;

    private LocalDate dateNaissance; // DOB (Date of Birth)

    private String sexe;   // GENDER (M, F, O)

    private String race;   // RACE (Optionnel, vu sur le tableau)

    // Constructeur utilitaire pour HL7 (si besoin de compatibilité avec votre code existant)
    public Patient(String ipp, String nom, String prenom, String sexe, LocalDate dateNaissance) {
        this.ipp = ipp;
        this.nom = nom;
        this.prenom = prenom;
        this.sexe = sexe;
        this.dateNaissance = dateNaissance;
    }

    public Patient(Object o, String ipp, String nom, String inconnu, String m, String number) {
    }
}