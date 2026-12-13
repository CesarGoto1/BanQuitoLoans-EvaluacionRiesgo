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
    public DictamenRiesgo guardar(EvaluacionRiesgo evaluacion, ConsultaBuro buro, ConsultaSaldoPromedio saldo) {
        evaluaciones.save(evaluacion);
        buro.vincular(evaluacion.id());
        saldo.vincular(evaluacion.id());
        entidades.persist(buro);
        entidades.persist(saldo);
        return evaluacion.resultado();
    }
}
