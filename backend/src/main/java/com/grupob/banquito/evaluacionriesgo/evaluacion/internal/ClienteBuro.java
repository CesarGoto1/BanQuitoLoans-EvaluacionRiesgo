package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

@Component
class ClienteBuro {

    private final RestClient clienteRest;
    private final boolean simulado;
    private final String entidad;

    ClienteBuro(RestClient.Builder constructor,
                @Value("${integraciones.buro-espera-ms}") int esperaMs,
                @Value("${integraciones.buro-simulado:false}") boolean simulado,
                @Value("${integraciones.buro-url:}") String urlRest,
                @Value("${integraciones.buro-entidad:BANCO_GRUPO_B}") String entidad) {
        this.simulado = simulado;
        this.entidad = entidad;
        if (urlRest.isBlank()) {
            this.clienteRest = null;
        } else {
            var fabrica = new SimpleClientHttpRequestFactory();
            fabrica.setConnectTimeout(Duration.ofMillis(esperaMs));
            fabrica.setReadTimeout(Duration.ofMillis(esperaMs));
            this.clienteRest = constructor.clone().baseUrl(urlRest).requestFactory(fabrica).build();
        }
    }

    static String numeroAutorizacion(int anio, int secuencia) {
        return String.format("AUT-%04d-%06d", anio, secuencia);
    }

    ConsultaBuro consultar(String cedula, int secuencia, int anio) {
        String autorizacion = numeroAutorizacion(anio, secuencia);
        return ejecutar(cedula, secuencia, autorizacion).autorizada(autorizacion).delCliente(cedula);
    }

    private ConsultaBuro ejecutar(String cedula, int secuencia, String autorizacion) {
        if (simulado) {
            return ConsultaBuro.exitosa(secuencia, 750, false);
        }
        if (clienteRest == null) {
            return ConsultaBuro.fallida("BURO_URL_NO_CONFIGURADA");
        }
        return consultarRest(cedula, secuencia, autorizacion);
    }

    private ConsultaBuro consultarRest(String cedula, int idSolicitud, String autorizacion) {
        var peticion = new PeticionConsulta("CEDULA", cedula, autorizacion, entidad, "EVALUACION_CREDITO");
        try {
            var respuesta = clienteRest.post()
                    .uri("/consultas")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(peticion)
                    .retrieve()
                    .body(JsonNode.class);
            return interpretar(respuesta, idSolicitud);
        } catch (HttpStatusCodeException ex) {
            return ConsultaBuro.fallida("HTTP_" + ex.getStatusCode().value());
        } catch (RestClientException ex) {
            var causa = ex.getMostSpecificCause();
            if (causa instanceof SocketTimeoutException || causa instanceof HttpTimeoutException) {
                return ConsultaBuro.fallida("DEADLINE_EXCEEDED");
            }
            return ConsultaBuro.fallida(ex instanceof ResourceAccessException ? "UNAVAILABLE" : "RESPUESTA_INVALIDA");
        }
    }

    static ConsultaBuro interpretar(JsonNode respuesta, int idSolicitud) {
        if (respuesta == null) {
            return ConsultaBuro.fallida("RESPUESTA_INVALIDA");
        }
        var score = buscar(respuesta, "score", "puntaje", "puntajeCredito", "scoreCrediticio");
        if (score == null || !(score.isNull() || score.isNumber())) {
            return ConsultaBuro.fallida("RESPUESTA_INVALIDA");
        }
        var id = buscar(respuesta, "idConsulta", "numeroConsulta", "codigoConsulta", "id");
        String idProveedor = id == null || id.isNull() ? "SOL-" + idSolicitud : id.asString();
        Integer valorScore = score.isNull() ? null : score.asInt();
        return ConsultaBuro.exitosa(idProveedor, valorScore, tieneCastigadas(respuesta))
                .detallada(DetalleBuro.leer(respuesta));
    }

    private static boolean tieneCastigadas(JsonNode respuesta) {
        var marca = buscar(respuesta, "tieneCastigadas", "castigadas", "tieneObligacionesCastigadas");
        if (marca != null && marca.isBoolean()) {
            return marca.asBoolean();
        }
        var cantidad = buscar(respuesta, "obligacionesCastigadas", "totalCastigadas", "cantidadCastigadas",
                "totalDeudaCastigada", "montoCastigado");
        if (cantidad != null && cantidad.isNumber()) {
            return cantidad.asDouble() > 0;
        }
        var obligaciones = buscar(respuesta, "obligaciones", "creditos", "operaciones");
        if (obligaciones != null && obligaciones.isArray()) {
            for (var obligacion : obligaciones) {
                var estado = buscar(obligacion, "estado", "estadoObligacion", "calificacion");
                if (estado != null && estado.asString("").toUpperCase().contains("CASTIG")) {
                    return true;
                }
            }
        }
        return false;
    }

    private static JsonNode buscar(JsonNode nodo, String... nombres) {
        if (nodo == null || !nodo.isObject()) {
            return null;
        }
        for (var nombre : nombres) {
            if (nodo.has(nombre)) {
                return nodo.get(nombre);
            }
        }
        for (var hijo : nodo.values()) {
            if (hijo.isObject()) {
                var encontrado = buscar(hijo, nombres);
                if (encontrado != null) {
                    return encontrado;
                }
            }
        }
        return null;
    }

    record PeticionConsulta(String tipoIdentificacion, String identificacion, String numeroAutorizacion,
                            String entidad, String finalidad) {
    }
}
