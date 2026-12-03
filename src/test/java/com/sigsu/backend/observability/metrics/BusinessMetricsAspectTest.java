package com.sigsu.backend.observability.metrics;

import com.sigsu.backend.common.exceptions.SolicitudDuplicadaException;
import com.sigsu.backend.solicitudes.dtos.CambiarEstadoRequest;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BusinessMetricsAspectTest {

    private SimpleMeterRegistry registry;
    private BusinessMetricsAspect aspect;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        aspect = new BusinessMetricsAspect(registry);
    }

    @Test
    @DisplayName("UT-OBS-06 cuenta una solicitud registrada")
    void countsCreatedRequest() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        when(joinPoint.proceed()).thenReturn("ok");

        aspect.countCreatedRequest(joinPoint);

        assertThat(counter(BusinessMetricsAspect.REQUESTS_CREATED)).isEqualTo(1);
    }

    @Test
    @DisplayName("UT-OBS-07 cuenta una solicitud rechazada por duplicidad")
    void countsDuplicateRequest() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        when(joinPoint.proceed()).thenThrow(new SolicitudDuplicadaException("duplicada", 10, "SOL-1"));

        assertThatThrownBy(() -> aspect.countCreatedRequest(joinPoint))
                .isInstanceOf(SolicitudDuplicadaException.class);

        assertThat(counter(BusinessMetricsAspect.DUPLICATE_REQUESTS)).isEqualTo(1);
        assertThat(registry.find(BusinessMetricsAspect.REQUESTS_CREATED).counter()).isNull();
    }

    @Test
    @DisplayName("UT-OBS-08 etiqueta la transición con el estado destino")
    void countsStatusTransition() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        when(joinPoint.proceed()).thenReturn("ok");
        CambiarEstadoRequest request = new CambiarEstadoRequest();
        request.setEstado(EstadoSolicitudEnum.EN_ATENCION);

        aspect.countStatusTransition(joinPoint, 1, request, null);

        assertThat(registry.get(BusinessMetricsAspect.STATUS_TRANSITIONS)
                .tag("target", "EN_ATENCION")
                .counter()
                .count()).isEqualTo(1);
    }

    @Test
    @DisplayName("UT-OBS-09 distingue login exitoso, fallido y deshabilitado")
    void countsLoginResults() throws Throwable {
        ProceedingJoinPoint success = mock(ProceedingJoinPoint.class);
        when(success.proceed()).thenReturn("ok");
        aspect.countLogin(success);

        ProceedingJoinPoint failed = mock(ProceedingJoinPoint.class);
        when(failed.proceed()).thenThrow(new BadCredentialsException("credenciales"));
        assertThatThrownBy(() -> aspect.countLogin(failed)).isInstanceOf(BadCredentialsException.class);

        ProceedingJoinPoint disabled = mock(ProceedingJoinPoint.class);
        when(disabled.proceed()).thenThrow(new DisabledException("desactivado"));
        assertThatThrownBy(() -> aspect.countLogin(disabled)).isInstanceOf(DisabledException.class);

        assertThat(registry.get(BusinessMetricsAspect.LOGINS).tag("result", "success").counter().count())
                .isEqualTo(1);
        assertThat(registry.get(BusinessMetricsAspect.LOGINS).tag("result", "failed").counter().count())
                .isEqualTo(1);
        assertThat(registry.get(BusinessMetricsAspect.LOGINS).tag("result", "disabled").counter().count())
                .isEqualTo(1);
    }

    @Test
    @DisplayName("UT-OBS-10 cuenta el resultado del barrido de vencimientos")
    void countsSchedulerResult() throws Throwable {
        ProceedingJoinPoint success = mock(ProceedingJoinPoint.class);
        when(success.proceed()).thenReturn("ok");
        aspect.countSchedulerRun(success);

        ProceedingJoinPoint failure = mock(ProceedingJoinPoint.class);
        when(failure.proceed()).thenThrow(new IllegalStateException("fallo"));
        assertThatThrownBy(() -> aspect.countSchedulerRun(failure)).isInstanceOf(IllegalStateException.class);

        assertThat(registry.get(BusinessMetricsAspect.SCHEDULER_RUNS)
                .tag("result", "success").counter().count()).isEqualTo(1);
        assertThat(registry.get(BusinessMetricsAspect.SCHEDULER_RUNS)
                .tag("result", "failure").counter().count()).isEqualTo(1);
    }

    private double counter(String name) {
        return registry.get(name).counter().count();
    }
}
