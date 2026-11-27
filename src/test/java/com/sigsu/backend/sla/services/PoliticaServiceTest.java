package com.sigsu.backend.sla.services;

import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.catalogos.entities.PrioridadEntity;
import com.sigsu.backend.catalogos.repositories.CategoriaRepository;
import com.sigsu.backend.catalogos.repositories.PrioridadRepository;
import com.sigsu.backend.common.exceptions.InvalidRequestException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.sla.dtos.PoliticaPlazoRequest;
import com.sigsu.backend.sla.dtos.PoliticaRequest;
import com.sigsu.backend.sla.dtos.PoliticaResponse;
import com.sigsu.backend.sla.entities.PoliticaEntity;
import com.sigsu.backend.sla.repositories.PoliticaRepository;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PoliticaServiceTest {

    @Mock
    private PoliticaRepository politicaRepository;

    @Mock
    private PrioridadRepository prioridadRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    private PoliticaService politicaService;
    private PrioridadEntity baja;
    private PrioridadEntity media;
    private PrioridadEntity alta;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-06-26T21:00:00Z"), ZoneOffset.UTC);
        politicaService = new PoliticaService(politicaRepository, prioridadRepository, categoriaRepository, clock);
        baja = prioridad(1, "BAJA", "Baja", 1);
        media = prioridad(2, "MEDIA", "Media", 2);
        alta = prioridad(3, "ALTA", "Alta", 3);
    }

    @Test
    @DisplayName("UT-POL-01 crea la versión siguiente con el administrador autenticado")
    void createsTheNextVersion() {
        PoliticaEntity anterior = new PoliticaEntity();
        anterior.setVersion(1);
        when(prioridadRepository.findByActivoTrueOrderByNivelAsc()).thenReturn(List.of(baja, media, alta));
        when(prioridadRepository.findByIdAndActivoTrue(1)).thenReturn(Optional.of(baja));
        when(prioridadRepository.findByIdAndActivoTrue(2)).thenReturn(Optional.of(media));
        when(prioridadRepository.findByIdAndActivoTrue(3)).thenReturn(Optional.of(alta));
        when(politicaRepository.findFirstByOrderByVersionDesc()).thenReturn(Optional.of(anterior));
        when(politicaRepository.save(any(PoliticaEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        PoliticaResponse response = politicaService.crear(completa(), administrador());

        assertThat(response.getVersion()).isEqualTo(2);
        assertThat(response.getAdministradorId()).isEqualTo(9);
        assertThat(response.getPlazos()).hasSize(15);
        assertThat(response.getVigenteDesde()).isNotNull();
    }

    @Test
    @DisplayName("UT-POL-02 rechaza una política incompleta")
    void rejectsIncompletePolicy() {
        PoliticaRequest request = completa();
        request.getPlazos().removeFirst();
        when(prioridadRepository.findByActivoTrueOrderByNivelAsc()).thenReturn(List.of(baja, media, alta));

        assertThatThrownBy(() -> politicaService.crear(request, administrador()))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("La política debe incluir los cinco plazos de cada prioridad");
    }

    @Test
    @DisplayName("UT-POL-03 rechaza horas hábiles no positivas")
    void rejectsNonPositiveHours() {
        PoliticaRequest request = completa();
        request.getPlazos().getFirst().setHorasHabiles(0);
        when(prioridadRepository.findByIdAndActivoTrue(1)).thenReturn(Optional.of(baja));

        assertThatThrownBy(() -> politicaService.crear(request, administrador()))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Las horas hábiles deben ser mayores que cero");
    }

    @Test
    @DisplayName("UT-POL-04 rechaza un horario inválido")
    void rejectsInvalidSchedule() {
        PoliticaRequest request = completa();
        request.setFinManana(LocalTime.of(7, 0));

        assertThatThrownBy(() -> politicaService.crear(request, administrador()))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("El horario debe tener la mañana y la tarde con inicio anterior al fin");
    }

    @Test
    @DisplayName("UT-POL-05 el GET devuelve la política vigente")
    void returnsTheActivePolicy() {
        PoliticaEntity activa = new PoliticaEntity();
        activa.setVersion(3);
        when(politicaRepository.findFirstByVigenteDesdeLessThanEqualOrderByVersionDesc(any()))
                .thenReturn(Optional.of(activa));

        assertThat(politicaService.consultar().getVersion()).isEqualTo(3);
    }

    @Test
    @DisplayName("UT-POL-06 sin política vigente responde 404")
    void rejectsMissingPolicy() {
        when(politicaRepository.findFirstByVigenteDesdeLessThanEqualOrderByVersionDesc(any()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> politicaService.consultar())
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("No hay una política de plazos vigente");
    }

    private PoliticaRequest completa() {
        PoliticaRequest request = new PoliticaRequest();
        request.setInicioManana(LocalTime.of(8, 0));
        request.setFinManana(LocalTime.of(12, 0));
        request.setInicioTarde(LocalTime.of(13, 0));
        request.setFinTarde(LocalTime.of(17, 0));

        int[][] matriz = {
                {8, 16, 8, 40, 24},
                {4, 8, 4, 24, 24},
                {2, 4, 2, 8, 24}
        };
        Integer[] ids = {1, 2, 3};
        EstadoSolicitudEnum[] estados = {
                EstadoSolicitudEnum.REGISTRADA,
                EstadoSolicitudEnum.EN_EVALUACION,
                EstadoSolicitudEnum.ASIGNADA,
                EstadoSolicitudEnum.EN_ATENCION,
                EstadoSolicitudEnum.RESUELTA
        };

        for (int i = 0; i < ids.length; i++) {
            for (int j = 0; j < estados.length; j++) {
                PoliticaPlazoRequest plazo = new PoliticaPlazoRequest();
                plazo.setPrioridadId(ids[i]);
                plazo.setEstado(estados[j]);
                plazo.setHorasHabiles(matriz[i][j]);
                request.getPlazos().add(plazo);
            }
        }

        return request;
    }

    private PrioridadEntity prioridad(Integer id, String codigo, String nombre, int nivel) {
        PrioridadEntity prioridad = new PrioridadEntity();
        ReflectionTestUtils.setField(prioridad, "id", id);
        prioridad.setCodigo(codigo);
        prioridad.setNombre(nombre);
        prioridad.setNivel((byte) nivel);
        return prioridad;
    }

    private UsuarioEntity administrador() {
        UsuarioEntity user = new UsuarioEntity();
        ReflectionTestUtils.setField(user, "id", 9);
        user.setNombres("Admin");
        user.setApellidos("SIGSU");
        user.setCorreo("admin@sigsu.local");
        user.setPasswordHash("$2a$10$hash");
        user.setRol(RolEnum.ADMINISTRADOR);
        user.setActivo(true);
        return user;
    }
}
