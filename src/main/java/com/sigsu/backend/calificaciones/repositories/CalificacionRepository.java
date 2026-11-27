package com.sigsu.backend.calificaciones.repositories;

import com.sigsu.backend.calificaciones.entities.CalificacionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CalificacionRepository extends JpaRepository<CalificacionEntity, Integer> {

    List<CalificacionEntity> findBySolicitudIdOrderByCreadoEnAscIdAsc(Integer solicitudId);

    Optional<CalificacionEntity> findFirstBySolicitudIdOrderByCreadoEnDescIdDesc(Integer solicitudId);

    boolean existsBySolicitudId(Integer solicitudId);

    List<CalificacionEntity> findBySolicitudIdInOrderByCreadoEnAscIdAsc(Collection<Integer> solicitudIds);
}
