package com.kida.ris_projet.repository;

import com.kida.ris_projet.models.Examen;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ExamenRepository extends JpaRepository<Examen, Long> {
    Examen findExamenByAccessionNumber(String accessionNumber);


    // Pour trouver les examens entre 00:00 et 23:59 d'un jour donné
    List<Examen> findByScheduledDateBetween(LocalDateTime start, LocalDateTime end);

    // Pour le SCP : trouver seulement ceux qui sont marqués comme envoyés
    List<Examen> findByEstEnvoyeMwlTrue();

    List<Examen> findByEstEnvoyeMwlFalse(); // Pour la liste de gauche
}
