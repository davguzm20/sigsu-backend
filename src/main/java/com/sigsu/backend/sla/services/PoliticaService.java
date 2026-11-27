package com.sigsu.backend.sla.services;

import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.catalogos.entities.CategoriaEntity;
import com.sigsu.backend.catalogos.entities.PrioridadEntity;
import com.sigsu.backend.catalogos.repositories.CategoriaRepository;
import com.sigsu.backend.catalogos.repositories.PrioridadRepository;
import com.sigsu.backend.common.exceptions.InvalidRequestException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.sla.dtos.PoliticaPlazoRequest;
import com.sigsu.backend.sla.dtos.PoliticaPlazoResponse;
import com.sigsu.backend.sla.dtos.PoliticaRequest;
import com.sigsu.backend.sla.dtos.PoliticaResponse;
import com.sigsu.backend.sla.entities.PoliticaEntity;
import com.sigsu.backend.sla.entities.PoliticaPlazoEntity;
import com.sigsu.backend.sla.repositories.PoliticaRepository;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class PoliticaService {

    private static final String NO_ACTIVE_POLICY = "No hay una política de plazos vigente";
    private static final String PRIORIDAD_NOT_FOUND = "Prioridad no encontrada";
    private static final String CATEGORIA_NOT_FOUND = "Categoría no encontrada";
    private static final String INVALID_SCHEDULE = "El horario debe tener la mañana y la tarde con inicio anterior al fin";
    private static final String INCOMPLETE_POLICY = "La política debe incluir los cinco plazos de cada prioridad";
    private static final String DUPLICATED_RULE = "La política tiene un plazo repetido para la misma prioridad, categoría y estado";
    private static final Set<EstadoSolicitudEnum> ESTADOS_PLAZO = EnumSet.of(
            EstadoSolicitudEnum.REGISTRADA,
            EstadoSolicitudEnum.EN_EVALUACION,
            EstadoSolicitudEnum.ASIGNADA,
            EstadoSolicitudEnum.EN_ATENCION,
            EstadoSolicitudEnum.RESUELTA);

    private final PoliticaRepository politicaRepository;
    private final PrioridadRepository prioridadRepository;
    private final CategoriaRepository categoriaRepository;
    private final Clock clock;

    public PoliticaService(PoliticaRepository politicaRepository, PrioridadRepository prioridadRepository,
                           CategoriaRepository categoriaRepository, Clock clock) {
        this.politicaRepository = politicaRepository;
        this.prioridadRepository = prioridadRepository;
        this.categoriaRepository = categoriaRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PoliticaEntity politicaActiva() {
        return politicaRepository.findFirstByVigenteDesdeLessThanEqualOrderByVersionDesc(LocalDateTime.now(clock))
                .orElseThrow(() -> new ResourceNotFoundException(NO_ACTIVE_POLICY));
    }

    @Transactional(readOnly = true)
    public PoliticaResponse consultar() {
        return toResponse(politicaActiva());
    }

    @Transactional
    public PoliticaResponse crear(PoliticaRequest request, UsuarioEntity administrador) {
        validateSchedule(request.getInicioManana(), request.getFinManana(), request.getInicioTarde(),
                request.getFinTarde());
        validateCompleteness(request.getPlazos());

        int version = politicaRepository.findFirstByOrderByVersionDesc()
                .map(politica -> politica.getVersion() + 1)
                .orElse(1);

        PoliticaEntity politica = new PoliticaEntity();
        politica.setVersion(version);
        politica.setVigenteDesde(LocalDateTime.now(clock).withNano(0));
        politica.setInicioManana(request.getInicioManana());
        politica.setFinManana(request.getFinManana());
        politica.setInicioTarde(request.getInicioTarde());
        politica.setFinTarde(request.getFinTarde());
        politica.setAdministrador(administrador);

        Set<String> claves = new HashSet<>();
        for (PoliticaPlazoRequest plazoRequest : request.getPlazos()) {
            PrioridadEntity prioridad = prioridadRepository.findByIdAndActivoTrue(plazoRequest.getPrioridadId())
                    .orElseThrow(() -> new ResourceNotFoundException(PRIORIDAD_NOT_FOUND));
            CategoriaEntity categoria = null;
            if (plazoRequest.getCategoriaId() != null) {
                categoria = categoriaRepository.findByIdAndActivoTrue(plazoRequest.getCategoriaId())
                        .orElseThrow(() -> new ResourceNotFoundException(CATEGORIA_NOT_FOUND));
            }
            if (plazoRequest.getHorasHabiles() == null || plazoRequest.getHorasHabiles() <= 0) {
                throw new InvalidRequestException("Las horas hábiles deben ser mayores que cero");
            }

            String clave = prioridad.getId() + ":" + (categoria == null ? 0 : categoria.getId()) + ":"
                    + plazoRequest.getEstado();
            if (!claves.add(clave)) {
                throw new InvalidRequestException(DUPLICATED_RULE);
            }

            PoliticaPlazoEntity plazo = new PoliticaPlazoEntity();
            plazo.setPrioridad(prioridad);
            plazo.setCategoria(categoria);
            plazo.setEstado(plazoRequest.getEstado());
            plazo.setHorasHabiles(plazoRequest.getHorasHabiles());
            politica.agregarPlazo(plazo);
        }

        return toResponse(politicaRepository.save(politica));
    }

    private void validateSchedule(LocalTime inicioManana, LocalTime finManana, LocalTime inicioTarde,
                                  LocalTime finTarde) {
        if (inicioManana == null || finManana == null || inicioTarde == null || finTarde == null
                || !inicioManana.isBefore(finManana) || !inicioTarde.isBefore(finTarde)) {
            throw new InvalidRequestException(INVALID_SCHEDULE);
        }
    }

    private void validateCompleteness(List<PoliticaPlazoRequest> plazos) {
        Set<String> generales = new HashSet<>();

        for (PoliticaPlazoRequest plazo : plazos) {
            if (plazo.getCategoriaId() == null && plazo.getEstado() != null) {
                generales.add(plazo.getPrioridadId() + ":" + plazo.getEstado());
            }
        }

        for (PrioridadEntity prioridad : prioridadRepository.findByActivoTrueOrderByNivelAsc()) {
            for (EstadoSolicitudEnum estado : ESTADOS_PLAZO) {
                if (!generales.contains(prioridad.getId() + ":" + estado)) {
                    throw new InvalidRequestException(INCOMPLETE_POLICY);
                }
            }
        }
    }

    private PoliticaResponse toResponse(PoliticaEntity politica) {
        List<PoliticaPlazoResponse> plazos = politica.getPlazos().stream()
                .map(PoliticaPlazoResponse::from)
                .sorted((a, b) -> {
                    int prioridad = a.getPrioridadNombre().compareTo(b.getPrioridadNombre());
                    return prioridad != 0 ? prioridad : a.getEstado().compareTo(b.getEstado());
                })
                .toList();

        return PoliticaResponse.from(politica, plazos);
    }
}
