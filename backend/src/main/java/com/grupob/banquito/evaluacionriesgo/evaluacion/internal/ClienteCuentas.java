package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import java.math.BigDecimal;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
class ClienteCuentas {

    private final RestClient cliente;

    ClienteCuentas(RestClient.Builder constructor, @Value("${integraciones.cuentas}") String url,
                   @Value("${integraciones.espera-ms}") int esperaMs) {
        var fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofMillis(esperaMs));
        fabrica.setReadTimeout(Duration.ofMillis(esperaMs));
        cliente = constructor.baseUrl(url).requestFactory(fabrica)
                .defaultHeader("X-Identificacion", "evaluacionriesgo")
                .defaultHeader("X-Rol", "ANALISTA")
                .build();
    }

    ConsultaSaldoPromedio consultar(String cedulaCliente, LocalDate fecha) {
        try {
            var saldo = cliente.get()
                    .uri("/api/analista/clientes/{cedula}/saldo-promedio?fechaCorte={fecha}", cedulaCliente, fecha)
                    .retrieve()
                    .body(Saldo.class);
            if (saldo == null || saldo.ventanaDias() != ConsultaSaldoPromedio.DIAS || !fecha.equals(saldo.fechaCorte())) {
                return ConsultaSaldoPromedio.fallida(fecha, false);
            }
            return ConsultaSaldoPromedio.exitosa(fecha, saldo.promedioMensual());
        } catch (ResourceAccessException ex) {
            var causa = ex.getMostSpecificCause();
            return ConsultaSaldoPromedio.fallida(fecha,
                    causa instanceof SocketTimeoutException || causa instanceof HttpTimeoutException);
        } catch (RestClientException ex) {
            return ConsultaSaldoPromedio.fallida(fecha, false);
        }
    }

    record Saldo(BigDecimal promedioMensual, int ventanaDias, LocalDate fechaCorte) {
    }
}
