package com.sigsu.backend.sla.services;

import com.sigsu.backend.catalogos.entities.CategoriaEntity;
import com.sigsu.backend.catalogos.entities.PrioridadEntity;
import com.sigsu.backend.catalogos.repositories.PrioridadRepository;
import com.sigsu.backend.common.exceptions.BusinessRuleException;
import com.sigsu.backend.sla.entities.PoliticaEntity;
import com.sigsu.backend.sla.entities.PoliticaPlazoEntity;
import com.sigsu.backend.sla.repositories.FeriadoRepository;
import com.sigsu.backend.sla.repositories.PoliticaRepository;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.HistorialEstadoEntity;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.entities.TipoCierreEnum;
import com.sigsu.backend.solicitudes.repositories.HistorialEstadoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SlaServiceTest {

    private static final LocalDate JUEVES_SANTO = LocalDate.of(2026, 4, 2);

    @Mock
    private PoliticaRepository politicaRepository;

    @Mock
    private FeriadoRepository feriadoRepository;

    @Mock
    private PrioridadRepository prioridadRepository;

    @Mock
    private HistorialEstadoRepository historialEstadoRepository;

    private SlaService slaService;
    private PoliticaEntity politica;
    private PrioridadEntity baja;
    private PrioridadEntity media;
    private PrioridadEntity alta;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-06-26T21:00:00Z"), ZoneOffset.UTC);
        slaService = new SlaService(politicaRepository, feriadoRepository, prioridadRepository,
                historialEstadoRepository, clock);

        baja = prioridad(1, "BAJA", "Baja", 1);
        media = prioridad(2, "MEDIA", "Media", 2);
        alta = prioridad(3, "ALTA", "Alta", 3);
        politica = politica();
    }

    @Test
    @DisplayName("UT-SLA-01 el caso de HU-30 vence el martes a las 11:00 con el lunes feriado")
    void appliesTheHolidayCaseOfHu30() {
        LocalDateTime viernes16 = LocalDateTime.of(2026, 6, 26, 21, 0);

        LocalDateTime vence = slaService.sumarHorasHabiles(viernes16, 4, politica, Set.of(LocalDate.of(2026, 6, 29)));

        assertThat(vence).isEqualTo(LocalDateTime.of(2026, 6, 30, 16, 0));
    }

    @Test
    @DisplayName("UT-SLA-02 sin feriado el mismo caso vence el lunes a las 11:00")
    void appliesTheSameCaseWithoutHoliday() {
        LocalDateTime viernes16 = LocalDateTime.of(2026, 6, 26, 21, 0);

        LocalDateTime vence = slaService.sumarHorasHabiles(viernes16, 4, politica, Set.of());

        assertThat(vence).isEqualTo(LocalDateTime.of(2026, 6, 29, 16, 0));
    }

    @Test
    @DisplayName("UT-SLA-03 fuera de horario el cómputo continúa en la siguiente apertura")
    void continuesAtTheNextOpening() {
        LocalDateTime sabado = LocalDateTime.of(2026, 6, 27, 15, 0);

        LocalDateTime vence = slaService.sumarHorasHabiles(sabado, 1, politica, Set.of());

        assertThat(vence).isEqualTo(LocalDateTime.of(2026, 6, 29, 14, 0));
    }

    @Test
    @DisplayName("UT-SLA-04 la pausa del mediodía no consume horas hábiles")
    void skipsTheLunchBreak() {
        LocalDateTime manana = LocalDateTime.of(2026, 6, 22, 14, 0);

        LocalDateTime vence = slaService.sumarHorasHabiles(manana, 4, politica, Set.of());

        assertThat(vence).isEqualTo(LocalDateTime.of(2026, 6, 22, 19, 0));
    }

    @Test
    @DisplayName("UT-SLA-05 el límite de resolución de MEDIA suma los cuatro tramos")
    void sumsTheResolutionDeadline() {
        when(prioridadRepository.findByCodigo("MEDIA")).thenReturn(Optional.of(media));
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.REGISTRADA, null, LocalDateTime.of(2026, 6, 22, 14, 0));

        LocalDateTime limite = slaService.limiteResolucion(solicitud);

        assertThat(slaService.horasDe(politica, media, null, EstadoSolicitudEnum.REGISTRADA)
                + slaService.horasDe(politica, media, null, EstadoSolicitudEnum.EN_EVALUACION)
                + slaService.horasDe(politica, media, null, EstadoSolicitudEnum.ASIGNADA)
                + slaService.horasDe(politica, media, null, EstadoSolicitudEnum.EN_ATENCION)).isEqualTo(40);
        assertThat(limite).isEqualTo(LocalDateTime.of(2026, 6, 29, 14, 0));
    }

    @Test
    @DisplayName("UT-SLA-06 usa la regla de la categoría cuando existe")
    void usesTheCategoryRule() {
        CategoriaEntity categoria = new CategoriaEntity();
        ReflectionTestUtils.setField(categoria, "id", 9);
        categoria.setNombre("Redes");
        PoliticaPlazoEntity especifico = new PoliticaPlazoEntity();
        especifico.setPolitica(politica);
        especifico.setPrioridad(alta);
        especifico.setCategoria(categoria);
        especifico.setEstado(EstadoSolicitudEnum.REGISTRADA);
        especifico.setHorasHabiles(1);
        politica.agregarPlazo(especifico);

        int horas = slaService.horasDe(politica, alta, categoria, EstadoSolicitudEnum.REGISTRADA);

        assertThat(horas).isEqualTo(1);
    }

    @Test
    @DisplayName("UT-SLA-07 la revisión de Resuelta usa 24 horas hábiles")
    void usesTwentyFourHoursForTheReview() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.RESUELTA, alta, LocalDateTime.of(2026, 6, 22, 14, 0));
        solicitud.setResueltaEn(LocalDateTime.of(2026, 6, 22, 14, 0));

        LocalDateTime limite = slaService.limiteEstado(solicitud);

        assertThat(slaService.horasDe(politica, alta, null, EstadoSolicitudEnum.RESUELTA)).isEqualTo(24);
        assertThat(limite).isEqualTo(LocalDateTime.of(2026, 6, 25, 14, 0));
    }

    @Test
    @DisplayName("UT-SLA-08 calcula las horas hábiles transcurridas entre dos instantes")
    void calculatesElapsedBusinessHours() {
        double horas = slaService.horasHabilesEntre(
                LocalDateTime.of(2026, 6, 22, 14, 0),
                LocalDateTime.of(2026, 6, 22, 20, 0),
                politica, Set.of());

        assertThat(horas).isEqualTo(5.0);
    }

    @Test
    @DisplayName("UT-SLA-09 marca vencida una solicitud abierta que supera su límite")
    void detectsOverdueRequests() {
        when(prioridadRepository.findByCodigo("MEDIA")).thenReturn(Optional.of(media));
        SolicitudEntity vencida = solicitud(EstadoSolicitudEnum.REGISTRADA, null, LocalDateTime.of(2026, 6, 22, 14, 0));
        SolicitudEntity vigente = solicitud(EstadoSolicitudEnum.REGISTRADA, null, LocalDateTime.of(2026, 6, 26, 21, 0));

        assertThat(slaService.vencida(vencida)).isTrue();
        assertThat(slaService.vencida(vigente)).isFalse();
    }

    @Test
    @DisplayName("UT-SLA-10 rechaza una prioridad sin regla en la política")
    void rejectsPriorityWithoutRule() {
        PoliticaEntity incompleta = politica();
        incompleta.getPlazos().removeIf(plazo -> plazo.getEstado() == EstadoSolicitudEnum.RESUELTA
                && plazo.getPrioridad().getId().equals(alta.getId()));

        assertThatThrownBy(() -> slaService.horasDe(incompleta, alta, null, EstadoSolicitudEnum.RESUELTA))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La política no tiene un plazo para la prioridad y el estado indicados");
    }

    @Test
    @DisplayName("UT-REA-12 la decisión en el límite de revisión todavía es válida")
    void keepsTheReopeningWindowValidAtTheBoundary() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.RESUELTA, alta,
                LocalDateTime.of(2026, 6, 22, 14, 0));
        solicitud.setResueltaEn(LocalDateTime.of(2026, 6, 22, 14, 0));
        LocalDateTime limite = LocalDateTime.of(2026, 6, 25, 14, 0);

        SlaService enElLimite = new SlaService(politicaRepository, feriadoRepository, prioridadRepository,
                historialEstadoRepository, Clock.fixed(limite.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
        SlaService unSegundoDespues = new SlaService(politicaRepository, feriadoRepository, prioridadRepository,
                historialEstadoRepository, Clock.fixed(limite.plusSeconds(1).toInstant(ZoneOffset.UTC),
                        ZoneOffset.UTC));

        assertThat(enElLimite.vencida(solicitud)).isFalse();
        assertThat(unSegundoDespues.vencida(solicitud)).isTrue();
    }

    @Test
    @DisplayName("UT-SOL-18 marca plazo incumplido en una solicitud abierta vencida")
    void marksAnOverdueOpenRequest() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.REGISTRADA, alta,
                LocalDateTime.of(2026, 6, 22, 14, 0));

        assertThat(slaService.plazoIncumplido(solicitud)).isTrue();
    }

    @Test
    @DisplayName("UT-SOL-19 no marca plazo incumplido antes del vencimiento")
    void doesNotMarkAnOpenRequestBeforeTheDeadline() {
        SolicitudEntity solicitud = solicitud(EstadoSolicitudEnum.REGISTRADA, alta,
                LocalDateTime.of(2026, 6, 26, 21, 0));

        assertThat(slaService.plazoIncumplido(solicitud)).isFalse();
    }

    @Test
    @DisplayName("UT-SOL-20 conserva el incumplimiento al cerrar y lo ignora en una duplicada")
    void keepsTheHistoricalOverdueFlag() {
        SolicitudEntity cerradaTarde = solicitud(EstadoSolicitudEnum.CERRADA, alta,
                LocalDateTime.of(2026, 6, 22, 14, 0));
        cerradaTarde.setTipoCierre(TipoCierreEnum.RESUELTA);
        cerradaTarde.setResueltaEn(LocalDateTime.of(2026, 6, 22, 14, 0));
        cerradaTarde.setCerradaEn(LocalDateTime.of(2026, 6, 25, 15, 0));

        SolicitudEntity cerradaATiempo = solicitud(EstadoSolicitudEnum.CERRADA, alta,
                LocalDateTime.of(2026, 6, 22, 14, 0));
        cerradaATiempo.setTipoCierre(TipoCierreEnum.RESUELTA);
        cerradaATiempo.setResueltaEn(LocalDateTime.of(2026, 6, 22, 14, 0));
        cerradaATiempo.setCerradaEn(LocalDateTime.of(2026, 6, 25, 13, 0));

        SolicitudEntity duplicada = solicitud(EstadoSolicitudEnum.CERRADA, alta,
                LocalDateTime.of(2026, 6, 22, 14, 0));
        duplicada.setTipoCierre(TipoCierreEnum.DUPLICADA);
        duplicada.setResueltaEn(LocalDateTime.of(2026, 6, 22, 14, 0));
        duplicada.setCerradaEn(LocalDateTime.of(2026, 6, 25, 15, 0));

        assertThat(slaService.plazoIncumplido(cerradaTarde)).isTrue();
        assertThat(slaService.plazoIncumplido(cerradaATiempo)).isFalse();
        assertThat(slaService.plazoIncumplido(duplicada)).isFalse();
    }

    private PoliticaEntity politica() {
        PoliticaEntity politica = new PoliticaEntity();
        politica.setInicioManana(LocalTime.of(8, 0));
        politica.setFinManana(LocalTime.of(12, 0));
        politica.setInicioTarde(LocalTime.of(13, 0));
        politica.setFinTarde(LocalTime.of(17, 0));

        int[][] matriz = {
                {2, 4, 2, 8, 24},
                {4, 8, 4, 24, 24},
                {8, 16, 8, 40, 24}
        };
        PrioridadEntity[] prioridades = {alta, media, baja};
        EstadoSolicitudEnum[] estados = {
                EstadoSolicitudEnum.REGISTRADA,
                EstadoSolicitudEnum.EN_EVALUACION,
                EstadoSolicitudEnum.ASIGNADA,
                EstadoSolicitudEnum.EN_ATENCION,
                EstadoSolicitudEnum.RESUELTA
        };

        for (int i = 0; i < prioridades.length; i++) {
            for (int j = 0; j < estados.length; j++) {
                PoliticaPlazoEntity plazo = new PoliticaPlazoEntity();
                plazo.setPolitica(politica);
                plazo.setPrioridad(prioridades[i]);
                plazo.setEstado(estados[j]);
                plazo.setHorasHabiles(matriz[i][j]);
                politica.agregarPlazo(plazo);
            }
        }

        return politica;
    }

    private PrioridadEntity prioridad(Integer id, String codigo, String nombre, int nivel) {
        PrioridadEntity prioridad = new PrioridadEntity();
        ReflectionTestUtils.setField(prioridad, "id", id);
        prioridad.setCodigo(codigo);
        prioridad.setNombre(nombre);
        prioridad.setNivel((byte) nivel);
        return prioridad;
    }

    private SolicitudEntity solicitud(EstadoSolicitudEnum estado, PrioridadEntity prioridad, LocalDateTime creadoEn) {
        SolicitudEntity solicitud = new SolicitudEntity();
        ReflectionTestUtils.setField(solicitud, "id", 1);
        ReflectionTestUtils.setField(solicitud, "creadoEn", creadoEn);
        solicitud.setCodigo("SOL-2026-000001");
        solicitud.setTitulo("Solicitud");
        solicitud.setDescripcion("Descripción");
        solicitud.setUbicacion("Laboratorio");
        solicitud.setEstado(estado);
        solicitud.setPrioridad(prioridad);
        solicitud.setPolitica(politica);
        solicitud.setCalendarioVersion(1);
        return solicitud;
    }
}
