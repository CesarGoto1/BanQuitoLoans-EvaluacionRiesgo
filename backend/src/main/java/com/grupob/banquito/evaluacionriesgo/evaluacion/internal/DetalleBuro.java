package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import com.grupob.banquito.evaluacionriesgo.evaluacion.InformeBuro;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.JsonNode;

record DetalleBuro(OffsetDateTime fechaProveedor, InformeBuro.Resumen resumen,
                   List<InformeBuro.Obligacion> obligaciones) {

    private static final BigDecimal MONTO_MAXIMO = new BigDecimal("9999999999.99");

    static DetalleBuro leer(JsonNode respuesta) {
        return new DetalleBuro(fecha(respuesta.get("fechaHoraConsulta")), resumen(respuesta.get("resumen")),
                obligaciones(respuesta.get("obligaciones")));
    }

    private static InformeBuro.Resumen resumen(JsonNode nodo) {
        if (nodo == null || !nodo.isObject()) {
            return null;
        }
        var vigentes = entero(nodo.get("obligacionesVigentes"));
        var vencidas = entero(nodo.get("obligacionesVencidas"));
        var castigadas = entero(nodo.get("obligacionesCastigadas"));
        var castigado = monto(nodo.get("montoTotalCastigado"));
        var deuda = monto(nodo.get("deudaTotal"));
        if (vigentes == null || vencidas == null || castigadas == null || castigado == null || deuda == null) {
            return null;
        }
        return new InformeBuro.Resumen(vigentes, vencidas, castigadas, castigado, deuda);
    }

    private static List<InformeBuro.Obligacion> obligaciones(JsonNode nodos) {
        var lista = new ArrayList<InformeBuro.Obligacion>();
        if (nodos != null && nodos.isArray()) {
            for (var nodo : nodos) {
                if (nodo.isObject()) {
                    lista.add(new InformeBuro.Obligacion(texto(nodo.get("entidad"), 100),
                            texto(nodo.get("numeroOperacion"), 50), texto(nodo.get("tipo"), 30),
                            texto(nodo.get("estado"), 20), monto(nodo.get("saldoPendiente")),
                            entero(nodo.get("diasMora")), monto(nodo.get("montoCastigado"))));
                }
            }
        }
        return List.copyOf(lista);
    }

    private static String texto(JsonNode nodo, int maximo) {
        if (nodo == null || !nodo.isValueNode() || nodo.isNull()) {
            return null;
        }
        String valor = nodo.asString().strip();
        return valor.length() <= maximo ? valor : valor.substring(0, maximo);
    }

    private static Integer entero(JsonNode nodo) {
        return nodo != null && nodo.isIntegralNumber() && nodo.canConvertToInt() && nodo.asInt() >= 0
                ? nodo.asInt() : null;
    }

    private static BigDecimal monto(JsonNode nodo) {
        if (nodo == null || !nodo.isNumber()) {
            return null;
        }
        BigDecimal valor = nodo.decimalValue().setScale(2, RoundingMode.HALF_UP);
        return valor.signum() >= 0 && valor.compareTo(MONTO_MAXIMO) <= 0 ? valor : null;
    }

    private static OffsetDateTime fecha(JsonNode nodo) {
        if (nodo == null || !nodo.isString()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(nodo.asString());
        } catch (DateTimeParseException ex) {
            return null;
        }
    }
}
