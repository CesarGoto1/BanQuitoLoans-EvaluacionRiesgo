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
    private final ConsultaBuro local = ConsultaBuro.local(1, 650, false);
    private final ConsultaBuro externo = ConsultaBuro.resultado("ANDESSCORE", "CON-001", 650, false);
    private final HistorialCrediticio historial = new HistorialCrediticio(local, externo);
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
        var buro = ConsultaBuro.local(1, score, castigos);
        assertEquals(esperado, reglas.evaluar(remanente, cuota, new HistorialCrediticio(buro, externo), saldo).dictamen());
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
        var sinBuro = ConsultaBuro.fallida("BURO_B", "NOT_FOUND");
        assertEquals("INDETERMINADO", reglas.evaluar(BigDecimal.TEN, BigDecimal.ONE, historial, sinSaldo).dictamen());
        assertEquals("INDETERMINADO", reglas.evaluar(BigDecimal.TEN, BigDecimal.ONE, new HistorialCrediticio(sinBuro, externo), saldo).dictamen());
        assertEquals("NO_APTO", reglas.evaluar(BigDecimal.TEN, BigDecimal.ONE,
                new HistorialCrediticio(ConsultaBuro.local(1, 400, false), externo), sinSaldo).dictamen());
    }

    @Test
    void distingueSaldoCeroDeFaltaDeEvidencia() {
        var cero = ConsultaSaldoPromedio.exitosa(fecha, BigDecimal.ZERO);
        var sinDatos = ConsultaSaldoPromedio.fallida(fecha, false);
        assertEquals("NO_APTO", reglas.evaluar(BigDecimal.TEN, BigDecimal.ONE, historial, cero).dictamen());
        assertEquals("INDETERMINADO", reglas.evaluar(BigDecimal.TEN, BigDecimal.ONE, historial, sinDatos).dictamen());
    }

    @Test
    void unScoreFueraDeRangoNoEsEvidenciaValida() {
        assertEquals("INDETERMINADO", reglas.evaluar(BigDecimal.TEN, BigDecimal.ONE,
                new HistorialCrediticio(ConsultaBuro.local(1, 1000, false), externo), saldo).dictamen());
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

    @ParameterizedTest
    @CsvSource({"650,false,APTO", "649,false,NO_APTO", "999,true,NO_APTO",
            ",false,INDETERMINADO", ",true,NO_APTO", "1000,false,INDETERMINADO"})
    void evaluaElSegundoBuro(Integer score, boolean castigos, String dictamen) {
        var andes = ConsultaBuro.resultado("ANDESSCORE", "CON-002", score, castigos);
        var evidencia = new HistorialCrediticio(local, andes);
        assertEquals(dictamen, reglas.evaluar(BigDecimal.TEN, BigDecimal.ONE, evidencia, saldo).dictamen());
    }

    @Test
    void elRechazoConfirmadoPrevaleceAunqueFalleUnProveedor() {
        var fallo = ConsultaBuro.fallida("ANDESSCORE", "DEADLINE_EXCEEDED");
        var insuficiente = ConsultaBuro.local(1, 649, false);
        assertEquals("NO_APTO", reglas.evaluar(BigDecimal.TEN, BigDecimal.ONE,
                new HistorialCrediticio(insuficiente, fallo), saldo).dictamen());
        assertEquals("INDETERMINADO", reglas.evaluar(BigDecimal.TEN, BigDecimal.ONE,
                new HistorialCrediticio(local, fallo), saldo).dictamen());
    }
}
