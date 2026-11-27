package com.sigsu.backend.sla.repositories;

import com.sigsu.backend.sla.entities.FeriadoEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface FeriadoRepository extends JpaRepository<FeriadoEntity, Integer> {

    List<FeriadoEntity> findByVersionOrderByFechaAsc(Integer version);

    @Query("select max(feriado.version) from FeriadoEntity feriado where feriado.vigenteDesde <= :ahora")
    Optional<Integer> findActiveVersion(@Param("ahora") LocalDateTime ahora);

    @Query("select max(feriado.version) from FeriadoEntity feriado")
    Optional<Integer> findLastVersion();

    boolean existsByVersionAndFecha(Integer version, LocalDate fecha);
}
