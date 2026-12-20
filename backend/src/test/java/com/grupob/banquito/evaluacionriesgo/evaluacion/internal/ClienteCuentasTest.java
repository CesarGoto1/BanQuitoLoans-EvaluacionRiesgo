package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.grupob.banquito.corepasivos.grpc.CorePasivosGrpcGrpc;
import com.grupob.banquito.corepasivos.grpc.PeticionConsultarSaldoPromedio;
import com.grupob.banquito.corepasivos.grpc.RespuestaConsultarSaldoPromedio;
import com.sun.net.httpserver.HttpServer;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.netty.NettyServerBuilder;
import io.grpc.stub.StreamObserver;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.web.client.RestClient;

class ClienteCuentasTest {

    private static final String CEDULA = "1700000001";
    private static final LocalDate FECHA = LocalDate.of(2026, 12, 12);
    private static final String HOST = "127.0.0.1";

    private final PasivosPrueba pasivos = new PasivosPrueba();
    private final Server servidor = NettyServerBuilder.forAddress(new InetSocketAddress(HOST, 0))
            .addService(pasivos).build().start();
    private final ManagedChannel canal = ManagedChannelBuilder.forAddress(HOST, servidor.getPort()).usePlaintext().build();

    ClienteCuentasTest() throws IOException {
    }

    @AfterEach
    void cerrar() {
        canal.shutdownNow();
        servidor.shutdownNow();
    }

    @Test
    void consultaPorGrpcConCedulaYFechaDeCorte() {
        var saldo = consultarGrpc(2500);
        assertThat(saldo.exitosa()).isTrue();
        assertThat(saldo.promedio()).isEqualByComparingTo("1000.25");
        assertThat(pasivos.peticion.getCedulaCliente()).isEqualTo(CEDULA);
        assertThat(pasivos.peticion.getFechaCorte()).isEqualTo(FECHA.toString());
    }

    @ParameterizedTest
    @CsvSource({
            "1700000002, 90, 2026-12-12, 1000.25, 1",
            "1700000001, 89, 2026-12-12, 1000.25, 1",
            "1700000001, 90, 2026-12-11, 1000.25, 1",
            "1700000001, 90, 2026-12-12, 0.00, 0",
            "1700000001, 90, 2026-12-12, 1000.25, -1",
            "1700000001, 90, 2026-12-12, '', 1",
            "1700000001, 90, 2026-12-12, -1.00, 1",
            "1700000001, 90, 2026-12-12, 1.234, 1",
            "1700000001, 90, 2026-12-12, 100000000.00, 1",
            "1700000001, 90, 2026-12-12, invalido, 1"
    })
    void descartaEvidenciaInconsistente(String cedula, int dias, String fecha, String monto, int cuentas) {
        pasivos.respuesta.setCedulaCliente(cedula).setVentanaDias(dias).setFechaCorte(fecha)
                .setPromedioMensual(monto).setCuentasEvaluadas(cuentas);
        var saldo = consultarGrpc(2500);
        assertThat(saldo.exitosa()).isFalse();
        assertThat(saldo.promedio()).isNull();
    }

    @Test
    void conservaElCeroCuandoHayUnaCuentaEvaluada() {
        pasivos.respuesta.setPromedioMensual("0.00").setCuentasEvaluadas(1);
        var saldo = consultarGrpc(2500);
        assertThat(saldo.exitosa()).isTrue();
        assertThat(saldo.promedio()).isZero();
    }

    @ParameterizedTest
    @EnumSource(value = Status.Code.class, names = {"NOT_FOUND", "UNAVAILABLE", "UNIMPLEMENTED"})
    void registraErroresSinInventarUnSaldo(Status.Code codigo) {
        pasivos.error = codigo.toStatus();
        var saldo = consultarGrpc(2500);
        assertThat(saldo).extracting("estado").isEqualTo("ERROR");
        assertThat(saldo.promedio()).isNull();
    }

    @Test
    void registraTimeoutSiPasivosNoResponde() {
        pasivos.sinRespuesta = true;
        var saldo = consultarGrpc(300);
        assertThat(saldo).extracting("estado").isEqualTo("TIMEOUT");
        assertThat(saldo.promedio()).isNull();
    }

    @ParameterizedTest
    @CsvSource({"1700000001, 2, true", "1700000002, 2, false", "1700000001, 0, false"})
    void verificaContratoRest(String cedula, int cuentas, boolean exitosa) throws IOException {
        var http = HttpServer.create(new InetSocketAddress(HOST, 0), 0);
        http.createContext("/api/analista/clientes/" + CEDULA + "/saldo-promedio", intercambio -> {
            try (intercambio) {
                var cabeceras = intercambio.getRequestHeaders();
                if (!"GET".equals(intercambio.getRequestMethod())
                        || !("fechaCorte=" + FECHA).equals(intercambio.getRequestURI().getQuery())
                        || !"ANALISTA".equals(cabeceras.getFirst("X-Rol"))
                        || !"evaluacionriesgo".equals(cabeceras.getFirst("X-Identificacion"))) {
                    intercambio.sendResponseHeaders(400, -1);
                    return;
                }
                byte[] cuerpo = """
                        {"cedulaCliente":"%s","ventanaDias":90,"fechaCorte":"2026-12-12",
                         "promedioMensual":1000.25,"cuentasEvaluadas":%d}
                        """.formatted(cedula, cuentas).getBytes(StandardCharsets.UTF_8);
                intercambio.getResponseHeaders().set("Content-Type", "application/json");
                intercambio.sendResponseHeaders(200, cuerpo.length);
                intercambio.getResponseBody().write(cuerpo);
            }
        });
        http.start();
        try {
            String url = "http://" + HOST + ":" + http.getAddress().getPort();
            var cliente = new ClienteCuentas(RestClient.builder(), url, canal, ClienteCuentas.Protocolo.REST, 2500);
            var saldo = cliente.consultar(CEDULA, FECHA);
            assertThat(saldo.exitosa()).isEqualTo(exitosa);
            assertThat(pasivos.peticion).isNull();
        } finally {
            http.stop(0);
        }
    }

    private ConsultaSaldoPromedio consultarGrpc(int esperaMs) {
        var cliente = new ClienteCuentas(RestClient.builder(), "http://localhost:8110", canal,
                ClienteCuentas.Protocolo.GRPC, esperaMs);
        return cliente.consultar(CEDULA, FECHA);
    }

    private static class PasivosPrueba extends CorePasivosGrpcGrpc.CorePasivosGrpcImplBase {

        private final RespuestaConsultarSaldoPromedio.Builder respuesta = RespuestaConsultarSaldoPromedio.newBuilder()
                .setCedulaCliente(CEDULA).setVentanaDias(90).setFechaCorte(FECHA.toString())
                .setPromedioMensual("1000.25").setCuentasEvaluadas(2);
        private volatile PeticionConsultarSaldoPromedio peticion;
        private Status error;
        private boolean sinRespuesta;

        @Override
        public void consultarSaldoPromedio90Dias(PeticionConsultarSaldoPromedio solicitud,
                                                 StreamObserver<RespuestaConsultarSaldoPromedio> observador) {
            peticion = solicitud;
            if (error != null) {
                observador.onError(error.asRuntimeException());
            } else if (!sinRespuesta) {
                observador.onNext(respuesta.build());
                observador.onCompleted();
            }
        }
    }
}
