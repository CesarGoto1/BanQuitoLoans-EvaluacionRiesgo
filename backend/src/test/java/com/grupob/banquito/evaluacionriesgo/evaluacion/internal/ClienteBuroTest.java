package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class ClienteBuroTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void interpretaScoreYMarcaDeCastigadas() {
        var consulta = ClienteBuro.interpretar(json.readTree(
                "{\"idConsulta\":\"c-77\",\"score\":712,\"tieneCastigadas\":false}"), 5);
        assertThat(consulta.exitosa()).isTrue();
        assertThat(consulta.score()).isEqualTo(712);
        assertThat(consulta.tieneCastigadas()).isFalse();
    }

    @Test
    void detectaCastigadasEnLasObligaciones() {
        var consulta = ClienteBuro.interpretar(json.readTree(
                "{\"resumen\":{\"score\":680},\"obligaciones\":[{\"estado\":\"VIGENTE\"},{\"estado\":\"CASTIGADA\"}]}"), 9);
        assertThat(consulta.exitosa()).isTrue();
        assertThat(consulta.score()).isEqualTo(680);
        assertThat(consulta.tieneCastigadas()).isTrue();
    }

    @Test
    void scoreNuloEsClienteSinHistorial() {
        var consulta = ClienteBuro.interpretar(json.readTree(
                "{\"idConsulta\":\"CON-MOCK-005\",\"score\":null,\"resumen\":{\"obligacionesCastigadas\":0},"
                        + "\"obligaciones\":[]}"), 5);
        assertThat(consulta.exitosa()).isTrue();
        assertThat(consulta.sinHistorial()).isTrue();
        assertThat(consulta.score()).isNull();
        assertThat(consulta.tieneCastigadas()).isFalse();
    }

    @Test
    void leeObligacionesCastigadasDelResumen() {
        var consulta = ClienteBuro.interpretar(json.readTree(
                "{\"idConsulta\":\"CON-MOCK-004\",\"score\":534,\"resumen\":{\"obligacionesCastigadas\":1}}"), 4);
        assertThat(consulta.exitosa()).isTrue();
        assertThat(consulta.tieneCastigadas()).isTrue();
    }

    @Test
    void generaElNumeroDeAutorizacionPorSolicitud() {
        assertThat(ClienteBuro.numeroAutorizacion(2026, 42)).isEqualTo("AUT-2026-000042");
    }

    @Test
    void distingueElBuroLentoDelCaido() throws IOException {
        var servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/", intercambio -> {
            try {
                Thread.sleep(700);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            intercambio.close();
        });
        servidor.start();
        var cliente = new ClienteBuro(RestClient.builder(), 200, false,
                "http://127.0.0.1:" + servidor.getAddress().getPort(), "BANCO_GRUPO_B");
        assertThat(cliente.consultar("1799999998", 1, 2026).informe(null, 650).estado()).isEqualTo("TIMEOUT");
        servidor.stop(0);
        assertThat(cliente.consultar("1799999998", 1, 2026).informe(null, 650).estado()).isEqualTo("ERROR");
    }

    @Test
    void sinScoreLaConsultaFalla() {
        var consulta = ClienteBuro.interpretar(json.readTree("{\"mensaje\":\"no encontrado\"}"), 3);
        assertThat(consulta.exitosa()).isFalse();
    }

    @Test
    void conservaElResumenYLasObligacionesParaElInforme() {
        var informe = ClienteBuro.interpretar(json.readTree("""
                {"idConsulta":"CON-1","fechaHoraConsulta":"2026-12-04T10:15:30-05:00","score":755,
                 "resumen":{"obligacionesVigentes":2,"obligacionesVencidas":0,"obligacionesCastigadas":0,
                            "montoTotalCastigado":0.00,"deudaTotal":7299.75},
                 "obligaciones":[
                   {"entidad":"COOPERATIVA_EJEMPLO","numeroOperacion":"CE-1","tipo":"CONSUMO","estado":"VIGENTE",
                    "saldoPendiente":2299.75,"diasMora":0,"montoCastigado":0.00},
                   {"entidad":"BANCO_GRUPO_B","numeroOperacion":"OP-2026-000001","tipo":"CONSUMO",
                    "estado":"VIGENTE","saldoPendiente":5000,"diasMora":0,"montoCastigado":0}]}
                """), 8).autorizada("AUT-2026-000008").informe(8, 650);

        assertThat(informe.estado()).isEqualTo("EXITOSA");
        assertThat(informe.score()).isEqualTo(755);
        assertThat(informe.scoreMinimo()).isEqualTo(650);
        assertThat(informe.numeroAutorizacion()).isEqualTo("AUT-2026-000008");
        assertThat(informe.fechaConsulta()).isEqualTo(OffsetDateTime.parse("2026-12-04T10:15:30-05:00"));
        assertThat(informe.resumen().obligacionesVigentes()).isEqualTo(2);
        assertThat(informe.resumen().deudaTotal()).isEqualByComparingTo("7299.75");
        assertThat(informe.obligaciones()).hasSize(2);
        assertThat(informe.obligaciones().get(1).entidad()).isEqualTo("BANCO_GRUPO_B");
        assertThat(informe.obligaciones().get(1).saldoPendiente()).isEqualByComparingTo("5000.00");
    }

    @Test
    void unDetalleInvalidoNoImpideUsarElScore() {
        var consulta = ClienteBuro.interpretar(json.readTree("""
                {"idConsulta":"CON-2","fechaHoraConsulta":"ayer","score":700,
                 "resumen":{"obligacionesVigentes":-1,"deudaTotal":"mucha"},
                 "obligaciones":["x",{"entidad":"%s","saldoPendiente":-5,"diasMora":2.5}]}
                """.formatted("E".repeat(150))), 9);
        var informe = consulta.informe(9, 650);

        assertThat(consulta.exitosa()).isTrue();
        assertThat(informe.score()).isEqualTo(700);
        assertThat(informe.resumen()).isNull();
        assertThat(informe.fechaConsulta()).isNotNull();
        assertThat(informe.obligaciones()).singleElement().satisfies(obligacion -> {
            assertThat(obligacion.entidad()).hasSize(100);
            assertThat(obligacion.saldoPendiente()).isNull();
            assertThat(obligacion.diasMora()).isNull();
        });
    }

    @Test
    void elInformeDeUnaConsultaFallidaNoTraeScore() {
        var informe = ConsultaBuro.fallida("DEADLINE_EXCEEDED").autorizada("AUT-2026-000003")
                .informe(3, 650);
        assertThat(informe.estado()).isEqualTo("TIMEOUT");
        assertThat(informe.score()).isNull();
        assertThat(informe.resumen()).isNull();
        assertThat(informe.obligaciones()).isEmpty();
    }
}
