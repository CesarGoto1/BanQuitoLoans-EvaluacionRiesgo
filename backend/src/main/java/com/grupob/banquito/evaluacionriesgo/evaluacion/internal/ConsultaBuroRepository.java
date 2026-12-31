package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import java.util.Optional;
import org.springframework.data.repository.Repository;

interface ConsultaBuroRepository extends Repository<ConsultaBuro, Integer> {

    Optional<ConsultaBuro> findFirstByIdEvaluacionOrderByIdConsultaBuroDesc(int idEvaluacion);
}
