package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import com.grupob.banquito.corepasivos.grpc.CorePasivosGrpcGrpc;
import com.grupob.banquito.corepasivos.grpc.PeticionConsultarSaldoPromedio;
import io.grpc.ManagedChannel;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.math.BigDecimal;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
class ClienteCuentas {

    enum Protocolo { REST, GRPC }

    private final Protocolo protocolo;
    private final RestClient rest;
    private final CorePasivosGrpcGrpc.CorePasivosGrpcBlockingStub grpc;
    private final int esperaMs;

    ClienteCuentas(RestClient.Builder constructor, @Value("${integraciones.cuentas}") String url,
                   @Qualifier("canalPasivos") ManagedChannel canal,
                   @Value("${integraciones.pasivos-protocolo}") Protocolo protocolo,
                   @Value("${integraciones.espera-ms}") int esperaMs) {
        this.protocolo = protocolo;
        this.esperaMs = esperaMs;
        grpc = CorePasivosGrpcGrpc.newBlockingStub(canal);
        var fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofMillis(esperaMs));
        fabrica.setReadTimeout(Duration.ofMillis(esperaMs));
        rest = constructor.baseUrl(url).requestFactory(fabrica)
                .defaultHeader("X-Identificacion", "evaluacionriesgo")
                .defaultHeader("X-Rol", "ANALISTA")
                .build();
    }

    ConsultaSaldoPromedio consultar(String cedulaCliente, LocalDate fecha) {
        try {
            var saldo = switch (protocolo) {
                case REST -> consultarRest(cedulaCliente, fecha);
                case GRPC -> consultarGrpc(cedulaCliente, fecha);
            };
            if (saldo == null || !cedulaCliente.equals(saldo.cedulaCliente())
                    || saldo.ventanaDias() != ConsultaSaldoPromedio.DIAS
                    || !fecha.toString().equals(saldo.fechaCorte()) || saldo.cuentasEvaluadas() <= 0) {
                return ConsultaSaldoPromedio.fallida(fecha, false);
            }
            return ConsultaSaldoPromedio.exitosa(fecha, saldo.promedioMensual());
        } catch (StatusRuntimeException ex) {
            return ConsultaSaldoPromedio.fallida(fecha, ex.getStatus().getCode() == Status.Code.DEADLINE_EXCEEDED);
        } catch (ResourceAccessException ex) {
            var causa = ex.getMostSpecificCause();
            return ConsultaSaldoPromedio.fallida(fecha,
                    causa instanceof SocketTimeoutException || causa instanceof HttpTimeoutException);
        } catch (RestClientException ex) {
            return ConsultaSaldoPromedio.fallida(fecha, false);
        }
    }

    private Saldo consultarRest(String cedula, LocalDate fecha) {
        return rest.get()
                .uri("/api/analista/clientes/{cedula}/saldo-promedio?fechaCorte={fecha}", cedula, fecha)
                .retrieve()
                .body(Saldo.class);
    }

    private Saldo consultarGrpc(String cedula, LocalDate fecha) {
        var peticion = PeticionConsultarSaldoPromedio.newBuilder()
                .setCedulaCliente(cedula)
                .setFechaCorte(fecha.toString())
                .build();
        var respuesta = grpc.withDeadlineAfter(esperaMs, TimeUnit.MILLISECONDS).consultarSaldoPromedio90Dias(peticion);
        String monto = respuesta.getPromedioMensual();
        if (!monto.matches("[0-9]{1,8}(\\.[0-9]{1,2})?")) {
            return null;
        }
        return new Saldo(respuesta.getCedulaCliente(), respuesta.getVentanaDias(), respuesta.getFechaCorte(),
                new BigDecimal(monto), respuesta.getCuentasEvaluadas());
    }

    record Saldo(String cedulaCliente, int ventanaDias, String fechaCorte, BigDecimal promedioMensual,
                 int cuentasEvaluadas) {
    }
}
