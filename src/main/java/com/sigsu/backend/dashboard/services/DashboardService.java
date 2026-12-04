package com.sigsu.backend.dashboard.services;

import com.sigsu.backend.asignaciones.entities.AsignacionEntity;
import com.sigsu.backend.asignaciones.repositories.AsignacionRepository;
import com.sigsu.backend.calificaciones.entities.CalificacionEntity;
import com.sigsu.backend.calificaciones.repositories.CalificacionRepository;
import com.sigsu.backend.catalogos.entities.CategoriaEntity_;
import com.sigsu.backend.catalogos.entities.PrioridadEntity_;
import com.sigsu.backend.dashboard.dtos.CalificacionResponsableResponse;
import com.sigsu.backend.dashboard.dtos.DashboardResponse;
import com.sigsu.backend.dashboard.dtos.IndicadorResponse;
import com.sigsu.backend.sla.services.SlaService;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity_;
import com.sigsu.backend.solicitudes.entities.TipoCierreEnum;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

@Service
public class DashboardService {

    private static final Set<EstadoSolicitudEnum> PENDIENTES = Set.of(
            EstadoSolicitudEnum.REGISTRADA,
            EstadoSolicitudEnum.EN_EVALUACION,
            EstadoSolicitudEnum.ASIGNADA,
            EstadoSolicitudEnum.EN_ATENCION);
    private static final Set<EstadoSolicitudEnum> ATENDIDAS = Set.of(
            EstadoSolicitudEnum.RESUELTA,
            EstadoSolicitudEnum.CERRADA);
    private static final Sort CREATED_DESC = Sort.by(Sort.Direction.DESC, SolicitudEntity_.CREADO_EN);

    private final SolicitudRepository solicitudRepository;
    private final AsignacionRepository asignacionRepository;
    private final CalificacionRepository calificacionRepository;
    private final SlaService slaService;

    public DashboardService(SolicitudRepository solicitudRepository, AsignacionRepository asignacionRepository,
                            CalificacionRepository calificacionRepository, SlaService slaService) {
        this.solicitudRepository = solicitudRepository;
        this.asignacionRepository = asignacionRepository;
        this.calificacionRepository = calificacionRepository;
        this.slaService = slaService;
    }

    @Transactional(readOnly = true)
    public DashboardResponse build(LocalDate desde, LocalDate hasta, Integer categoriaId, Integer prioridadId) {
        return build(desde, hasta, categoriaId, prioridadId, null, null);
    }

    @Transactional(readOnly = true)
    public DashboardResponse build(LocalDate desde, LocalDate hasta, Integer categoriaId, Integer prioridadId,
                                   EstadoSolicitudEnum estado, Integer responsableId) {
        List<SolicitudEntity> todas = solicitudRepository.findAll(
                buildSpecification(desde, hasta, categoriaId, prioridadId, estado), CREATED_DESC);

        if (responsableId != null) {
            Map<Integer, AsignacionEntity> activas = loadActiveAssignments(todas);
            todas = todas.stream()
                    .filter(solicitud -> {
                        AsignacionEntity asignacion = activas.get(solicitud.getId());
                        return asignacion != null && asignacion.getTecnico().getId().equals(responsableId);
                    })
                    .toList();
        }

        long duplicadas = todas.stream()
                .filter(solicitud -> solicitud.getTipoCierre() == TipoCierreEnum.DUPLICADA)
                .count();
        List<SolicitudEntity> solicitudes = todas.stream()
                .filter(solicitud -> solicitud.getTipoCierre() != TipoCierreEnum.DUPLICADA)
                .toList();

        Map<Integer, AsignacionEntity> responsables = loadActiveAssignments(solicitudes);
        Map<Integer, CalificacionEntity> calificaciones = loadCurrentRatings(solicitudes);

        long total = solicitudes.size();
        long pendientes = solicitudes.stream().filter(solicitud -> PENDIENTES.contains(solicitud.getEstado())).count();
        long atendidas = solicitudes.stream().filter(this::esAtendida).count();
        long vencidas = solicitudes.stream().filter(slaService::vencida).count();

        double porcentajeResuelto = total == 0 ? 0 : redondear(atendidas * 100.0 / total);
        double tiempoPromedio = redondear(solicitudes.stream()
                .filter(solicitud -> solicitud.getResueltaEn() != null)
                .mapToDouble(slaService::horasHabilesTranscurridas)
                .average()
                .orElse(0));

        List<CalificacionEntity> vigentes = calificaciones.values().stream().toList();
        Double calificacionPromedio = vigentes.isEmpty() ? null
                : redondear(vigentes.stream().mapToInt(calificacion -> calificacion.getNota().intValue()).average().orElse(0));
        long totalCalificaciones = vigentes.size();
        long totalAtendidas = atendidas;
        Double porcentajeParticipacion = totalAtendidas == 0 ? null
                : redondear(totalCalificaciones * 100.0 / totalAtendidas);

        return new DashboardResponse(
                total,
                pendientes,
                atendidas,
                vencidas,
                duplicadas,
                porcentajeResuelto,
                tiempoPromedio,
                calificacionPromedio,
                totalCalificaciones,
                agruparCalificaciones(solicitudes, responsables, calificaciones),
                totalAtendidas,
                totalCalificaciones,
                porcentajeParticipacion,
                agruparPorCategoria(solicitudes),
                agruparPorPrioridad(solicitudes),
                agruparPorResponsable(solicitudes, responsables));
    }

    private boolean esAtendida(SolicitudEntity solicitud) {
        if (solicitud.getEstado() == EstadoSolicitudEnum.RESUELTA) {
            return true;
        }
        return solicitud.getEstado() == EstadoSolicitudEnum.CERRADA
                && solicitud.getTipoCierre() == TipoCierreEnum.RESUELTA;
    }

    private double redondear(double valor) {
        return Math.round(valor * 10.0) / 10.0;
    }

    private List<CalificacionResponsableResponse> agruparCalificaciones(List<SolicitudEntity> solicitudes,
                                                                       Map<Integer, AsignacionEntity> responsables,
                                                                       Map<Integer, CalificacionEntity> calificaciones) {
        Map<Integer, String> nombres = new LinkedHashMap<>();
        Map<Integer, Integer> sumas = new HashMap<>();
        Map<Integer, Long> conteos = new HashMap<>();

        for (SolicitudEntity solicitud : solicitudes) {
            CalificacionEntity calificacion = calificaciones.get(solicitud.getId());
            AsignacionEntity asignacion = responsables.get(solicitud.getId());
            if (calificacion == null || asignacion == null) {
                continue;
            }

            Integer tecnicoId = asignacion.getTecnico().getId();
            nombres.put(tecnicoId, asignacion.getTecnico().getNombres() + " " + asignacion.getTecnico().getApellidos());
            sumas.merge(tecnicoId, calificacion.getNota().intValue(), Integer::sum);
            conteos.merge(tecnicoId, 1L, Long::sum);
        }

        return conteos.entrySet().stream()
                .sorted(Map.Entry.<Integer, Long>comparingByValue().reversed())
                .map(entry -> {
                    Integer id = entry.getKey();
                    long total = entry.getValue();
                    return new CalificacionResponsableResponse(id, nombres.get(id), total,
                            redondear(sumas.get(id) * 1.0 / total));
                })
                .toList();
    }

    private List<IndicadorResponse> agruparPorCategoria(List<SolicitudEntity> solicitudes) {
        return agrupar(solicitudes, solicitud -> solicitud.getCategoria() == null ? null
                : new IndicadorResponse(solicitud.getCategoria().getId(), solicitud.getCategoria().getNombre(), 0L));
    }

    private List<IndicadorResponse> agruparPorPrioridad(List<SolicitudEntity> solicitudes) {
        return agrupar(solicitudes, solicitud -> solicitud.getPrioridad() == null ? null
                : new IndicadorResponse(solicitud.getPrioridad().getId(), solicitud.getPrioridad().getNombre(), 0L));
    }

    private List<IndicadorResponse> agruparPorResponsable(List<SolicitudEntity> solicitudes,
                                                          Map<Integer, AsignacionEntity> responsables) {
        return agrupar(solicitudes, solicitud -> {
            AsignacionEntity asignacion = responsables.get(solicitud.getId());

            return asignacion == null ? null
                    : new IndicadorResponse(asignacion.getTecnico().getId(),
                            asignacion.getTecnico().getNombres() + " " + asignacion.getTecnico().getApellidos(), 0L);
        });
    }

    private List<IndicadorResponse> agrupar(List<SolicitudEntity> solicitudes,
                                            Function<SolicitudEntity, IndicadorResponse> clave) {
        Map<Integer, String> nombres = new HashMap<>();
        Map<Integer, Long> conteos = new HashMap<>();

        for (SolicitudEntity solicitud : solicitudes) {
            IndicadorResponse indicador = clave.apply(solicitud);
            if (indicador == null) {
                continue;
            }

            nombres.put(indicador.getId(), indicador.getNombre());
            conteos.merge(indicador.getId(), 1L, Long::sum);
        }

        return conteos.entrySet().stream()
                .sorted(Map.Entry.<Integer, Long>comparingByValue().reversed())
                .map(entry -> new IndicadorResponse(entry.getKey(), nombres.get(entry.getKey()), entry.getValue()))
                .toList();
    }

    private Map<Integer, AsignacionEntity> loadActiveAssignments(List<SolicitudEntity> solicitudes) {
        if (solicitudes.isEmpty()) {
            return Map.of();
        }

        List<Integer> ids = solicitudes.stream().map(SolicitudEntity::getId).toList();

        return asignacionRepository.findBySolicitudIdInAndFinalizadaEnIsNull(ids).stream()
                .collect(java.util.stream.Collectors.toMap(asignacion -> asignacion.getSolicitud().getId(),
                        Function.identity()));
    }

    private Map<Integer, CalificacionEntity> loadCurrentRatings(List<SolicitudEntity> solicitudes) {
        if (solicitudes.isEmpty()) {
            return Map.of();
        }

        List<Integer> ids = solicitudes.stream().map(SolicitudEntity::getId).toList();
        Map<Integer, CalificacionEntity> vigentes = new HashMap<>();

        for (CalificacionEntity calificacion : calificacionRepository
                .findBySolicitudIdInOrderByCreadoEnAscIdAsc(ids)) {
            vigentes.put(calificacion.getSolicitud().getId(), calificacion);
        }

        return vigentes;
    }

    private Specification<SolicitudEntity> buildSpecification(LocalDate desde, LocalDate hasta, Integer categoriaId,
                                                              Integer prioridadId, EstadoSolicitudEnum estado) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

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
            if (estado != null) {
                predicates.add(criteriaBuilder.equal(root.get(SolicitudEntity_.estado), estado));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
