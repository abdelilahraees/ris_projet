package com.kida.ris_projet.repository;

import com.kida.ris_projet.models.Rapport;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RapportRepository  extends JpaRepository<Rapport, Long> {
}
