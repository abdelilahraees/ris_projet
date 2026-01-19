package com.kida.ris_projet.models;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Rapport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(columnDefinition = "TEXT") // Permet de stocker un texte très long
    private String contenu;

    private String conclusion;

    private LocalDateTime dateRedaction;

    private boolean valide = false;

    // RELATION AVEC EXAMEN
    @OneToOne
    @JoinColumn(name = "examen_id") // C'est le Rapport qui porte la clé étrangère
    private Examen examen;

    // --- CONSTRUCTEURS ---
    public Rapport() {
        this.dateRedaction = LocalDateTime.now();
    }

    // --- GETTERS & SETTERS ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getContenu() { return contenu; }
    public void setContenu(String contenu) { this.contenu = contenu; }
    public String getConclusion() { return conclusion; }
    public void setConclusion(String conclusion) { this.conclusion = conclusion; }
    public LocalDateTime getDateRedaction() { return dateRedaction; }
    public void setDateRedaction(LocalDateTime dateRedaction) { this.dateRedaction = dateRedaction; }
    public boolean isValide() { return valide; }
    public void setValide(boolean valide) { this.valide = valide; }
    public Examen getExamen() { return examen; }
    public void setExamen(Examen examen) { this.examen = examen; }
}