package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import com.grupob.banquito.evaluacionriesgo.evaluacion.DictamenRiesgo;
import com.grupob.banquito.evaluacionriesgo.evaluacion.EvaluacionService;
import com.grupob.banquito.evaluacionriesgo.evaluacion.InformeBuro;
import com.grupob.banquito.evaluacionriesgo.evaluacion.SolicitudEvaluacion;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class EvaluacionServiceImpl implements EvaluacionService {

    private final ClienteParametros parametros;
    private final ClienteBuro buro;
    private final ClienteCuentas cuentas;
    private final RegistroEvaluacion registro;
    private final EvaluacionRepository evaluaciones;
    private final ConsultaBuroRepository consultasBuro;

    EvaluacionServiceImpl(ClienteParametros parametros, ClienteBuro buro, ClienteCuentas cuentas,
                          RegistroEvaluacion registro, EvaluacionRepository evaluaciones,
                          ConsultaBuroRepository consultasBuro) {
        this.parametros = parametros;
        this.buro = buro;
        this.cuentas = cuentas;
        this.registro = registro;
        this.evaluaciones = evaluaciones;
        this.consultasBuro = consultasBuro;
    }

    @Override
    public DictamenRiesgo evaluar(SolicitudEvaluacion solicitud) {
        var reglas = parametros.vigentes(solicitud.fechaCorte());
        var historial = buro.consultar(solicitud.cedulaCliente(), solicitud.idSolicitud(),
                solicitud.fechaCorte().getYear());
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

    @Override
    @Transactional(readOnly = true)
    public Optional<InformeBuro> informeBuro(int idSolicitud) {
        return evaluaciones.findFirstByIdSolicitudOrderByIdEvaluacionRiesgoDesc(idSolicitud)
                .flatMap(evaluacion -> consultasBuro
                        .findFirstByIdEvaluacionOrderByIdConsultaBuroDesc(evaluacion.id())
                        .map(consulta -> consulta.informe(idSolicitud, evaluacion.cedulaCliente(),
                                evaluacion.scoreMinimo())));
    }
}
