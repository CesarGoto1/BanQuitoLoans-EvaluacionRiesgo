package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
class ClienteAndesScore {

    private static final String PROVEEDOR = "ANDESSCORE";
    private final RestClient cliente;
    private final String entidad;

    ClienteAndesScore(RestClient.Builder constructor, @Value("${integraciones.andes-score}") String url,
                      @Value("${integraciones.entidad}") String entidad, @Value("${integraciones.espera-ms}") int esperaMs) {
        var fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofMillis(esperaMs));
        fabrica.setReadTimeout(Duration.ofMillis(esperaMs));
        this.cliente = constructor.baseUrl(url).requestFactory(fabrica).build();
        this.entidad = entidad;
    }

    ConsultaBuro consultar(String cedula, String numeroAutorizacion) {
        var peticion = new Peticion("CEDULA", cedula, numeroAutorizacion, entidad, "EVALUACION_CREDITO");
        try {
            var datos = cliente.post().uri("/api/v1/consultas").body(peticion).retrieve().body(Reporte.class);
            if (datos == null || !cedula.equals(datos.identificacion()) || datos.resumen() == null
                    || datos.resumen().obligacionesCastigadas() == null || datos.resumen().obligacionesCastigadas() < 0) {
                return ConsultaBuro.fallida(PROVEEDOR, "RESPUESTA_INVALIDA");
            }
            return ConsultaBuro.resultado(PROVEEDOR, datos.idConsulta(), datos.score(),
                    datos.resumen().obligacionesCastigadas() > 0);
        } catch (RestClientResponseException ex) {
            return ConsultaBuro.fallida(PROVEEDOR, codigoError(ex));
        } catch (ResourceAccessException ex) {
            var causa = ex.getMostSpecificCause();
            boolean espera = causa instanceof SocketTimeoutException || causa instanceof HttpTimeoutException;
            return ConsultaBuro.fallida(PROVEEDOR, espera ? "DEADLINE_EXCEEDED" : "NO_DISPONIBLE");
        } catch (RestClientException ex) {
            return ConsultaBuro.fallida(PROVEEDOR, "RESPUESTA_INVALIDA");
        }
    }

    private String codigoError(RestClientResponseException ex) {
        try {
            var error = ex.getResponseBodyAs(ErrorBuro.class);
            if (error != null && error.codigo() != null && error.codigo().matches("BUR-[0-9]{3}")) {
                return error.codigo();
            }
        } catch (RestClientException | IllegalStateException ignored) {
            return "HTTP_" + ex.getStatusCode().value();
        }
        return "HTTP_" + ex.getStatusCode().value();
    }

    record Peticion(String tipoIdentificacion, String identificacion, String numeroAutorizacion,
                    String entidad, String finalidad) {}

    record Reporte(String idConsulta, String identificacion, Integer score, Resumen resumen) {}

    record Resumen(Integer obligacionesCastigadas) {}

    record ErrorBuro(String codigo) {}
}
