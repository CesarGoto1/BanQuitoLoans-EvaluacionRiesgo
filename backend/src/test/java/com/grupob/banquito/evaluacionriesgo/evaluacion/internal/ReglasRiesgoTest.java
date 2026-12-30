package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.grupob.banquito.evaluacionriesgo.evaluacion.ParametrosNoDisponiblesException;
import com.grupob.banquito.parametrizacion.grpc.ValorParametro;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ReglasRiesgoTest {

    private final ReglasRiesgo reglas = new ReglasRiesgo(650, new BigDecimal("0.40"), new BigDecimal("0.30"));
    private final LocalDate fecha = LocalDate.of(2026, 12, 12);
    private final ConsultaBuro historial = ConsultaBuro.exitosa(1, 650, false);
    private final ConsultaSaldoPromedio saldo = ConsultaSaldoPromedio.exitosa(fecha, new BigDecimal("1000.00"));

    @ParameterizedTest
    @CsvSource({
            "750.00,300.00,650,false,APTO",
            "750.00,300.00,649,false,NO_APTO",
            "750.00,300.00,999,true,NO_APTO",
            "749.98,300.00,999,false,NO_APTO",
            "1000.00,300.01,999,false,NO_APTO",
            "0,1.00,900,false,NO_APTO",
            "-1,1.00,900,false,NO_APTO"
    })
    void verificaLosLimites(BigDecimal remanente, BigDecimal cuota, int score, boolean castigos, String esperado) {
        var buro = ConsultaBuro.exitosa(1, score, castigos);
        assertEquals(esperado, reglas.evaluar(remanente, cuota, buro, saldo).dictamen());
    }

    @Test
    void redondeaElMedioCentavoHaciaArriba() {
        var resultado = reglas.evaluar(BigDecimal.TEN, new BigDecimal("0.02"), historial,
                ConsultaSaldoPromedio.exitosa(fecha, new BigDecimal("0.05")));
        assertEquals(new BigDecimal("0.02"), resultado.limiteSaldo());
        assertEquals("APTO", resultado.dictamen());
    }

    @Test
    void noApruebaConDatosIncompletos() {
        var sinSaldo = ConsultaSaldoPromedio.fallida(fecha, true);
        var sinBuro = ConsultaBuro.fallida("NOT_FOUND");
        assertEquals("INDETERMINADO", reglas.evaluar(BigDecimal.TEN, BigDecimal.ONE, historial, sinSaldo).dictamen());
        assertEquals("INDETERMINADO", reglas.evaluar(BigDecimal.TEN, BigDecimal.ONE, sinBuro, saldo).dictamen());
        assertEquals("NO_APTO", reglas.evaluar(BigDecimal.TEN, BigDecimal.ONE,
                ConsultaBuro.exitosa(1, 400, false), sinSaldo).dictamen());
    }

    @Test
    void sinHistorialEnElBuroVaARevisionManual() {
        var sinHistorial = ConsultaBuro.exitosa(1, null, false);
        var resultado = reglas.evaluar(new BigDecimal("750.00"), new BigDecimal("300.00"), sinHistorial, saldo);
        assertEquals("REVISION_MANUAL", resultado.dictamen());
        assertEquals(false, resultado.buro());
    }

    @Test
    void sinHistorialPeroSinCapacidadSeRechaza() {
        var sinHistorial = ConsultaBuro.exitosa(1, null, false);
        assertEquals("NO_APTO", reglas.evaluar(new BigDecimal("100.00"), new BigDecimal("300.00"), sinHistorial, saldo)
                .dictamen());
    }

    @Test
    void sinHistorialConCastigadasSeRechaza() {
        var sinHistorial = ConsultaBuro.exitosa(1, null, true);
        assertEquals("NO_APTO", reglas.evaluar(new BigDecimal("750.00"), new BigDecimal("300.00"), sinHistorial, saldo)
                .dictamen());
    }

    @Test
    void buroNoDisponibleQuedaIndeterminado() {
        var resultado = reglas.evaluar(new BigDecimal("750.00"), new BigDecimal("300.00"),
                ConsultaBuro.fallida("HTTP_503"), saldo);
        assertEquals("INDETERMINADO", resultado.dictamen());
    }

    @Test
    void unScoreFueraDeRangoNoEsEvidenciaValida() {
        assertEquals("INDETERMINADO", reglas.evaluar(BigDecimal.TEN, BigDecimal.ONE,
                ConsultaBuro.exitosa(1, 1000, false), saldo).dictamen());
    }

    @Test
    void leeParametrosPorCodigoSinDependerDelOrden() {
        var valores = List.of(valor("PAR-18", "30", "PORCENTAJE"), valor("PAR-09", "0.40", "FRACCION"),
                valor("PAR-17", "700", "PUNTOS"));
        var configuracion = ClienteParametros.convertir(valores);
        assertEquals(700, configuracion.scoreMinimo());
        assertEquals(new BigDecimal("0.30"), configuracion.factorSaldo());
        assertEquals("NO_APTO", configuracion.evaluar(BigDecimal.TEN, BigDecimal.ONE, historial, saldo).dictamen());
    }

    @Test
    void noUsaReglasPorDefectoSiFaltanParametros() {
        assertThrows(ParametrosNoDisponiblesException.class, () -> ClienteParametros.convertir(List.of()));
        assertThrows(ParametrosNoDisponiblesException.class, () ->
                new ReglasRiesgo(650, new BigDecimal("40"), BigDecimal.ONE));
    }

    private ValorParametro valor(String codigo, String valor, String unidad) {
        return ValorParametro.newBuilder().setCodigo(codigo).setValorNumerico(valor).setUnidad(unidad).build();
    }
}
