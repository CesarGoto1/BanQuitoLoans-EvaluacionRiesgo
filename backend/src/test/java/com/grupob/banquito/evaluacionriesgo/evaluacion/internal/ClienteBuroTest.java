package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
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
        assertThat(ClienteBuro.numeroAutorizacion(42)).isEqualTo("AUT-BQ-000042");
    }

    @Test
    void sinScoreLaConsultaFalla() {
        var consulta = ClienteBuro.interpretar(json.readTree("{\"mensaje\":\"no encontrado\"}"), 3);
        assertThat(consulta.exitosa()).isFalse();
    }
}
