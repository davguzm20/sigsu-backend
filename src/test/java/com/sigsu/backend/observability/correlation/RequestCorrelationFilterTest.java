package com.sigsu.backend.observability.correlation;

import com.sigsu.backend.common.exceptions.ApiErrorResponse;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequestCorrelationFilterTest {

    private final RequestCorrelationFilter filter = new RequestCorrelationFilter();

    @AfterEach
    void clearsMdc() {
        MDC.clear();
    }

    @Test
    @DisplayName("UT-OBS-01 genera y propaga un requestId cuando el cliente no lo envía")
    void generatesRequestId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/solicitudes");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> valueDuringChain = new AtomicReference<>();

        filter.doFilter(request, response, captureMdc(valueDuringChain));

        String header = response.getHeader(CorrelationId.HEADER);
        assertThat(header).isNotBlank();
        assertThat(valueDuringChain.get()).isEqualTo(header);
        assertThat(MDC.get(CorrelationId.MDC_KEY)).isNull();
    }

    @Test
    @DisplayName("UT-OBS-02 conserva un requestId válido enviado por el cliente")
    void keepsClientRequestId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/solicitudes");
        request.addHeader(CorrelationId.HEADER, "soporte-2026-0001");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {
        });

        assertThat(response.getHeader(CorrelationId.HEADER)).isEqualTo("soporte-2026-0001");
    }

    @Test
    @DisplayName("UT-OBS-03 reemplaza un requestId con caracteres no permitidos")
    void replacesUnsafeRequestId() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/solicitudes");
        request.addHeader(CorrelationId.HEADER, "inyectado\nERROR falso");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {
        });

        assertThat(response.getHeader(CorrelationId.HEADER))
                .isNotBlank()
                .doesNotContain("inyectado")
                .doesNotContain("\n");
    }

    @Test
    @DisplayName("UT-OBS-04 limpia el MDC y conserva el encabezado aunque falle la cadena")
    void cleansMdcOnFailure() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/solicitudes");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain failingChain = (req, res) -> {
            throw new IllegalStateException("fallo de prueba");
        };

        assertThatThrownBy(() -> filter.doFilter(request, response, failingChain))
                .isInstanceOf(IllegalStateException.class);

        assertThat(response.getHeader(CorrelationId.HEADER)).isNotBlank();
        assertThat(MDC.get(CorrelationId.MDC_KEY)).isNull();
    }

    @Test
    @DisplayName("UT-OBS-05 incluye el requestId en el cuerpo de error")
    void includesRequestIdInErrorResponse() {
        MDC.put(CorrelationId.MDC_KEY, "req-de-prueba");

        ApiErrorResponse response = new ApiErrorResponse(404, "Not Found", "No existe", "/api/x", List.of());

        assertThat(response.getRequestId()).isEqualTo("req-de-prueba");
    }

    private FilterChain captureMdc(AtomicReference<String> target) {
        return (req, res) -> target.set(MDC.get(CorrelationId.MDC_KEY));
    }
}
