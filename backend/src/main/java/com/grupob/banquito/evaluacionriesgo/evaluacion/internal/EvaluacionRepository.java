package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

interface EvaluacionRepository extends Repository<EvaluacionRiesgo, Integer> {

    EvaluacionRiesgo save(EvaluacionRiesgo evaluacion);

    Optional<EvaluacionRiesgo> findByUuidDictamenRiesgoAndIdSolicitud(UUID uuidDictamenRiesgo, int idSolicitud);

    Optional<EvaluacionRiesgo> findFirstByIdSolicitudOrderByIdEvaluacionRiesgoDesc(int idSolicitud);
}
