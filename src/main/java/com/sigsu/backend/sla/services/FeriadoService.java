package com.sigsu.backend.sla.services;

import com.sigsu.backend.common.exceptions.BusinessRuleException;
import com.sigsu.backend.common.exceptions.InvalidRequestException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.sla.dtos.FeriadoItemRequest;
import com.sigsu.backend.sla.dtos.FeriadoItemResponse;
import com.sigsu.backend.sla.dtos.FeriadoResponse;
import com.sigsu.backend.sla.dtos.FeriadoVersionRequest;
import com.sigsu.backend.sla.entities.FeriadoEntity;
import com.sigsu.backend.sla.repositories.FeriadoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class FeriadoService {

    private static final String EMPTY_CALENDAR = "El calendario debe conservar al menos un feriado";
    private static final String NO_ACTIVE_CALENDAR = "No hay un calendario de feriados vigente";
    private static final String DUPLICATED_DATE = "El calendario tiene una fecha repetida";
    private static final String HOLIDAY_NOT_FOUND = "El feriado no existe en el calendario vigente";

    private final FeriadoRepository feriadoRepository;
    private final Clock clock;

    public FeriadoService(FeriadoRepository feriadoRepository, Clock clock) {
        this.feriadoRepository = feriadoRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public int versionActiva() {
        return feriadoRepository.findActiveVersion(LocalDateTime.now(clock))
                .orElseThrow(() -> new ResourceNotFoundException(NO_ACTIVE_CALENDAR));
    }

    @Transactional(readOnly = true)
    public Set<LocalDate> fechas(Integer version) {
        return feriadoRepository.findByVersionOrderByFechaAsc(version).stream()
                .map(FeriadoEntity::getFecha)
                .collect(java.util.stream.Collectors.toSet());
    }

    @Transactional(readOnly = true)
    public FeriadoResponse consultar() {
        int version = versionActiva();
        List<FeriadoEntity> feriados = feriadoRepository.findByVersionOrderByFechaAsc(version);

        return toResponse(version, feriados);
    }

    @Transactional
    public FeriadoResponse crear(FeriadoVersionRequest request) {
        Set<LocalDate> fechas = new HashSet<>();
        for (FeriadoItemRequest item : request.getFeriados()) {
            if (item.getFecha() == null || item.getNombre() == null || item.getNombre().isBlank()) {
                throw new InvalidRequestException("Cada feriado necesita fecha y nombre");
            }
            if (!fechas.add(item.getFecha())) {
                throw new InvalidRequestException(DUPLICATED_DATE);
            }
        }

        int version = nextVersion();
        LocalDateTime vigenteDesde = LocalDateTime.now(clock).withNano(0);

        List<FeriadoEntity> guardados = request.getFeriados().stream()
                .map(item -> nuevoFeriado(version, vigenteDesde, item.getFecha(), item.getNombre()))
                .map(feriadoRepository::save)
                .toList();

        return toResponse(version, guardados);
    }

    @Transactional
    public FeriadoResponse eliminar(LocalDate fecha) {
        int version = versionActiva();
        List<FeriadoEntity> actuales = feriadoRepository.findByVersionOrderByFechaAsc(version);

        boolean existe = actuales.stream().anyMatch(feriado -> feriado.getFecha().equals(fecha));
        if (!existe) {
            throw new ResourceNotFoundException(HOLIDAY_NOT_FOUND);
        }
        if (actuales.size() == 1) {
            throw new BusinessRuleException(EMPTY_CALENDAR);
        }

        int nuevaVersion = nextVersion();
        LocalDateTime vigenteDesde = LocalDateTime.now(clock).withNano(0);

        List<FeriadoEntity> guardados = actuales.stream()
                .filter(feriado -> !feriado.getFecha().equals(fecha))
                .map(feriado -> nuevoFeriado(nuevaVersion, vigenteDesde, feriado.getFecha(), feriado.getNombre()))
                .map(feriadoRepository::save)
                .toList();

        return toResponse(nuevaVersion, guardados);
    }

    private int nextVersion() {
        return feriadoRepository.findLastVersion().map(version -> version + 1).orElse(1);
    }

    private FeriadoEntity nuevoFeriado(int version, LocalDateTime vigenteDesde, LocalDate fecha, String nombre) {
        FeriadoEntity feriado = new FeriadoEntity();
        feriado.setVersion(version);
        feriado.setVigenteDesde(vigenteDesde);
        feriado.setFecha(fecha);
        feriado.setNombre(nombre);
        return feriado;
    }

    private FeriadoResponse toResponse(int version, List<FeriadoEntity> feriados) {
        List<FeriadoEntity> ordenados = feriados.stream()
                .sorted(Comparator.comparing(FeriadoEntity::getFecha))
                .toList();
        List<FeriadoItemResponse> items = ordenados.stream()
                .map(feriado -> new FeriadoItemResponse(feriado.getFecha(), feriado.getNombre()))
                .toList();
        LocalDateTime vigenteDesde = ordenados.isEmpty() ? LocalDateTime.now(clock) : ordenados.getFirst().getVigenteDesde();
        LocalDateTime creadoEn = ordenados.isEmpty() ? LocalDateTime.now(clock) : ordenados.getFirst().getCreadoEn();

        return FeriadoResponse.from(version, Tiempo.aLima(vigenteDesde), Tiempo.aLima(creadoEn), items);
    }
}
