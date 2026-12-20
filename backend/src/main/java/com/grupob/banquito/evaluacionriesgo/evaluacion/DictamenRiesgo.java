package com.grupob.banquito.evaluacionriesgo.evaluacion;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record DictamenRiesgo(UUID uuidDictamen, int idSolicitud, String dictamen, String motivo,
                             OffsetDateTime fechaEvaluacion, OffsetDateTime vigenteHasta,
                             boolean cumpleCapacidad, boolean cumpleSaldo, boolean cumpleBuro,
                             BigDecimal limiteRemanente, BigDecimal limiteSaldoPromedio,
                             Integer scoreBuro) {
}
