package com.grupob.banquito.evaluacionriesgo.evaluacion;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record InformeBuro(Integer idSolicitud, String usuario, String identificacion, String estado, String idConsulta,
                          String numeroAutorizacion, OffsetDateTime fechaConsulta, Integer score, Integer scoreMinimo,
                          Resumen resumen, List<Obligacion> obligaciones) {

    public record Resumen(int obligacionesVigentes, int obligacionesVencidas, int obligacionesCastigadas,
                          BigDecimal montoTotalCastigado, BigDecimal deudaTotal) {
    }

    public record Obligacion(String entidad, String numeroOperacion, String tipo, String estado,
                             BigDecimal saldoPendiente, Integer diasMora, BigDecimal montoCastigado) {
    }
}
