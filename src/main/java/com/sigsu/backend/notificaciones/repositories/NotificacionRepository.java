package com.sigsu.backend.notificaciones.repositories;

import com.sigsu.backend.notificaciones.entities.NotificacionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface NotificacionRepository extends JpaRepository<NotificacionEntity, Integer> {

    List<NotificacionEntity> findByDestinatarioIdOrderByCreadoEnDesc(Integer destinatarioId);

    Optional<NotificacionEntity> findByIdAndDestinatarioId(Integer id, Integer destinatarioId);

    boolean existsByClaveEvento(String claveEvento);

    long countByLeidaFalse();

    @Modifying
    @Query(value = "INSERT IGNORE INTO notificaciones "
            + "(destinatario_id, solicitud_id, tipo_evento, leida, clave_evento, creado_en) "
            + "VALUES (:destinatarioId, :solicitudId, :tipoEvento, FALSE, :claveEvento, :creadoEn)",
            nativeQuery = true)
    int insertarSiNoExiste(@Param("destinatarioId") Integer destinatarioId,
                           @Param("solicitudId") Integer solicitudId,
                           @Param("tipoEvento") String tipoEvento,
                           @Param("claveEvento") String claveEvento,
                           @Param("creadoEn") LocalDateTime creadoEn);
}
