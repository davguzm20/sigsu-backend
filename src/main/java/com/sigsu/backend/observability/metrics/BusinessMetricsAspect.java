package com.sigsu.backend.observability.metrics;

import com.sigsu.backend.common.exceptions.SolicitudDuplicadaException;
import com.sigsu.backend.solicitudes.dtos.CambiarEstadoRequest;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.stereotype.Component;

/**
 * Traduce eventos de negocio en contadores de Micrometer.
 *
 * <p>Se usa un aspecto para no contaminar los servicios con la dependencia del registro
 * de métricas. Los contadores solo tienen etiquetas de baja cardinalidad.</p>
 */
@Aspect
@Component
public class BusinessMetricsAspect {

    public static final String REQUESTS_CREATED = "sigsu.solicitudes.registered";
    public static final String DUPLICATE_REQUESTS = "sigsu.solicitudes.duplicates";
    public static final String STATUS_TRANSITIONS = "sigsu.solicitudes.transitions";
    public static final String LOGINS = "sigsu.auth.logins";
    public static final String EVIDENCE_UPLOADED = "sigsu.evidencias.uploaded";
    public static final String SCHEDULER_RUNS = "sigsu.notifications.scheduler.runs";

    private final MeterRegistry registry;

    public BusinessMetricsAspect(MeterRegistry registry) {
        this.registry = registry;
    }

    @Around("execution(* com.sigsu.backend.solicitudes.services.SolicitudService.register(..))")
    public Object countCreatedRequest(ProceedingJoinPoint joinPoint) throws Throwable {
        try {
            Object result = joinPoint.proceed();
            counter(REQUESTS_CREATED, "Solicitudes registradas correctamente").increment();
            return result;
        } catch (SolicitudDuplicadaException ex) {
            counter(DUPLICATE_REQUESTS, "Solicitudes rechazadas por duplicidad").increment();
            throw ex;
        }
    }

    @Around("execution(* com.sigsu.backend.solicitudes.services.SolicitudService.cambiarEstado(..))"
            + " && args(solicitudId, request, user)")
    public Object countStatusTransition(ProceedingJoinPoint joinPoint, Integer solicitudId,
                                        CambiarEstadoRequest request, Object user) throws Throwable {
        Object result = joinPoint.proceed();
        String target = request != null && request.getEstado() != null ? request.getEstado().name() : "UNKNOWN";
        counter(STATUS_TRANSITIONS, "Cambios de estado aplicados", "target", target).increment();
        return result;
    }

    @Around("execution(* com.sigsu.backend.auth.services.AuthService.login(..))")
    public Object countLogin(ProceedingJoinPoint joinPoint) throws Throwable {
        try {
            Object result = joinPoint.proceed();
            counter(LOGINS, "Intentos de inicio de sesión", "result", "success").increment();
            return result;
        } catch (DisabledException ex) {
            counter(LOGINS, "Intentos de inicio de sesión", "result", "disabled").increment();
            throw ex;
        } catch (BadCredentialsException ex) {
            counter(LOGINS, "Intentos de inicio de sesión", "result", "failed").increment();
            throw ex;
        } catch (RuntimeException ex) {
            counter(LOGINS, "Intentos de inicio de sesión", "result", "error").increment();
            throw ex;
        }
    }

    @Around("execution(* com.sigsu.backend.solicitudes.services.EvidenciaService.agregar(..))")
    public Object countEvidenceUpload(ProceedingJoinPoint joinPoint) throws Throwable {
        Object result = joinPoint.proceed();
        counter(EVIDENCE_UPLOADED, "Evidencias almacenadas correctamente").increment();
        return result;
    }

    @Around("execution(* com.sigsu.backend.notificaciones.services.NotificacionScheduler.revisarVencimientos(..))")
    public Object countSchedulerRun(ProceedingJoinPoint joinPoint) throws Throwable {
        try {
            Object result = joinPoint.proceed();
            counter(SCHEDULER_RUNS, "Ejecuciones del barrido de vencimientos", "result", "success").increment();
            return result;
        } catch (Throwable ex) {
            counter(SCHEDULER_RUNS, "Ejecuciones del barrido de vencimientos", "result", "failure").increment();
            throw ex;
        }
    }

    private Counter counter(String name, String description, String... tags) {
        return Counter.builder(name)
                .description(description)
                .tags(tags)
                .register(registry);
    }
}
