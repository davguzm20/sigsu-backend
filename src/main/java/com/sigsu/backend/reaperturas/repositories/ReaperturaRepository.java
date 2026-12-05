package com.sigsu.backend.reaperturas.repositories;

import com.sigsu.backend.reaperturas.entities.EstadoReaperturaEnum;
import com.sigsu.backend.reaperturas.entities.ReaperturaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReaperturaRepository extends JpaRepository<ReaperturaEntity, Integer> {

    Optional<ReaperturaEntity> findFirstBySolicitudIdAndEstadoOrderBySolicitadaEnDesc(Integer solicitudId,
                                                                                    EstadoReaperturaEnum estado);

    boolean existsBySolicitudIdAndEstado(Integer solicitudId, EstadoReaperturaEnum estado);

    Optional<ReaperturaEntity> findByIdAndSolicitudId(Integer id, Integer solicitudId);

    List<ReaperturaEntity> findBySolicitudIdInAndEstadoOrderBySolicitadaEnDesc(List<Integer> solicitudIds,
                                                                              EstadoReaperturaEnum estado);
}
