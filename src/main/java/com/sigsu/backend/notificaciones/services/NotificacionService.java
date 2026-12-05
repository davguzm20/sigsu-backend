package com.sigsu.backend.notificaciones.services;

import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.auth.repositories.UsuarioRepository;
import com.sigsu.backend.common.exceptions.ForbiddenException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.notificaciones.dtos.NotificacionResponse;
import com.sigsu.backend.notificaciones.entities.NotificacionEntity;
import com.sigsu.backend.notificaciones.entities.TipoEventoEnum;
import com.sigsu.backend.notificaciones.repositories.NotificacionRepository;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificacionService {

    private static final Logger LOGGER = LoggerFactory.getLogger(NotificacionService.class);
    private static final String NOTIFICACION_NOT_FOUND = "Notificación no encontrada";
    private static final String FORBIDDEN_NOTIFICACION = "La notificación no pertenece al usuario autenticado";

    private final NotificacionRepository notificacionRepository;
    private final UsuarioRepository usuarioRepository;

    public NotificacionService(NotificacionRepository notificacionRepository, UsuarioRepository usuarioRepository) {
        this.notificacionRepository = notificacionRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<NotificacionResponse> listar(UsuarioEntity user) {
        return notificacionRepository.findByDestinatarioIdOrderByCreadoEnDesc(user.getId()).stream()
                .map(NotificacionResponse::from)
                .toList();
    }

    @Transactional
    public NotificacionResponse marcarLeida(Integer id, UsuarioEntity user) {
        NotificacionEntity notificacion = notificacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(NOTIFICACION_NOT_FOUND));

        if (!notificacion.getDestinatario().getId().equals(user.getId())) {
            throw new ForbiddenException(FORBIDDEN_NOTIFICACION);
        }

        notificacion.setLeida(true);

        return NotificacionResponse.from(notificacion);
    }

    @Transactional
    public void notificarEstado(SolicitudEntity solicitud, EstadoSolicitudEnum destino, String referencia) {
        TipoEventoEnum tipo = switch (destino) {
            case RESUELTA -> TipoEventoEnum.RESUELTA;
            case CERRADA -> TipoEventoEnum.CERRADA;
            default -> TipoEventoEnum.CAMBIO_ESTADO;
        };
        crear(solicitud, solicitud.getSolicitante(), tipo, referencia, destino);
    }

    @Transactional
    public void notificarDuplicado(SolicitudEntity solicitud, String referencia) {
        crear(solicitud, solicitud.getSolicitante(), TipoEventoEnum.DUPLICADA, referencia);
    }

    @Transactional
    public void notificarReaperturaSolicitada(SolicitudEntity solicitud, Integer reaperturaId) {
        for (UsuarioEntity supervisor : supervisoresActivos()) {
            crear(solicitud, supervisor, TipoEventoEnum.REAPERTURA, "solicitud-" + reaperturaId + "-"
                    + supervisor.getId());
        }
    }

    @Transactional
    public void notificarDecisionReapertura(SolicitudEntity solicitud, Integer reaperturaId) {
        crear(solicitud, solicitud.getSolicitante(), TipoEventoEnum.REAPERTURA, "decision-" + reaperturaId);
    }

    @Transactional
    public void notificarRevision(SolicitudEntity solicitud, Integer revisionId) {
        for (UsuarioEntity supervisor : supervisoresActivos()) {
            crear(solicitud, supervisor, TipoEventoEnum.REVISION, revisionId + "-" + supervisor.getId());
        }
    }

    @Transactional
    public void crearSiNoExiste(Integer solicitudId, Integer destinatarioId, TipoEventoEnum tipo, String referencia) {
        String clave = clave(tipo, solicitudId, referencia);
        try {
            notificacionRepository.insertarSiNoExiste(destinatarioId, solicitudId, tipo.name(), clave,
                    Tiempo.ahoraUtc());
        } catch (DataIntegrityViolationException ex) {
            LOGGER.debug("Alerta de vencimiento repetida para la solicitud {}", solicitudId);
        }
    }

    private void crear(SolicitudEntity solicitud, UsuarioEntity destinatario, TipoEventoEnum tipo, String referencia) {
        crear(solicitud, destinatario, tipo, referencia, null);
    }

    private void crear(SolicitudEntity solicitud, UsuarioEntity destinatario, TipoEventoEnum tipo, String referencia,
                       EstadoSolicitudEnum estado) {
        if (destinatario == null) {
            return;
        }

        String clave = clave(tipo, solicitud.getId(), referencia);
        if (notificacionRepository.existsByClaveEvento(clave)) {
            return;
        }

        NotificacionEntity notificacion = new NotificacionEntity();
        notificacion.setDestinatario(destinatario);
        notificacion.setSolicitud(solicitud);
        notificacion.setTipoEvento(tipo);
        notificacion.setEstado(estado);
        notificacion.setLeida(false);
        notificacion.setClaveEvento(clave);
        notificacionRepository.save(notificacion);
    }

    private String clave(TipoEventoEnum tipo, Integer solicitudId, String referencia) {
        return tipo.name() + ":" + solicitudId + ":" + referencia;
    }

    private List<UsuarioEntity> supervisoresActivos() {
        return usuarioRepository.findByRolAndActivoTrueOrderByNombresAsc(RolEnum.SUPERVISOR);
    }
}
