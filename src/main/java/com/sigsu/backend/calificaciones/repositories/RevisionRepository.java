package com.sigsu.backend.calificaciones.repositories;

import com.sigsu.backend.calificaciones.entities.RevisionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RevisionRepository extends JpaRepository<RevisionEntity, Integer> {

    Optional<RevisionEntity> findFirstBySolicitudIdAndCerradaEnIsNullOrderByIdDesc(Integer solicitudId);

    boolean existsBySolicitudIdAndCerradaEnIsNull(Integer solicitudId);

    List<RevisionEntity> findByCerradaEnIsNullOrderByVenceEnAsc();

    List<RevisionEntity> findByCerradaEnIsNullAndVenceEnLessThanEqualOrderByVenceEnAsc(LocalDateTime venceEn);

    List<RevisionEntity> findBySolicitudIdOrderByCreadoEnAsc(Integer solicitudId);
}
