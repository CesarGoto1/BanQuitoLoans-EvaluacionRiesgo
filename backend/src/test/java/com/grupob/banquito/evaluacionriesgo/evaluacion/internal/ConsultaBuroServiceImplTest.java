package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ConsultaBuroServiceImplTest {

    private static final String CEDULA = "1023745563";

    private final ClienteParametros parametros = mock(ClienteParametros.class);
    private final ClienteBuro buro = mock(ClienteBuro.class);
    private final ConsultaBuroRepository consultas = mock(ConsultaBuroRepository.class);
    private final EvaluacionRepository evaluaciones = mock(EvaluacionRepository.class);
    private final ConsultaBuroServiceImpl servicio =
            new ConsultaBuroServiceImpl(parametros, buro, consultas, evaluaciones);

    @BeforeEach
    void preparar() {
        when(parametros.vigentes(any())).thenReturn(new ReglasRiesgo(650, new BigDecimal("0.40"), new BigDecimal("0.30")));
        when(consultas.siguienteAutorizacion()).thenReturn(500001);
        when(consultas.save(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void consultaConUnaAutorizacionPropiaYGuardaQuienLaHizo() {
        when(buro.consultar(eq(CEDULA), eq(500001), anyInt()))
                .thenReturn(ConsultaBuro.exitosa("CON-9", 755, false).autorizada("AUT-2026-500001"));

        var informe = servicio.consultar(CEDULA, "1799999901");

        assertThat(informe.score()).isEqualTo(755);
        assertThat(informe.scoreMinimo()).isEqualTo(650);
        assertThat(informe.idSolicitud()).isNull();
        assertThat(informe.usuario()).isEqualTo("1799999901");
        assertThat(informe.numeroAutorizacion()).isEqualTo("AUT-2026-500001");
    }

    @Test
    void registraTambienLaConsultaQueElBuroNoRespondio() {
        when(buro.consultar(any(), anyInt(), anyInt())).thenReturn(ConsultaBuro.fallida("UNAVAILABLE"));

        assertThat(servicio.consultar(CEDULA, "1799999901").estado()).isEqualTo("ERROR");
        verify(consultas).save(any());
    }

    @Test
    void elHistorialUneConsultasDirectasYDeSolicitudes() {
        var directa = ConsultaBuro.exitosa("CON-9", 755, false).realizadaPor("1799999901");
        var deSolicitud = ConsultaBuro.exitosa("CON-1", 855, false);
        deSolicitud.vincular(3);
        var evaluacion = mock(EvaluacionRiesgo.class);
        when(evaluacion.id()).thenReturn(3);
        when(evaluacion.idSolicitud()).thenReturn(14);
        when(evaluacion.scoreMinimo()).thenReturn(650);
        when(consultas.findTop20ByCedulaClienteOrderByIdConsultaBuroDesc(CEDULA)).thenReturn(List.of(directa, deSolicitud));
        when(evaluaciones.findByIdEvaluacionRiesgoIn(List.of(3))).thenReturn(List.of(evaluacion));

        var historial = servicio.historial(CEDULA);

        assertThat(historial).extracting("score").containsExactly(755, 855);
        assertThat(historial).extracting("idSolicitud").containsExactly(null, 14);
        assertThat(historial).extracting("usuario").containsExactly("1799999901", null);
    }
}
