package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import com.grupob.banquito.burocredito.grpc.BuroCreditoGrpc;
import com.grupob.banquito.burocredito.grpc.PeticionPerfil;
import io.grpc.ManagedChannel;
import io.grpc.StatusRuntimeException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Qualifier;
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

    private final BuroCreditoGrpc.BuroCreditoBlockingStub cliente;
    private final RestClient clienteRest;
    private final int esperaMs;
    private final boolean simulado;
    private final String entidad;

    ClienteBuro(@Qualifier("canalBuro") ManagedChannel canal, RestClient.Builder constructor,
                @Value("${integraciones.espera-ms}") int esperaMs,
                @Value("${integraciones.buro-simulado:false}") boolean simulado,
                @Value("${integraciones.buro-url:}") String urlRest,
                @Value("${integraciones.buro-entidad:BanQuito}") String entidad) {
        this.cliente = BuroCreditoGrpc.newBlockingStub(canal);
        this.esperaMs = esperaMs;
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

    ConsultaBuro consultar(String cedula, int idSolicitud) {
        if (simulado) {
            return ConsultaBuro.exitosa(idSolicitud, 750, false);
        }
        if (clienteRest != null) {
            return consultarRest(cedula, idSolicitud);
        }
        var peticion = PeticionPerfil.newBuilder()
                .setIdentificacion(cedula)
                .setConsumidor("evaluacionriesgo")
                .setMotivo("Admisión de solicitud " + idSolicitud)
                .build();
        try {
            var perfil = cliente.withDeadlineAfter(esperaMs, TimeUnit.MILLISECONDS).consultarPerfil(peticion);
            if (!perfil.hasScore() || !perfil.hasTieneCastigadas()) {
                return ConsultaBuro.fallida("RESPUESTA_INVALIDA");
            }
            return ConsultaBuro.exitosa(perfil.getIdConsulta(), perfil.getScore(), perfil.getTieneCastigadas());
        } catch (StatusRuntimeException ex) {
            return ConsultaBuro.fallida(ex.getStatus().getCode().name());
        }
    }

    private ConsultaBuro consultarRest(String cedula, int idSolicitud) {
        var peticion = new PeticionConsulta("CEDULA", cedula, String.format("AUT-BQ-%06d", idSolicitud),
                entidad, "EVALUACION_CREDITO");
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
        } catch (ResourceAccessException ex) {
            var causa = ex.getMostSpecificCause();
            boolean tiempo = causa instanceof SocketTimeoutException || causa instanceof HttpTimeoutException;
            return ConsultaBuro.fallida(tiempo ? "DEADLINE_EXCEEDED" : "UNAVAILABLE");
        } catch (RestClientException ex) {
            return ConsultaBuro.fallida("RESPUESTA_INVALIDA");
        }
    }

    static ConsultaBuro interpretar(JsonNode respuesta, int idSolicitud) {
        if (respuesta == null) {
            return ConsultaBuro.fallida("RESPUESTA_INVALIDA");
        }
        var score = buscar(respuesta, "score", "puntaje", "puntajeCredito", "scoreCrediticio");
        if (score == null || !score.isNumber()) {
            return ConsultaBuro.fallida("RESPUESTA_INVALIDA");
        }
        var id = buscar(respuesta, "idConsulta", "numeroConsulta", "codigoConsulta", "id");
        String idProveedor = id == null || id.isNull() ? "SOL-" + idSolicitud : id.asString();
        return ConsultaBuro.exitosa(idProveedor, score.asInt(), tieneCastigadas(respuesta));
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
