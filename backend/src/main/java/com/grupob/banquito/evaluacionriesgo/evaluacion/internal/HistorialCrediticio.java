package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import java.util.List;

record HistorialCrediticio(ConsultaBuro local, ConsultaBuro andesScore) {

    List<ConsultaBuro> consultas() {
        return List.of(local, andesScore);
    }

    boolean completo() {
        return local.completa() && andesScore.completa();
    }

    String motivoRechazo(int minimo) {
        for (var consulta : consultas()) {
            if (consulta.tieneCastigadas()) {
                return "Existen obligaciones castigadas en " + consulta.proveedor() + ".";
            }
            if (consulta.scoreInsuficiente(minimo)) {
                return "Score inferior al mínimo vigente en " + consulta.proveedor() + ".";
            }
        }
        return null;
    }
}
