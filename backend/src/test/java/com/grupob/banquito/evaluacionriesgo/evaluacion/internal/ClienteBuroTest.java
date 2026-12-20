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
    void sinScoreLaConsultaFalla() {
        var consulta = ClienteBuro.interpretar(json.readTree("{\"mensaje\":\"no encontrado\"}"), 3);
        assertThat(consulta.exitosa()).isFalse();
    }
}
