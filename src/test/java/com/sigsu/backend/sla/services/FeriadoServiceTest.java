package com.sigsu.backend.sla.services;

import com.sigsu.backend.common.exceptions.BusinessRuleException;
import com.sigsu.backend.common.exceptions.InvalidRequestException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.sla.dtos.FeriadoItemRequest;
import com.sigsu.backend.sla.dtos.FeriadoResponse;
import com.sigsu.backend.sla.dtos.FeriadoVersionRequest;
import com.sigsu.backend.sla.entities.FeriadoEntity;
import com.sigsu.backend.sla.repositories.FeriadoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeriadoServiceTest {

    @Mock
    private FeriadoRepository feriadoRepository;

    private FeriadoService feriadoService;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-06-26T21:00:00Z"), ZoneOffset.UTC);
        feriadoService = new FeriadoService(feriadoRepository, clock);
    }

    @Test
    @DisplayName("UT-FER-01 crea una versión nueva con la lista completa")
    void createsANewVersion() {
        when(feriadoRepository.findLastVersion()).thenReturn(Optional.of(1));
        when(feriadoRepository.save(any(FeriadoEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        FeriadoResponse response = feriadoService.crear(request(
                LocalDate.of(2026, 6, 29), LocalDate.of(2026, 7, 28)));

        assertThat(response.getVersion()).isEqualTo(2);
        assertThat(response.getFeriados()).hasSize(2);
    }

    @Test
    @DisplayName("UT-FER-02 eliminar crea una versión nueva sin la fecha")
    void deletesByCreatingANewVersion() {
        when(feriadoRepository.findActiveVersion(any())).thenReturn(Optional.of(1));
        when(feriadoRepository.findByVersionOrderByFechaAsc(1)).thenReturn(List.of(
                feriado(1, LocalDate.of(2026, 6, 29)),
                feriado(1, LocalDate.of(2026, 7, 28))));
        when(feriadoRepository.findLastVersion()).thenReturn(Optional.of(1));
        when(feriadoRepository.save(any(FeriadoEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        FeriadoResponse response = feriadoService.eliminar(LocalDate.of(2026, 6, 29));

        assertThat(response.getVersion()).isEqualTo(2);
        assertThat(response.getFeriados()).hasSize(1);
        assertThat(response.getFeriados().getFirst().getFecha()).isEqualTo(LocalDate.of(2026, 7, 28));
    }

    @Test
    @DisplayName("UT-FER-03 rechaza eliminar una fecha que no existe")
    void rejectsUnknownDate() {
        when(feriadoRepository.findActiveVersion(any())).thenReturn(Optional.of(1));
        when(feriadoRepository.findByVersionOrderByFechaAsc(1)).thenReturn(List.of(
                feriado(1, LocalDate.of(2026, 6, 29))));

        assertThatThrownBy(() -> feriadoService.eliminar(LocalDate.of(2026, 7, 28)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("El feriado no existe en el calendario vigente");
    }

    @Test
    @DisplayName("UT-FER-04 rechaza dejar el calendario vacío")
    void rejectsEmptyCalendar() {
        when(feriadoRepository.findActiveVersion(any())).thenReturn(Optional.of(1));
        when(feriadoRepository.findByVersionOrderByFechaAsc(1)).thenReturn(List.of(
                feriado(1, LocalDate.of(2026, 6, 29))));

        assertThatThrownBy(() -> feriadoService.eliminar(LocalDate.of(2026, 6, 29)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("El calendario debe conservar al menos un feriado");
    }

    @Test
    @DisplayName("UT-FER-05 rechaza fechas repetidas")
    void rejectsDuplicatedDates() {
        FeriadoVersionRequest request = request(LocalDate.of(2026, 6, 29), LocalDate.of(2026, 6, 29));

        assertThatThrownBy(() -> feriadoService.crear(request))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("El calendario tiene una fecha repetida");
    }

    @Test
    @DisplayName("UT-FER-06 el GET devuelve la versión activa")
    void returnsTheActiveVersion() {
        when(feriadoRepository.findActiveVersion(any())).thenReturn(Optional.of(2));
        when(feriadoRepository.findByVersionOrderByFechaAsc(2)).thenReturn(List.of(
                feriado(2, LocalDate.of(2026, 6, 29))));

        assertThat(feriadoService.consultar().getVersion()).isEqualTo(2);
    }

    private FeriadoVersionRequest request(LocalDate... fechas) {
        FeriadoVersionRequest request = new FeriadoVersionRequest();
        for (LocalDate fecha : fechas) {
            FeriadoItemRequest item = new FeriadoItemRequest();
            item.setFecha(fecha);
            item.setNombre("Feriado " + fecha);
            request.getFeriados().add(item);
        }
        return request;
    }

    private FeriadoEntity feriado(Integer version, LocalDate fecha) {
        FeriadoEntity feriado = new FeriadoEntity();
        feriado.setVersion(version);
        feriado.setVigenteDesde(LocalDateTime.of(2026, 1, 1, 5, 0));
        feriado.setFecha(fecha);
        feriado.setNombre("Feriado " + fecha);
        return feriado;
    }
}
