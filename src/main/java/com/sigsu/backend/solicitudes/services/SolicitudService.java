package com.sigsu.backend.solicitudes.services;

import com.sigsu.backend.asignaciones.entities.AsignacionEntity;
import com.sigsu.backend.asignaciones.entities.AsignacionEntity_;
import com.sigsu.backend.asignaciones.repositories.AsignacionRepository;
import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.auth.entities.UsuarioEntity_;
import com.sigsu.backend.auth.repositories.UsuarioRepository;
import com.sigsu.backend.calificaciones.entities.CalificacionEntity;
import com.sigsu.backend.calificaciones.services.CalificacionService;
import com.sigsu.backend.catalogos.entities.AreaEntity;
import com.sigsu.backend.catalogos.entities.CategoriaEntity;
import com.sigsu.backend.catalogos.entities.CategoriaEntity_;
import com.sigsu.backend.catalogos.entities.PrioridadEntity;
import com.sigsu.backend.catalogos.entities.PrioridadEntity_;
import com.sigsu.backend.catalogos.repositories.AreaRepository;
import com.sigsu.backend.catalogos.repositories.CategoriaRepository;
import com.sigsu.backend.catalogos.repositories.PrioridadRepository;
import com.sigsu.backend.common.exceptions.BusinessRuleException;
import com.sigsu.backend.common.exceptions.ForbiddenException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.common.exceptions.SolicitudDuplicadaException;
import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.notificaciones.services.NotificacionService;
import com.sigsu.backend.reaperturas.entities.EstadoReaperturaEnum;
import com.sigsu.backend.reaperturas.entities.ReaperturaEntity;
import com.sigsu.backend.reaperturas.entities.ReaperturaEntity_;
import com.sigsu.backend.reaperturas.services.ReaperturaService;
import com.sigsu.backend.sla.entities.PoliticaEntity;
import com.sigsu.backend.sla.services.SlaService;
import com.sigsu.backend.solicitudes.dtos.CambiarEstadoRequest;
import com.sigsu.backend.solicitudes.dtos.ClasificarSolicitudRequest;
import com.sigsu.backend.solicitudes.dtos.ConfirmarDuplicadoRequest;
import com.sigsu.backend.solicitudes.dtos.CrearSeguimientoRequest;
import com.sigsu.backend.solicitudes.dtos.CrearSolicitudRequest;
import com.sigsu.backend.solicitudes.dtos.HistorialEstadoResponse;
import com.sigsu.backend.solicitudes.dtos.SeguimientoResponse;
import com.sigsu.backend.solicitudes.dtos.SolicitudResponse;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.HistorialEstadoEntity;
import com.sigsu.backend.solicitudes.entities.SeguimientoEntity;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity_;
import com.sigsu.backend.solicitudes.entities.TipoCierreEnum;
import com.sigsu.backend.solicitudes.entities.TipoSeguimientoEnum;
import com.sigsu.backend.solicitudes.repositories.HistorialEstadoRepository;
import com.sigsu.backend.solicitudes.repositories.SeguimientoRepository;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import io.micrometer.observation.annotation.Observed;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SolicitudService {

    private static final String CODE_PREFIX = "SOL-";
    private static final String CODE_SEQUENCE_FORMAT = "%06d";
    private static final String SOLICITUD_NOT_FOUND = "Solicitud no encontrada";
    private static final String USUARIO_NOT_FOUND = "Usuario no encontrado";
    private static final String FORBIDDEN_SOLICITUD = "No tiene permiso para consultar esta solicitud";
    private static final String CATEGORIA_NOT_FOUND = "Categoría no encontrada";
    private static final String PRIORIDAD_NOT_FOUND = "Prioridad no encontrada";
    private static final String AREA_NOT_FOUND = "Área no encontrada";
    private static final String SOLUTION_REQUIRED = "Para marcar la solicitud como resuelta hay que registrar la solución";
    private static final String ASSIGNMENT_REQUIRED = "La solicitud necesita un técnico asignado para pasar a ese estado";
    private static final String ASSIGNED_TECHNICIAN_REQUIRED = "Solo el técnico asignado puede mover la solicitud";
    private static final String CLASSIFICATION_STATE = "Solo se puede clasificar una solicitud registrada o en evaluación";
    private static final String EXTENDED_DEADLINE = "La reclasificación no puede extender el plazo de resolución";
    private static final String PENDING_REOPENING = "Decida la reapertura pendiente antes de cerrar";
    private static final String DUPLICATE_CLOSE_WITHOUT_PRINCIPAL = "El cierre de una solicitud abierta exige una solicitud principal";
    private static final String DUPLICATE_TYPE_REQUIRED = "El cierre de una solicitud abierta exige el tipo de cierre DUPLICADA";
    private static final String RESOLVED_TYPE_REQUIRED = "Una solicitud resuelta se cierra con el tipo de cierre RESUELTA";
    private static final String DUPLICATE_REASON_REQUIRED = "El motivo de la duplicidad es obligatorio";
    private static final Sort CREATED_DESC = Sort.by(Sort.Direction.DESC, SolicitudEntity_.CREADO_EN);

    private final SolicitudRepository solicitudRepository;
    private final SeguimientoRepository seguimientoRepository;
    private final AsignacionRepository asignacionRepository;
    private final HistorialEstadoRepository historialEstadoRepository;
    private final CategoriaRepository categoriaRepository;
    private final PrioridadRepository prioridadRepository;
    private final AreaRepository areaRepository;
    private final UsuarioRepository usuarioRepository;
    private final SlaService slaService;
    private final DuplicadoService duplicadoService;
    private final NotificacionService notificacionService;
    private final ReaperturaService reaperturaService;
    private final CalificacionService calificacionService;

    public SolicitudService(SolicitudRepository solicitudRepository, SeguimientoRepository seguimientoRepository,
                            AsignacionRepository asignacionRepository,
                            HistorialEstadoRepository historialEstadoRepository,
                            CategoriaRepository categoriaRepository, PrioridadRepository prioridadRepository,
                            AreaRepository areaRepository, UsuarioRepository usuarioRepository, SlaService slaService,
                            DuplicadoService duplicadoService, NotificacionService notificacionService,
                            ReaperturaService reaperturaService, CalificacionService calificacionService) {
        this.solicitudRepository = solicitudRepository;
        this.seguimientoRepository = seguimientoRepository;
        this.asignacionRepository = asignacionRepository;
        this.historialEstadoRepository = historialEstadoRepository;
        this.categoriaRepository = categoriaRepository;
        this.prioridadRepository = prioridadRepository;
        this.areaRepository = areaRepository;
        this.usuarioRepository = usuarioRepository;
        this.slaService = slaService;
        this.duplicadoService = duplicadoService;
        this.notificacionService = notificacionService;
        this.reaperturaService = reaperturaService;
        this.calificacionService = calificacionService;
    }

    @Transactional
    @Observed(name = "sigsu.solicitudes.register", contextualName = "registrar-solicitud")
    public SolicitudResponse register(CrearSolicitudRequest request, UsuarioEntity user) {
        UsuarioEntity solicitante = usuarioRepository.findByIdForUpdate(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException(USUARIO_NOT_FOUND));

        Optional<SolicitudEntity> existente = duplicadoService.buscarCoincidencia(solicitante, request.getTitulo(),
                request.getUbicacion());
        if (existente.isPresent()) {
            SolicitudEntity duplicada = existente.get();
            throw new SolicitudDuplicadaException("Ya existe una solicitud activa con el mismo título y ubicación",
                    duplicada.getId(), duplicada.getCodigo());
        }

        PoliticaEntity politica = slaService.politicaActiva();
        int calendario = slaService.calendarioActivo();

        SolicitudEntity solicitud = new SolicitudEntity();
        solicitud.setCodigo(generateCode());
        solicitud.setSolicitante(solicitante);
        solicitud.setEstado(EstadoSolicitudEnum.REGISTRADA);
        solicitud.setTitulo(request.getTitulo());
        solicitud.setDescripcion(request.getDescripcion());
        solicitud.setUbicacion(request.getUbicacion());
        solicitud.setPolitica(politica);
        solicitud.setCalendarioVersion(calendario);

        solicitudRepository.save(solicitud);

        return toResponse(solicitud);
    }

    @Transactional
    @Observed(name = "sigsu.solicitudes.classify", contextualName = "clasificar-solicitud")
    public SolicitudResponse clasificar(Integer solicitudId, ClasificarSolicitudRequest request, UsuarioEntity user) {
        SolicitudEntity solicitud = findForUpdate(solicitudId);

        if (solicitud.getEstado() != EstadoSolicitudEnum.REGISTRADA
                && solicitud.getEstado() != EstadoSolicitudEnum.EN_EVALUACION) {
            throw new BusinessRuleException(CLASSIFICATION_STATE);
        }

        CategoriaEntity categoria = categoriaRepository.findByIdAndActivoTrue(request.getCategoriaId())
                .orElseThrow(() -> new ResourceNotFoundException(CATEGORIA_NOT_FOUND));
        PrioridadEntity prioridad = prioridadRepository.findByIdAndActivoTrue(request.getPrioridadId())
                .orElseThrow(() -> new ResourceNotFoundException(PRIORIDAD_NOT_FOUND));
        AreaEntity area = areaRepository.findByIdAndActivoTrue(request.getAreaId())
                .orElseThrow(() -> new ResourceNotFoundException(AREA_NOT_FOUND));

        boolean reclasificacion = solicitud.getPrioridad() != null;
        LocalDateTime limiteAnterior = reclasificacion ? slaService.limiteResolucion(solicitud) : null;

        solicitud.setCategoria(categoria);
        solicitud.setPrioridad(prioridad);
        solicitud.setArea(area);

        LocalDateTime limiteNuevo = slaService.limiteResolucion(solicitud);
        if (limiteAnterior != null && limiteNuevo.isAfter(limiteAnterior)) {
            throw new BusinessRuleException(EXTENDED_DEADLINE);
        }

        if (solicitud.getEstado() == EstadoSolicitudEnum.REGISTRADA) {
            solicitud.setEstado(EstadoSolicitudEnum.EN_EVALUACION);

            HistorialEstadoEntity historial = historial(solicitud, EstadoSolicitudEnum.REGISTRADA,
                    EstadoSolicitudEnum.EN_EVALUACION, user, "Clasificación inicial");
            notificacionService.notificarEstado(solicitud, EstadoSolicitudEnum.EN_EVALUACION,
                    String.valueOf(historial.getId()));
        }

        return toResponse(solicitud);
    }

    @Transactional
    @Observed(name = "sigsu.solicitudes.change-status", contextualName = "cambiar-estado-solicitud")
    public SolicitudResponse cambiarEstado(Integer solicitudId, CambiarEstadoRequest request, UsuarioEntity user) {
        SolicitudEntity solicitud = findForUpdate(solicitudId);
        EstadoSolicitudEnum origen = solicitud.getEstado();
        EstadoSolicitudEnum destino = request.getEstado();

        RolEnum requiredRole = requiredRole(origen, destino);
        if (requiredRole == null) {
            throw new BusinessRuleException("No se puede pasar de " + origen + " a " + destino);
        }
        if (user.getRol() != requiredRole) {
            throw new ForbiddenException("Su rol no puede mover la solicitud de " + origen + " a " + destino);
        }
        if (requiredRole == RolEnum.TECNICO && !esTecnicoAsignado(solicitudId, user.getId())) {
            throw new ForbiddenException(ASSIGNED_TECHNICIAN_REQUIRED);
        }
        if ((destino == EstadoSolicitudEnum.ASIGNADA || destino == EstadoSolicitudEnum.EN_ATENCION)
                && !asignacionRepository.existsBySolicitudIdAndFinalizadaEnIsNull(solicitudId)) {
            throw new BusinessRuleException(ASSIGNMENT_REQUIRED);
        }
        if (destino == EstadoSolicitudEnum.RESUELTA) {
            if (request.getSolucion() == null || request.getSolucion().isBlank()) {
                throw new BusinessRuleException(SOLUTION_REQUIRED);
            }
            solicitud.setSolucion(request.getSolucion());
            solicitud.setResueltaEn(Tiempo.ahoraUtc());
        }
        if (destino == EstadoSolicitudEnum.CERRADA) {
            if (reaperturaService.hayPendiente(solicitudId)) {
                throw new BusinessRuleException(PENDING_REOPENING);
            }
            if (origen != EstadoSolicitudEnum.RESUELTA) {
                return cerrarPorDuplicidad(solicitud, request, user);
            }
            if (request.getTipoCierre() == TipoCierreEnum.DUPLICADA) {
                throw new BusinessRuleException(RESOLVED_TYPE_REQUIRED);
            }
            solicitud.setTipoCierre(TipoCierreEnum.RESUELTA);
            solicitud.setCerradaEn(Tiempo.ahoraUtc());
        }

        if (origen == EstadoSolicitudEnum.RESUELTA && destino == EstadoSolicitudEnum.EN_ATENCION) {
            solicitud.setResueltaEn(null);
        }

        solicitud.setEstado(destino);
        HistorialEstadoEntity historial = historial(solicitud, origen, destino, user, request.getObservacion());
        notificacionService.notificarEstado(solicitud, destino, String.valueOf(historial.getId()));

        return toResponse(solicitud);
    }

    @Transactional
    public SolicitudResponse confirmarDuplicado(Integer solicitudId, ConfirmarDuplicadoRequest request,
                                                 UsuarioEntity supervisor) {
        SolicitudEntity duplicada = findForUpdate(solicitudId);
        SolicitudEntity principal = duplicadoService.validarPrincipal(duplicada, request.getSolicitudPrincipalId());
        duplicadoService.cerrarComoDuplicada(duplicada, principal, request.getMotivo(), supervisor);

        return toResponse(duplicada);
    }

    @Transactional(readOnly = true)
    public List<HistorialEstadoResponse> findHistorial(Integer solicitudId, UsuarioEntity user) {
        SolicitudEntity solicitud = solicitudRepository.findById(solicitudId)
                .orElseThrow(() -> new ResourceNotFoundException(SOLICITUD_NOT_FOUND));
        checkAccess(solicitud, user);

        List<HistorialEstadoResponse> eventos = new ArrayList<>();
        historialEstadoRepository.findBySolicitudIdOrderByCambiadoEnAsc(solicitudId).stream()
                .map(HistorialEstadoResponse::from)
                .forEach(eventos::add);
        asignacionRepository.findBySolicitudIdOrderByAsignadaEnAsc(solicitudId).stream()
                .map(HistorialEstadoResponse::fromAsignacion)
                .forEach(eventos::add);

        eventos.sort(Comparator.comparing(HistorialEstadoResponse::getCambiadoEn,
                Comparator.nullsLast(Comparator.naturalOrder())));

        return eventos;
    }

    @Transactional(readOnly = true)
    public List<SolicitudResponse> search(UsuarioEntity user, EstadoSolicitudEnum estado, String texto, LocalDate desde,
                                          LocalDate hasta, Integer categoriaId, Integer prioridadId,
                                          Integer responsableId, Boolean sinAsignar, Boolean reaperturaPendiente) {
        Specification<SolicitudEntity> specification = buildSpecification(user, estado, texto, desde, hasta,
                categoriaId, prioridadId, responsableId, sinAsignar, reaperturaPendiente);
        List<SolicitudEntity> solicitudes = solicitudRepository.findAll(specification, CREATED_DESC);
        List<Integer> ids = solicitudes.stream().map(SolicitudEntity::getId).toList();
        Map<Integer, AsignacionEntity> responsables = loadActiveAssignments(solicitudes);
        Map<Integer, CalificacionEntity> calificaciones = calificacionService.vigentes(ids);
        Map<Integer, Integer> reaperturas = reaperturaService.pendientes(ids);

        return solicitudes.stream()
                .map(solicitud -> toResponse(solicitud, responsables.get(solicitud.getId()),
                        calificaciones.get(solicitud.getId()), reaperturas.get(solicitud.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public SolicitudResponse findDetail(Integer solicitudId, UsuarioEntity user) {
        SolicitudEntity solicitud = solicitudRepository.findById(solicitudId)
                .orElseThrow(() -> new ResourceNotFoundException(SOLICITUD_NOT_FOUND));
        checkAccess(solicitud, user);

        return toResponse(solicitud);
    }

    @Transactional(readOnly = true)
    public SolicitudResponse findDetailByCodigo(String codigo, UsuarioEntity user) {
        SolicitudEntity solicitud = solicitudRepository.findByCodigo(codigo)
                .orElseThrow(() -> new ResourceNotFoundException(SOLICITUD_NOT_FOUND));
        checkAccess(solicitud, user);

        return toResponse(solicitud);
    }

    @Transactional
    public SeguimientoResponse addSeguimiento(Integer solicitudId, CrearSeguimientoRequest request, UsuarioEntity user) {
        SolicitudEntity solicitud = solicitudRepository.findById(solicitudId)
                .orElseThrow(() -> new ResourceNotFoundException(SOLICITUD_NOT_FOUND));
        checkAccess(solicitud, user);

        SeguimientoEntity seguimiento = new SeguimientoEntity();
        seguimiento.setSolicitud(solicitud);
        seguimiento.setAutor(user);
        seguimiento.setTipo(request.getTipo() == null ? TipoSeguimientoEnum.COMENTARIO : request.getTipo());
        seguimiento.setContenido(request.getContenido());

        return SeguimientoResponse.from(seguimientoRepository.save(seguimiento));
    }

    @Transactional(readOnly = true)
    public SolicitudEntity findVisible(Integer solicitudId, UsuarioEntity user) {
        SolicitudEntity solicitud = solicitudRepository.findById(solicitudId)
                .orElseThrow(() -> new ResourceNotFoundException(SOLICITUD_NOT_FOUND));
        checkAccess(solicitud, user);

        return solicitud;
    }

    @Transactional(readOnly = true)
    public List<SeguimientoResponse> findSeguimientos(Integer solicitudId, UsuarioEntity user) {
        findVisible(solicitudId, user);

        return seguimientoRepository.findBySolicitudIdOrderByCreadoEnAsc(solicitudId).stream()
                .map(SeguimientoResponse::from)
                .toList();
    }

    private SolicitudResponse cerrarPorDuplicidad(SolicitudEntity solicitud, CambiarEstadoRequest request,
                                                   UsuarioEntity supervisor) {
        if (request.getTipoCierre() != TipoCierreEnum.DUPLICADA) {
            throw new BusinessRuleException(DUPLICATE_TYPE_REQUIRED);
        }
        if (request.getSolicitudPrincipalId() == null) {
            throw new BusinessRuleException(DUPLICATE_CLOSE_WITHOUT_PRINCIPAL);
        }
        if (request.getObservacion() == null || request.getObservacion().isBlank()) {
            throw new BusinessRuleException(DUPLICATE_REASON_REQUIRED);
        }

        SolicitudEntity principal = duplicadoService.validarPrincipal(solicitud, request.getSolicitudPrincipalId());
        duplicadoService.cerrarComoDuplicada(solicitud, principal, request.getObservacion(), supervisor);

        return toResponse(solicitud);
    }

    private HistorialEstadoEntity historial(SolicitudEntity solicitud, EstadoSolicitudEnum origen,
                                            EstadoSolicitudEnum destino, UsuarioEntity actor, String observacion) {
        HistorialEstadoEntity historial = new HistorialEstadoEntity();
        historial.setSolicitud(solicitud);
        historial.setEstadoOrigen(origen);
        historial.setEstadoDestino(destino);
        historial.setActor(actor);
        historial.setCambiadoEn(Tiempo.ahoraUtc());
        historial.setObservacion(observacion);

        return historialEstadoRepository.save(historial);
    }

    private boolean esTecnicoAsignado(Integer solicitudId, Integer tecnicoId) {
        return asignacionRepository.existsBySolicitudIdAndTecnicoIdAndFinalizadaEnIsNull(solicitudId, tecnicoId);
    }

    private RolEnum requiredRole(EstadoSolicitudEnum origen, EstadoSolicitudEnum destino) {
        if (origen == EstadoSolicitudEnum.REGISTRADA && destino == EstadoSolicitudEnum.EN_EVALUACION) {
            return RolEnum.SUPERVISOR;
        }
        if (origen == EstadoSolicitudEnum.EN_EVALUACION && destino == EstadoSolicitudEnum.ASIGNADA) {
            return RolEnum.SUPERVISOR;
        }
        if (origen == EstadoSolicitudEnum.ASIGNADA && destino == EstadoSolicitudEnum.EN_ATENCION) {
            return RolEnum.TECNICO;
        }
        if (origen == EstadoSolicitudEnum.EN_ATENCION && destino == EstadoSolicitudEnum.RESUELTA) {
            return RolEnum.TECNICO;
        }
        if (origen == EstadoSolicitudEnum.RESUELTA && destino == EstadoSolicitudEnum.CERRADA) {
            return RolEnum.SUPERVISOR;
        }
        if (origen == EstadoSolicitudEnum.RESUELTA && destino == EstadoSolicitudEnum.EN_ATENCION) {
            return RolEnum.SUPERVISOR;
        }
        if (destino == EstadoSolicitudEnum.CERRADA) {
            return RolEnum.SUPERVISOR;
        }
        return null;
    }

    private SolicitudEntity findForUpdate(Integer solicitudId) {
        return solicitudRepository.findByIdForUpdate(solicitudId)
                .orElseThrow(() -> new ResourceNotFoundException(SOLICITUD_NOT_FOUND));
    }

    private SolicitudResponse toResponse(SolicitudEntity solicitud) {
        return toResponse(solicitud, activeAssignment(solicitud.getId()));
    }

    private SolicitudResponse toResponse(SolicitudEntity solicitud, AsignacionEntity asignacion) {
        return toResponse(solicitud, asignacion, calificacionService.vigente(solicitud.getId()),
                reaperturaService.pendienteId(solicitud.getId()));
    }

    private SolicitudResponse toResponse(SolicitudEntity solicitud, AsignacionEntity asignacion,
                                         CalificacionEntity calificacion, Integer reaperturaId) {
        LocalDateTime limiteRevision = slaService.limiteEstado(solicitud);
        LocalDateTime limiteResolucion = slaService.limiteResolucion(solicitud);

        return SolicitudResponse.from(
                solicitud,
                asignacion,
                limiteRevision,
                limiteResolucion,
                slaService.plazoIncumplido(solicitud, limiteRevision, limiteResolucion),
                calificacion,
                reaperturaId);
    }

    private AsignacionEntity activeAssignment(Integer solicitudId) {
        return asignacionRepository.findFirstBySolicitudIdAndFinalizadaEnIsNull(solicitudId).orElse(null);
    }

    private Map<Integer, AsignacionEntity> loadActiveAssignments(List<SolicitudEntity> solicitudes) {
        if (solicitudes.isEmpty()) {
            return Map.of();
        }

        List<Integer> ids = solicitudes.stream().map(SolicitudEntity::getId).toList();

        return asignacionRepository.findBySolicitudIdInAndFinalizadaEnIsNull(ids).stream()
                .collect(Collectors.toMap(asignacion -> asignacion.getSolicitud().getId(), Function.identity()));
    }

    private void checkAccess(SolicitudEntity solicitud, UsuarioEntity user) {
        if (!canView(solicitud, user)) {
            throw new ForbiddenException(FORBIDDEN_SOLICITUD);
        }
    }

    private boolean canView(SolicitudEntity solicitud, UsuarioEntity user) {
        return switch (user.getRol()) {
            case SOLICITANTE -> solicitud.getSolicitante().getId().equals(user.getId());
            case TECNICO -> asignacionRepository.existsBySolicitudIdAndTecnicoIdAndFinalizadaEnIsNull(
                    solicitud.getId(), user.getId());
            case SUPERVISOR, ADMINISTRADOR -> true;
        };
    }

    private Specification<SolicitudEntity> buildSpecification(UsuarioEntity user, EstadoSolicitudEnum estado, String texto,
                                                              LocalDate desde, LocalDate hasta, Integer categoriaId,
                                                              Integer prioridadId, Integer responsableId,
                                                              Boolean sinAsignar, Boolean reaperturaPendiente) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(buildScope(user, root, criteriaBuilder, query));

            if (estado != null) {
                predicates.add(criteriaBuilder.equal(root.get(SolicitudEntity_.estado), estado));
            }
            if (texto != null && !texto.isBlank()) {
                predicates.add(buildTextFilter(texto, root, criteriaBuilder));
            }
            if (desde != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get(SolicitudEntity_.creadoEn), desde.atStartOfDay()));
            }
            if (hasta != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get(SolicitudEntity_.creadoEn), hasta.atTime(LocalTime.MAX)));
            }
            if (categoriaId != null) {
                predicates.add(criteriaBuilder.equal(root.get(SolicitudEntity_.categoria).get(CategoriaEntity_.id), categoriaId));
            }
            if (prioridadId != null) {
                predicates.add(criteriaBuilder.equal(root.get(SolicitudEntity_.prioridad).get(PrioridadEntity_.id), prioridadId));
            }
            if (responsableId != null) {
                predicates.add(criteriaBuilder.exists(buildActiveAssignment(query, criteriaBuilder, root, responsableId)));
            }
            if (Boolean.TRUE.equals(sinAsignar)) {
                predicates.add(criteriaBuilder.not(criteriaBuilder.exists(
                        buildActiveAssignment(query, criteriaBuilder, root, null))));
            }
            if (Boolean.TRUE.equals(reaperturaPendiente)) {
                predicates.add(buildPendingReopening(query, criteriaBuilder, root));
            } else if (Boolean.FALSE.equals(reaperturaPendiente)) {
                predicates.add(criteriaBuilder.not(buildPendingReopening(query, criteriaBuilder, root)));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Predicate buildScope(UsuarioEntity user, Root<SolicitudEntity> root, CriteriaBuilder criteriaBuilder,
                                 CriteriaQuery<?> query) {
        return switch (user.getRol()) {
            case SOLICITANTE -> criteriaBuilder.equal(root.get(SolicitudEntity_.solicitante).get(UsuarioEntity_.id), user.getId());
            case TECNICO -> criteriaBuilder.exists(buildActiveAssignment(query, criteriaBuilder, root, user.getId()));
            case SUPERVISOR, ADMINISTRADOR -> criteriaBuilder.conjunction();
        };
    }

    private Subquery<Integer> buildActiveAssignment(CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder,
                                                    Root<SolicitudEntity> solicitudRoot, Integer tecnicoId) {
        Subquery<Integer> subquery = query.subquery(Integer.class);
        Root<AsignacionEntity> asignacion = subquery.from(AsignacionEntity.class);

        List<Predicate> predicates = new ArrayList<>();
        predicates.add(criteriaBuilder.equal(asignacion.get(AsignacionEntity_.solicitud).get(SolicitudEntity_.id), solicitudRoot.get(SolicitudEntity_.id)));
        predicates.add(criteriaBuilder.isNull(asignacion.get(AsignacionEntity_.finalizadaEn)));

        if (tecnicoId != null) {
            predicates.add(criteriaBuilder.equal(asignacion.get(AsignacionEntity_.tecnico).get(UsuarioEntity_.id), tecnicoId));
        }

        subquery.select(criteriaBuilder.literal(1));
        subquery.where(predicates.toArray(new Predicate[0]));

        return subquery;
    }

    private Predicate buildPendingReopening(CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder,
                                            Root<SolicitudEntity> solicitudRoot) {
        Subquery<Integer> subquery = query.subquery(Integer.class);
        Root<ReaperturaEntity> reapertura = subquery.from(ReaperturaEntity.class);

        subquery.select(criteriaBuilder.literal(1));
        subquery.where(
                criteriaBuilder.equal(
                        reapertura.get(ReaperturaEntity_.solicitud).get(SolicitudEntity_.id),
                        solicitudRoot.get(SolicitudEntity_.id)),
                criteriaBuilder.equal(reapertura.get(ReaperturaEntity_.estado), EstadoReaperturaEnum.PENDIENTE));

        return criteriaBuilder.exists(subquery);
    }

    private Predicate buildTextFilter(String texto, Root<SolicitudEntity> root, CriteriaBuilder criteriaBuilder) {
        String pattern = "%" + texto.trim().toLowerCase() + "%";

        return criteriaBuilder.or(
                criteriaBuilder.like(criteriaBuilder.lower(root.get(SolicitudEntity_.codigo)), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get(SolicitudEntity_.titulo)), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get(SolicitudEntity_.descripcion)), pattern));
    }

    private String generateCode() {
        String prefix = CODE_PREFIX + Tiempo.hoyLima().getYear() + "-";
        int nextSequence = solicitudRepository.findFirstByCodigoStartingWithOrderByCodigoDesc(prefix)
                .map(last -> parseSequence(last.getCodigo(), prefix) + 1)
                .orElse(1);

        return prefix + String.format(CODE_SEQUENCE_FORMAT, nextSequence);
    }

    private int parseSequence(String codigo, String prefix) {
        return Integer.parseInt(codigo.substring(prefix.length()));
    }
}
