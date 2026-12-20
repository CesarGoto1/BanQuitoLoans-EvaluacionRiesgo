package com.grupob.banquito.evaluacionriesgo.evaluacion;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SolicitudEvaluacion(int idSolicitud, int idCliente, String cedulaCliente, BigDecimal monto,
                                  int plazoMeses, BigDecimal cuotaProyectada, BigDecimal teaAplicada,
                                  BigDecimal ingresosMensuales, BigDecimal gastosMensuales, LocalDate fechaCorte,
                                  String numeroAutorizacion) {

    public SolicitudEvaluacion {
        if (idSolicitud <= 0 || idCliente <= 0 || plazoMeses <= 0 || fechaCorte == null
                || cedulaCliente == null || !cedulaCliente.matches("[0-9]{10}")) {
            throw new IllegalArgumentException("Verifique la solicitud, el cliente, la cédula, el plazo y la fecha.");
        }
        if (numeroAutorizacion == null || numeroAutorizacion.isBlank() || numeroAutorizacion.length() > 60
                || numeroAutorizacion.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Se requiere la autorización del titular de hasta 60 caracteres.");
        }
        numeroAutorizacion = numeroAutorizacion.strip();
        validarDinero(monto);
        validarDinero(cuotaProyectada);
        validarDinero(ingresosMensuales);
        validarDinero(gastosMensuales);
        if (monto.signum() == 0 || cuotaProyectada.signum() == 0) {
            throw new IllegalArgumentException("El monto y la cuota deben ser positivos.");
        }
        if (teaAplicada == null || teaAplicada.scale() > 4 || teaAplicada.signum() < 0
                || teaAplicada.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("La TEA debe ser una fracción entre 0 y 1 de hasta cuatro decimales.");
        }
    }

    private static void validarDinero(BigDecimal valor) {
        if (valor == null || valor.signum() < 0 || valor.scale() > 2 || valor.precision() - valor.scale() > 8) {
            throw new IllegalArgumentException("Importe inválido. Use hasta ocho enteros y dos decimales.");
        }
    }
}
