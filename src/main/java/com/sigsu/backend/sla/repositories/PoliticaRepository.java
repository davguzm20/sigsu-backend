package com.sigsu.backend.sla.repositories;

import com.sigsu.backend.sla.entities.PoliticaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PoliticaRepository extends JpaRepository<PoliticaEntity, Integer> {

    Optional<PoliticaEntity> findFirstByVigenteDesdeLessThanEqualOrderByVersionDesc(LocalDateTime ahora);

    Optional<PoliticaEntity> findFirstByOrderByVersionDesc();
}
