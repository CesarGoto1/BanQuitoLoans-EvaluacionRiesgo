package com.grupob.banquito.evaluacionriesgo.evaluacion;

import java.util.Optional;
import java.util.UUID;

public interface EvaluacionService {

    DictamenRiesgo evaluar(SolicitudEvaluacion solicitud);

    Optional<DictamenRiesgo> consultar(UUID uuidDictamen, int idSolicitud);

    Optional<InformeBuro> informeBuro(int idSolicitud);
}
