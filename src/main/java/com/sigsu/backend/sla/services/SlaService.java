package com.sigsu.backend.sla.services;

import com.sigsu.backend.catalogos.entities.CategoriaEntity;
import com.sigsu.backend.catalogos.entities.PrioridadEntity;
import com.sigsu.backend.catalogos.repositories.PrioridadRepository;
import com.sigsu.backend.common.exceptions.BusinessRuleException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.sla.entities.PoliticaEntity;
import com.sigsu.backend.sla.entities.PoliticaPlazoEntity;
import com.sigsu.backend.sla.repositories.FeriadoRepository;
import com.sigsu.backend.sla.repositories.PoliticaRepository;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.HistorialEstadoEntity;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.entities.TipoCierreEnum;
import com.sigsu.backend.solicitudes.repositories.HistorialEstadoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SlaService {

    private static final String NO_ACTIVE_POLICY = "No hay una política de plazos vigente";
    private static final String NO_ACTIVE_CALENDAR = "No hay un calendario de feriados vigente";
    private static final String NO_RULE = "La política no tiene un plazo para la prioridad y el estado indicados";
    private static final Set<EstadoSolicitudEnum> ESTADOS_RESOLUCION = EnumSet.of(
            EstadoSolicitudEnum.REGISTRADA,
            EstadoSolicitudEnum.EN_EVALUACION,
            EstadoSolicitudEnum.ASIGNADA,
            EstadoSolicitudEnum.EN_ATENCION);

    private final PoliticaRepository politicaRepository;
    private final FeriadoRepository feriadoRepository;
    private final PrioridadRepository prioridadRepository;
    private final HistorialEstadoRepository historialEstadoRepository;
    private final Clock clock;
    private final Map<Integer, Set<LocalDate>> feriadosCache = new ConcurrentHashMap<>();

    public SlaService(PoliticaRepository politicaRepository, FeriadoRepository feriadoRepository,
                      PrioridadRepository prioridadRepository, HistorialEstadoRepository historialEstadoRepository,
                      Clock clock) {
        this.politicaRepository = politicaRepository;
        this.feriadoRepository = feriadoRepository;
        this.prioridadRepository = prioridadRepository;
        this.historialEstadoRepository = historialEstadoRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PoliticaEntity politicaActiva() {
        return politicaRepository.findFirstByVigenteDesdeLessThanEqualOrderByVersionDesc(LocalDateTime.now(clock))
                .orElseThrow(() -> new ResourceNotFoundException(NO_ACTIVE_POLICY));
    }

    @Transactional(readOnly = true)
    public int calendarioActivo() {
        return feriadoRepository.findActiveVersion(LocalDateTime.now(clock))
                .orElseThrow(() -> new ResourceNotFoundException(NO_ACTIVE_CALENDAR));
    }

    @Transactional(readOnly = true)
    public Set<LocalDate> feriadosDe(Integer version) {
        if (version == null) {
            return Set.of();
        }

        return feriadosCache.computeIfAbsent(version, v -> feriadoRepository.findByVersionOrderByFechaAsc(v).stream()
                .map(feriado -> feriado.getFecha())
                .collect(java.util.stream.Collectors.toSet()));
    }

    public PrioridadEntity prioridadMedia() {
        return prioridadRepository.findByCodigo("MEDIA")
                .orElseThrow(() -> new ResourceNotFoundException("Prioridad MEDIA no encontrada"));
    }

    public int horasDe(PoliticaEntity politica, PrioridadEntity prioridad, CategoriaEntity categoria,
                       EstadoSolicitudEnum estado) {
        Integer horas = buscarHoras(politica, prioridad, categoria, estado);
        if (horas == null && categoria != null) {
            horas = buscarHoras(politica, prioridad, null, estado);
        }
        if (horas == null) {
            throw new BusinessRuleException(NO_RULE);
        }
        return horas;
    }

    public LocalDateTime sumarHorasHabiles(LocalDateTime desdeUtc, int horas, PoliticaEntity politica,
                                           Set<LocalDate> feriados) {
        if (horas <= 0) {
            return desdeUtc;
        }

        long restante = horas * 3600L;
        ZonedDateTime cursor = siguienteApertura(desdeUtc.atZone(Tiempo.UTC).withZoneSameInstant(Tiempo.LIMA), politica,
                feriados);

        while (restante > 0) {
            LocalTime hora = cursor.toLocalTime();
            LocalTime finTramo = hora.isBefore(politica.getFinManana()) ? politica.getFinManana() : politica.getFinTarde();
            ZonedDateTime fin = cursor.toLocalDate().atTime(finTramo).atZone(Tiempo.LIMA);
            long disponible = Duration.between(cursor, fin).getSeconds();

            if (restante <= disponible) {
                return cursor.plusSeconds(restante).withZoneSameInstant(Tiempo.UTC).toLocalDateTime();
            }

            restante -= disponible;
            cursor = siguienteApertura(fin, politica, feriados);
        }

        return cursor.withZoneSameInstant(Tiempo.UTC).toLocalDateTime();
    }

    public LocalDateTime inicioEstadoActual(SolicitudEntity solicitud) {
        if (solicitud.getEstado() == EstadoSolicitudEnum.CERRADA) {
            return null;
        }
        if (solicitud.getEstado() == EstadoSolicitudEnum.REGISTRADA) {
            return solicitud.getCreadoEn();
        }
        if (solicitud.getEstado() == EstadoSolicitudEnum.RESUELTA && solicitud.getResueltaEn() != null) {
            return solicitud.getResueltaEn();
        }

        return historialEstadoRepository
                .findFirstBySolicitudIdAndEstadoDestinoOrderByCambiadoEnDesc(solicitud.getId(), solicitud.getEstado())
                .map(HistorialEstadoEntity::getCambiadoEn)
                .orElse(solicitud.getCreadoEn());
    }

    public LocalDateTime limiteEstado(SolicitudEntity solicitud) {
        if (solicitud.getEstado() == EstadoSolicitudEnum.CERRADA) {
            return null;
        }

        LocalDateTime inicio = inicioEstadoActual(solicitud);
        if (inicio == null) {
            return null;
        }

        PoliticaEntity politica = solicitud.getPolitica();
        PrioridadEntity prioridad = prioridadDe(solicitud.getPrioridad());
        int horas = horasDe(politica, prioridad, solicitud.getCategoria(), solicitud.getEstado());

        return sumarHorasHabiles(inicio, horas, politica, feriadosDe(solicitud.getCalendarioVersion()));
    }

    public LocalDateTime limiteResolucion(SolicitudEntity solicitud) {
        if (solicitud.getEstado() == EstadoSolicitudEnum.CERRADA) {
            return null;
        }

        PoliticaEntity politica = solicitud.getPolitica();
        PrioridadEntity prioridad = prioridadDe(solicitud.getPrioridad());
        int total = ESTADOS_RESOLUCION.stream()
                .mapToInt(estado -> horasDe(politica, prioridad, solicitud.getCategoria(), estado))
                .sum();

        return sumarHorasHabiles(solicitud.getCreadoEn(), total, politica,
                feriadosDe(solicitud.getCalendarioVersion()));
    }

    public boolean vencida(SolicitudEntity solicitud) {
        if (solicitud.getEstado() == EstadoSolicitudEnum.CERRADA) {
            return false;
        }

        LocalDateTime ahora = LocalDateTime.now(clock);
        LocalDateTime estado = limiteEstado(solicitud);
        if (estado != null && ahora.isAfter(estado)) {
            return true;
        }
        if (solicitud.getEstado() != EstadoSolicitudEnum.RESUELTA) {
            LocalDateTime resolucion = limiteResolucion(solicitud);
            return resolucion != null && ahora.isAfter(resolucion);
        }

        return false;
    }

    public boolean plazoIncumplido(SolicitudEntity solicitud) {
        return plazoIncumplido(solicitud, limiteEstado(solicitud), limiteResolucion(solicitud));
    }

    public boolean plazoIncumplido(SolicitudEntity solicitud, LocalDateTime limiteRevision,
                                   LocalDateTime limiteResolucion) {
        if (solicitud.getEstado() != EstadoSolicitudEnum.CERRADA) {
            LocalDateTime ahora = LocalDateTime.now(clock);
            if (limiteRevision != null && ahora.isAfter(limiteRevision)) {
                return true;
            }
            if (solicitud.getEstado() != EstadoSolicitudEnum.RESUELTA
                    && limiteResolucion != null && ahora.isAfter(limiteResolucion)) {
                return true;
            }
            return false;
        }
        if (solicitud.getTipoCierre() != TipoCierreEnum.RESUELTA || solicitud.getResueltaEn() == null
                || solicitud.getCerradaEn() == null) {
            return false;
        }

        LocalDateTime limite = limiteRevision(solicitud, solicitud.getResueltaEn());
        return solicitud.getCerradaEn().isAfter(limite);
    }

    private LocalDateTime limiteRevision(SolicitudEntity solicitud, LocalDateTime inicio) {
        PoliticaEntity politica = solicitud.getPolitica();
        PrioridadEntity prioridad = prioridadDe(solicitud.getPrioridad());
        int horas = horasDe(politica, prioridad, solicitud.getCategoria(), EstadoSolicitudEnum.RESUELTA);

        return sumarHorasHabiles(inicio, horas, politica, feriadosDe(solicitud.getCalendarioVersion()));
    }

    public double horasHabilesEntre(LocalDateTime desdeUtc, LocalDateTime hastaUtc, PoliticaEntity politica,
                                    Set<LocalDate> feriados) {
        if (desdeUtc == null || hastaUtc == null || !hastaUtc.isAfter(desdeUtc)) {
            return 0;
        }

        ZonedDateTime desde = desdeUtc.atZone(Tiempo.UTC).withZoneSameInstant(Tiempo.LIMA);
        ZonedDateTime hasta = hastaUtc.atZone(Tiempo.UTC).withZoneSameInstant(Tiempo.LIMA);
        long segundos = 0;
        LocalDate dia = desde.toLocalDate();

        while (!dia.isAfter(hasta.toLocalDate())) {
            if (esHabil(dia, feriados)) {
                segundos += solape(desde, hasta, dia.atTime(politica.getInicioManana()).atZone(Tiempo.LIMA),
                        dia.atTime(politica.getFinManana()).atZone(Tiempo.LIMA));
                segundos += solape(desde, hasta, dia.atTime(politica.getInicioTarde()).atZone(Tiempo.LIMA),
                        dia.atTime(politica.getFinTarde()).atZone(Tiempo.LIMA));
            }
            dia = dia.plusDays(1);
        }

        return segundos / 3600.0;
    }

    public double horasHabilesTranscurridas(SolicitudEntity solicitud) {
        return horasHabilesEntre(solicitud.getCreadoEn(), solicitud.getResueltaEn(), solicitud.getPolitica(),
                feriadosDe(solicitud.getCalendarioVersion()));
    }

    private PrioridadEntity prioridadDe(PrioridadEntity prioridad) {
        return prioridad == null ? prioridadMedia() : prioridad;
    }

    private Integer buscarHoras(PoliticaEntity politica, PrioridadEntity prioridad, CategoriaEntity categoria,
                                EstadoSolicitudEnum estado) {
        Integer categoriaId = categoria == null ? null : categoria.getId();

        List<PoliticaPlazoEntity> plazos = politica.getPlazos();
        for (PoliticaPlazoEntity plazo : plazos) {
            Integer plazoCategoriaId = plazo.getCategoria() == null ? null : plazo.getCategoria().getId();
            if (plazo.getEstado() == estado
                    && plazo.getPrioridad().getId().equals(prioridad.getId())
                    && java.util.Objects.equals(plazoCategoriaId, categoriaId)) {
                return plazo.getHorasHabiles();
            }
        }

        return null;
    }

    private ZonedDateTime siguienteApertura(ZonedDateTime desde, PoliticaEntity politica, Set<LocalDate> feriados) {
        ZonedDateTime cursor = desde;

        while (true) {
            LocalDate dia = cursor.toLocalDate();
            LocalTime hora = cursor.toLocalTime();

            if (esHabil(dia, feriados)) {
                if (hora.isBefore(politica.getInicioManana())) {
                    return dia.atTime(politica.getInicioManana()).atZone(Tiempo.LIMA);
                }
                if (hora.isBefore(politica.getFinManana())) {
                    return cursor;
                }
                if (hora.isBefore(politica.getInicioTarde())) {
                    return dia.atTime(politica.getInicioTarde()).atZone(Tiempo.LIMA);
                }
                if (hora.isBefore(politica.getFinTarde())) {
                    return cursor;
                }
            }

            cursor = dia.plusDays(1).atStartOfDay(Tiempo.LIMA);
        }
    }

    private boolean esHabil(LocalDate dia, Set<LocalDate> feriados) {
        return dia.getDayOfWeek() != java.time.DayOfWeek.SATURDAY
                && dia.getDayOfWeek() != java.time.DayOfWeek.SUNDAY
                && !feriados.contains(dia);
    }

    private long solape(ZonedDateTime desde, ZonedDateTime hasta, ZonedDateTime inicio, ZonedDateTime fin) {
        ZonedDateTime inicioSolape = desde.isAfter(inicio) ? desde : inicio;
        ZonedDateTime finSolape = hasta.isBefore(fin) ? hasta : fin;

        return Math.max(0, Duration.between(inicioSolape, finSolape).getSeconds());
    }
}
