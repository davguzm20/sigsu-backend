package com.sigsu.backend.solicitudes.services;

import com.sigsu.backend.auth.entities.RolEnum;
import com.sigsu.backend.auth.entities.UsuarioEntity;
import com.sigsu.backend.catalogos.entities.CategoriaEntity;
import com.sigsu.backend.common.exceptions.BusinessRuleException;
import com.sigsu.backend.common.exceptions.ResourceNotFoundException;
import com.sigsu.backend.notificaciones.services.NotificacionService;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import com.sigsu.backend.solicitudes.entities.HistorialEstadoEntity;
import com.sigsu.backend.solicitudes.entities.SolicitudEntity;
import com.sigsu.backend.solicitudes.entities.TipoCierreEnum;
import com.sigsu.backend.solicitudes.repositories.HistorialEstadoRepository;
import com.sigsu.backend.solicitudes.repositories.SolicitudRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DuplicadoServiceTest {

    @Mock
    private SolicitudRepository solicitudRepository;

    @Mock
    private HistorialEstadoRepository historialEstadoRepository;

    @Mock
    private NotificacionService notificacionService;

    @InjectMocks
    private DuplicadoService duplicadoService;

    private UsuarioEntity solicitante;

    @BeforeEach
    void setUp() {
        solicitante = new UsuarioEntity();
        ReflectionTestUtils.setField(solicitante, "id", 1);
        solicitante.setNombres("Ana");
        solicitante.setApellidos("Perez");
        solicitante.setCorreo("ana@sigsu.local");
        solicitante.setPasswordHash("$2a$10$hash");
        solicitante.setRol(RolEnum.SOLICITANTE);
        solicitante.setActivo(true);
    }

    @Test
    @DisplayName("UT-DUP-01 normaliza mayúsculas, tildes, puntuación y espacios")
    void normalizesTitleAndLocation() {
        assertThat(duplicadoService.normalizar("  Falla   de RED, en el Aula #3!!  "))
                .isEqualTo("falla de red en el aula 3");
        assertThat(duplicadoService.normalizar("PLOMERÍA en el BAÑO"))
                .isEqualTo("plomeria en el bano");
        assertThat(duplicadoService.normalizar(null)).isEmpty();
    }

    @Test
    @DisplayName("UT-DUP-02 encuentra una coincidencia con el mismo título y ubicación normalizados")
    void findsMatchingRequest() {
        SolicitudEntity parecida = solicitud(12, EstadoSolicitudEnum.REGISTRADA, "Falla de RED", "laboratorio 3");
        when(solicitudRepository.findBySolicitanteIdAndEstadoIn(any(), any())).thenReturn(List.of(parecida));

        Optional<SolicitudEntity> encontrada = duplicadoService.buscarCoincidencia(solicitante,
                "falla de red", "Laboratorio 3");

        assertThat(encontrada).contains(parecida);
    }

    @Test
    @DisplayName("UT-DUP-03 no considera duplicada una solicitud en otra ubicación")
    void ignoresDifferentLocation() {
        SolicitudEntity otra = solicitud(12, EstadoSolicitudEnum.REGISTRADA, "Falla de red", "Laboratorio 4");
        when(solicitudRepository.findBySolicitanteIdAndEstadoIn(any(), any())).thenReturn(List.of(otra));

        assertThat(duplicadoService.buscarCoincidencia(solicitante, "Falla de red", "Laboratorio 3")).isEmpty();
    }

    @Test
    @DisplayName("UT-DUP-04 rechaza la autorreferencia")
    void rejectsSelfReference() {
        SolicitudEntity duplicada = solicitud(12, EstadoSolicitudEnum.REGISTRADA, "Falla de red", "Laboratorio 3");

        assertThatThrownBy(() -> duplicadoService.validarPrincipal(duplicada, 12))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La solicitud no puede ser su propia principal");
    }

    @Test
    @DisplayName("UT-DUP-05 rechaza una principal de otro solicitante")
    void rejectsDifferentOwner() {
        SolicitudEntity duplicada = solicitud(12, EstadoSolicitudEnum.REGISTRADA, "Falla de red", "Laboratorio 3");
        SolicitudEntity principal = solicitud(11, EstadoSolicitudEnum.EN_ATENCION, "Falla de red", "Laboratorio 3");
        principal.setSolicitante(otroUsuario());
        when(solicitudRepository.findById(11)).thenReturn(Optional.of(principal));

        assertThatThrownBy(() -> duplicadoService.validarPrincipal(duplicada, 11))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La solicitud principal debe pertenecer al mismo solicitante");
    }

    @Test
    @DisplayName("UT-DUP-06 rechaza una principal que ya es duplicada")
    void rejectsDuplicatedPrincipal() {
        SolicitudEntity duplicada = solicitud(12, EstadoSolicitudEnum.REGISTRADA, "Falla de red", "Laboratorio 3");
        SolicitudEntity principal = solicitud(11, EstadoSolicitudEnum.CERRADA, "Falla de red", "Laboratorio 3");
        principal.setTipoCierre(TipoCierreEnum.DUPLICADA);
        when(solicitudRepository.findById(11)).thenReturn(Optional.of(principal));

        assertThatThrownBy(() -> duplicadoService.validarPrincipal(duplicada, 11))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La solicitud principal no puede ser una solicitud duplicada");
    }

    @Test
    @DisplayName("UT-DUP-07 acepta distinta redacción si la categoría coincide")
    void acceptsDifferentWordingWithSameCategory() {
        SolicitudEntity duplicada = solicitud(12, EstadoSolicitudEnum.REGISTRADA,
                "El proyector del 205 no da imagen", "Salon 205");
        SolicitudEntity principal = solicitud(11, EstadoSolicitudEnum.EN_ATENCION,
                "Proyector no enciende en salon 205", "Salon 205");
        CategoriaEntity categoria = categoria(7);
        duplicada.setCategoria(categoria);
        principal.setCategoria(categoria);
        when(solicitudRepository.findById(11)).thenReturn(Optional.of(principal));

        assertThat(duplicadoService.validarPrincipal(duplicada, 11)).isSameAs(principal);
    }

    @Test
    @DisplayName("UT-DUP-11 rechaza una principal con otra categoría")
    void rejectsDifferentCategory() {
        SolicitudEntity duplicada = solicitud(12, EstadoSolicitudEnum.REGISTRADA,
                "El proyector del 205 no da imagen", "Salon 205");
        SolicitudEntity principal = solicitud(11, EstadoSolicitudEnum.EN_ATENCION,
                "Proyector no enciende en salon 205", "Salon 205");
        duplicada.setCategoria(categoria(7));
        principal.setCategoria(categoria(8));
        when(solicitudRepository.findById(11)).thenReturn(Optional.of(principal));

        assertThatThrownBy(() -> duplicadoService.validarPrincipal(duplicada, 11))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("La solicitud principal debe tener la misma categoría");
    }

    @Test
    @DisplayName("UT-DUP-12 permite confirmar si una solicitud aún no tiene categoría")
    void allowsOneUnclassifiedRequest() {
        SolicitudEntity duplicada = solicitud(12, EstadoSolicitudEnum.REGISTRADA,
                "El proyector del 205 no da imagen", "Salon 205");
        SolicitudEntity principal = solicitud(11, EstadoSolicitudEnum.EN_ATENCION,
                "Proyector no enciende en salon 205", "Salon 205");
        duplicada.setCategoria(categoria(7));
        when(solicitudRepository.findById(11)).thenReturn(Optional.of(principal));

        assertThat(duplicadoService.validarPrincipal(duplicada, 11)).isSameAs(principal);
    }

    @Test
    @DisplayName("UT-DUP-08 rechaza un ciclo entre solicitudes")
    void rejectsCycles() {
        SolicitudEntity duplicada = solicitud(12, EstadoSolicitudEnum.REGISTRADA, "Falla de red", "Laboratorio 3");
        SolicitudEntity principal = solicitud(11, EstadoSolicitudEnum.EN_ATENCION, "Falla de red", "Laboratorio 3");
        principal.setSolicitudPrincipal(duplicada);
        when(solicitudRepository.findById(11)).thenReturn(Optional.of(principal));

        assertThatThrownBy(() -> duplicadoService.validarPrincipal(duplicada, 11))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("El vínculo entre solicitudes genera un ciclo");
    }

    @Test
    @DisplayName("UT-DUP-09 rechaza una principal inexistente")
    void rejectsUnknownPrincipal() {
        SolicitudEntity duplicada = solicitud(12, EstadoSolicitudEnum.REGISTRADA, "Falla de red", "Laboratorio 3");
        when(solicitudRepository.findById(99)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> duplicadoService.validarPrincipal(duplicada, 99))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Solicitud principal no encontrada");
    }

    @Test
    @DisplayName("UT-DUP-10 cierra la duplicada, conserva la principal y notifica")
    void closesDuplicatedRequest() {
        SolicitudEntity duplicada = solicitud(12, EstadoSolicitudEnum.EN_ATENCION, "Falla de red", "Laboratorio 3");
        SolicitudEntity principal = solicitud(11, EstadoSolicitudEnum.EN_ATENCION, "Falla de red", "Laboratorio 3");
        UsuarioEntity supervisor = otroUsuario();
        supervisor.setRol(RolEnum.SUPERVISOR);
        when(historialEstadoRepository.save(any(HistorialEstadoEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        duplicadoService.cerrarComoDuplicada(duplicada, principal, "Mismo reporte", supervisor);

        assertThat(duplicada.getEstado()).isEqualTo(EstadoSolicitudEnum.CERRADA);
        assertThat(duplicada.getTipoCierre()).isEqualTo(TipoCierreEnum.DUPLICADA);
        assertThat(duplicada.getSolicitudPrincipal()).isSameAs(principal);
        assertThat(duplicada.getCerradaEn()).isNotNull();
        verify(historialEstadoRepository).save(any(HistorialEstadoEntity.class));
        verify(notificacionService).notificarDuplicado(eq(duplicada), anyString());
    }

    private SolicitudEntity solicitud(Integer id, EstadoSolicitudEnum estado, String titulo, String ubicacion) {
        SolicitudEntity solicitud = new SolicitudEntity();
        ReflectionTestUtils.setField(solicitud, "id", id);
        solicitud.setCodigo(String.format("SOL-2026-%06d", id));
        solicitud.setTitulo(titulo);
        solicitud.setDescripcion("Descripción");
        solicitud.setUbicacion(ubicacion);
        solicitud.setEstado(estado);
        solicitud.setSolicitante(solicitante);
        return solicitud;
    }

    private CategoriaEntity categoria(Integer id) {
        CategoriaEntity categoria = new CategoriaEntity();
        ReflectionTestUtils.setField(categoria, "id", id);
        categoria.setCodigo("CAT-" + id);
        categoria.setNombre("Categoría " + id);
        return categoria;
    }

    private UsuarioEntity otroUsuario() {
        UsuarioEntity user = new UsuarioEntity();
        ReflectionTestUtils.setField(user, "id", 2);
        user.setNombres("Luis");
        user.setApellidos("Gomez");
        user.setCorreo("luis@sigsu.local");
        user.setPasswordHash("$2a$10$hash");
        user.setRol(RolEnum.SOLICITANTE);
        user.setActivo(true);
        return user;
    }
}
