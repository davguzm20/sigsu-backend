package com.sigsu.backend.solicitudes.services;

import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.common.exceptions.BusinessRuleException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.notificaciones.services.NotificacionService;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.HistorialEstadoEntity;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.entities.TipoCierreEnum;
import com.sigsu.backend.solicitudes.repositories.HistorialEstadoRepository;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
public class DuplicadoService {

    private static final Set<EstadoSolicitudEnum> ESTADOS_ACTIVOS = EnumSet.of(
            EstadoSolicitudEnum.REGISTRADA,
            EstadoSolicitudEnum.EN_EVALUACION,
            EstadoSolicitudEnum.ASIGNADA,
            EstadoSolicitudEnum.EN_ATENCION);
    private static final String PRINCIPAL_NOT_FOUND = "Solicitud principal no encontrada";
    private static final String SELF_REFERENCE = "La solicitud no puede ser su propia principal";
    private static final String DIFFERENT_OWNER = "La solicitud principal debe pertenecer al mismo solicitante";
    private static final String PRINCIPAL_DUPLICATED = "La solicitud principal no puede ser una solicitud duplicada";
    private static final String DIFFERENT_CATEGORY = "La solicitud principal debe tener la misma categoría";
    private static final String CYCLE = "El vínculo entre solicitudes genera un ciclo";
    private static final String ALREADY_DUPLICATED = "La solicitud ya está cerrada por duplicidad";
    private static final String CLOSED = "La solicitud ya está cerrada";
    private static final String MOTIVE_REQUIRED = "El motivo de la duplicidad es obligatorio";

    private final SolicitudRepository solicitudRepository;
    private final HistorialEstadoRepository historialEstadoRepository;
    private final NotificacionService notificacionService;

    public DuplicadoService(SolicitudRepository solicitudRepository,
                            HistorialEstadoRepository historialEstadoRepository,
                            NotificacionService notificacionService) {
        this.solicitudRepository = solicitudRepository;
        this.historialEstadoRepository = historialEstadoRepository;
        this.notificacionService = notificacionService;
    }

    public String normalizar(String texto) {
        if (texto == null) {
            return "";
        }

        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");

        return sinTildes.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    public Optional<SolicitudEntity> buscarCoincidencia(UsuarioEntity solicitante, String titulo, String ubicacion) {
        String tituloNormalizado = normalizar(titulo);
        String ubicacionNormalizada = normalizar(ubicacion);

        return solicitudRepository.findBySolicitanteIdAndEstadoIn(solicitante.getId(), ESTADOS_ACTIVOS).stream()
                .filter(solicitud -> normalizar(solicitud.getTitulo()).equals(tituloNormalizado)
                        && normalizar(solicitud.getUbicacion()).equals(ubicacionNormalizada))
                .findFirst();
    }

    public SolicitudEntity validarPrincipal(SolicitudEntity duplicada, Integer principalId) {
        if (duplicada.getTipoCierre() == TipoCierreEnum.DUPLICADA) {
            throw new BusinessRuleException(ALREADY_DUPLICATED);
        }
        if (duplicada.getEstado() == EstadoSolicitudEnum.CERRADA) {
            throw new BusinessRuleException(CLOSED);
        }
        if (principalId == null) {
            throw new BusinessRuleException(PRINCIPAL_NOT_FOUND);
        }
        if (principalId.equals(duplicada.getId())) {
            throw new BusinessRuleException(SELF_REFERENCE);
        }

        SolicitudEntity principal = solicitudRepository.findById(principalId)
                .orElseThrow(() -> new ResourceNotFoundException(PRINCIPAL_NOT_FOUND));

        if (!principal.getSolicitante().getId().equals(duplicada.getSolicitante().getId())) {
            throw new BusinessRuleException(DIFFERENT_OWNER);
        }
        if (principal.getTipoCierre() == TipoCierreEnum.DUPLICADA) {
            throw new BusinessRuleException(PRINCIPAL_DUPLICATED);
        }
        if (principal.getCategoria() != null && duplicada.getCategoria() != null
                && !principal.getCategoria().getId().equals(duplicada.getCategoria().getId())) {
            throw new BusinessRuleException(DIFFERENT_CATEGORY);
        }

        SolicitudEntity cursor = principal;
        while (cursor != null) {
            if (cursor.getId().equals(duplicada.getId())) {
                throw new BusinessRuleException(CYCLE);
            }
            cursor = cursor.getSolicitudPrincipal();
        }

        return principal;
    }

    public void cerrarComoDuplicada(SolicitudEntity duplicada, SolicitudEntity principal, String motivo,
                                    UsuarioEntity supervisor) {
        if (motivo == null || motivo.isBlank()) {
            throw new BusinessRuleException(MOTIVE_REQUIRED);
        }

        EstadoSolicitudEnum origen = duplicada.getEstado();
        duplicada.setEstado(EstadoSolicitudEnum.CERRADA);
        duplicada.setTipoCierre(TipoCierreEnum.DUPLICADA);
        duplicada.setSolicitudPrincipal(principal);
        duplicada.setCerradaEn(Tiempo.ahoraUtc());

        HistorialEstadoEntity historial = new HistorialEstadoEntity();
        historial.setSolicitud(duplicada);
        historial.setEstadoOrigen(origen);
        historial.setEstadoDestino(EstadoSolicitudEnum.CERRADA);
        historial.setActor(supervisor);
        historial.setCambiadoEn(Tiempo.ahoraUtc());
        historial.setObservacion(motivo);
        historialEstadoRepository.save(historial);

        notificacionService.notificarDuplicado(duplicada, String.valueOf(historial.getId()));
    }
}
