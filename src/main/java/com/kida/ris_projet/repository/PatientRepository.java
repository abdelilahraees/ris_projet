package com.kida.ris_projet.repository;

import com.kida.ris_projet.models.Patient;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    Patient findByIpp(String ipp);
}
