package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import com.grupob.banquito.evaluacionriesgo.evaluacion.DictamenRiesgo;
import com.grupob.banquito.evaluacionriesgo.evaluacion.EvaluacionService;
import com.grupob.banquito.evaluacionriesgo.evaluacion.SolicitudEvaluacion;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class EvaluacionServiceImpl implements EvaluacionService {

    private final ClienteParametros parametros;
    private final ClienteBuro buro;
    private final ClienteAndesScore andesScore;
    private final ClienteCuentas cuentas;
    private final RegistroEvaluacion registro;
    private final EvaluacionRepository evaluaciones;

    EvaluacionServiceImpl(ClienteParametros parametros, ClienteBuro buro, ClienteAndesScore andesScore,
                          ClienteCuentas cuentas,
                          RegistroEvaluacion registro, EvaluacionRepository evaluaciones) {
        this.parametros = parametros;
        this.buro = buro;
        this.andesScore = andesScore;
        this.cuentas = cuentas;
        this.registro = registro;
        this.evaluaciones = evaluaciones;
    }

    @Override
    public DictamenRiesgo evaluar(SolicitudEvaluacion solicitud) {
        var reglas = parametros.vigentes(solicitud.fechaCorte());
        var local = buro.consultar(solicitud.cedulaCliente(), solicitud.idSolicitud());
        var externo = andesScore.consultar(solicitud.cedulaCliente(), solicitud.numeroAutorizacion());
        var historial = new HistorialCrediticio(local, externo);
        var saldo = cuentas.consultar(solicitud.cedulaCliente(), solicitud.fechaCorte());
        var evaluacion = new EvaluacionRiesgo(solicitud, reglas, historial, saldo);
        return registro.guardar(evaluacion, historial, saldo);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DictamenRiesgo> consultar(UUID uuidDictamen, int idSolicitud) {
        return evaluaciones.findByUuidDictamenRiesgoAndIdSolicitud(uuidDictamen, idSolicitud)
                .map(EvaluacionRiesgo::resultado);
    }
}
