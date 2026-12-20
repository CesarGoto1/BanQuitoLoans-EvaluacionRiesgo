package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import com.grupob.banquito.evaluacionriesgo.evaluacion.DictamenRiesgo;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class RegistroEvaluacion {

    private final EvaluacionRepository evaluaciones;
    private final EntityManager entidades;

    RegistroEvaluacion(EvaluacionRepository evaluaciones, EntityManager entidades) {
        this.evaluaciones = evaluaciones;
        this.entidades = entidades;
    }

    @Transactional
    public DictamenRiesgo guardar(EvaluacionRiesgo evaluacion, HistorialCrediticio historial,
                                   ConsultaSaldoPromedio saldo) {
        evaluaciones.save(evaluacion);
        for (var consulta : historial.consultas()) {
            consulta.vincular(evaluacion.id());
            entidades.persist(consulta);
        }
        saldo.vincular(evaluacion.id());
        entidades.persist(saldo);
        return evaluacion.resultado();
    }
}
