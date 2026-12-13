package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import com.grupob.banquito.evaluacionriesgo.evaluacion.ParametrosNoDisponiblesException;
import java.math.BigDecimal;
import java.math.RoundingMode;

record ReglasRiesgo(int scoreMinimo, BigDecimal factorRemanente, BigDecimal factorSaldo) {

    ReglasRiesgo {
        if (scoreMinimo < 0 || scoreMinimo > 999 || !fraccionValida(factorRemanente) || !fraccionValida(factorSaldo)) {
            throw new ParametrosNoDisponiblesException();
        }
    }

    private static boolean fraccionValida(BigDecimal valor) {
        return valor != null && valor.signum() > 0 && valor.compareTo(BigDecimal.ONE) <= 0
                && valor.stripTrailingZeros().scale() <= 4;
    }

    Resultado evaluar(BigDecimal remanente, BigDecimal cuota, ConsultaBuro buro, ConsultaSaldoPromedio saldo) {
        BigDecimal limiteRemanente = remanente.max(BigDecimal.ZERO).multiply(factorRemanente)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal limiteSaldo = saldo.exitosa()
                ? saldo.promedio().multiply(factorSaldo).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2);

        boolean capacidad = remanente.signum() > 0 && cuota.compareTo(limiteRemanente) <= 0;
        boolean liquidez = saldo.exitosa() && cuota.compareTo(limiteSaldo) <= 0;
        boolean historial = buro.exitosa() && buro.score() >= scoreMinimo && !buro.tieneCastigadas();

        String motivo = motivoRechazo(capacidad, buro, saldo, liquidez);
        if (motivo != null) {
            return new Resultado("NO_APTO", motivo, capacidad, liquidez, historial, limiteRemanente, limiteSaldo);
        }
        if (!buro.exitosa() || !saldo.exitosa()) {
            return new Resultado("INDETERMINADO", "Evidencia incompleta de Buró o Cuentas.",
                    capacidad, liquidez, historial, limiteRemanente, limiteSaldo);
        }
        return new Resultado("APTO", "Cumple las tres reglas de admisión.",
                capacidad, liquidez, historial, limiteRemanente, limiteSaldo);
    }

    private String motivoRechazo(boolean capacidad, ConsultaBuro buro, ConsultaSaldoPromedio saldo, boolean liquidez) {
        if (buro.exitosa() && buro.tieneCastigadas()) {
            return "Existen obligaciones castigadas.";
        }
        if (buro.exitosa() && buro.score() < scoreMinimo) {
            return "Score inferior al mínimo vigente.";
        }
        if (!capacidad) {
            return "Remanente no positivo o cuota superior a la capacidad de pago.";
        }
        if (saldo.exitosa() && !liquidez) {
            return "La cuota supera el límite del saldo promedio.";
        }
        return null;
    }

    record Resultado(String dictamen, String motivo, boolean capacidad, boolean saldo, boolean buro,
                     BigDecimal limiteRemanente, BigDecimal limiteSaldo) {
    }
}
