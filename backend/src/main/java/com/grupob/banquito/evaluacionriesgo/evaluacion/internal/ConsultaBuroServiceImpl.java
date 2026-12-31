package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import com.grupob.banquito.evaluacionriesgo.evaluacion.ConsultaBuroService;
import com.grupob.banquito.evaluacionriesgo.evaluacion.InformeBuro;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ConsultaBuroServiceImpl implements ConsultaBuroService {

    private static final ZoneId ZONA_ECUADOR = ZoneId.of("America/Guayaquil");

    private final ClienteParametros parametros;
    private final ClienteBuro buro;
    private final ConsultaBuroRepository consultas;
    private final EvaluacionRepository evaluaciones;

    ConsultaBuroServiceImpl(ClienteParametros parametros, ClienteBuro buro, ConsultaBuroRepository consultas,
                            EvaluacionRepository evaluaciones) {
        this.parametros = parametros;
        this.buro = buro;
        this.consultas = consultas;
        this.evaluaciones = evaluaciones;
    }

    @Override
    public InformeBuro consultar(String cedula, String analista) {
        var hoy = LocalDate.now(ZONA_ECUADOR);
        int scoreMinimo = parametros.vigentes(hoy).scoreMinimo();
        var consulta = buro.consultar(cedula, consultas.siguienteAutorizacion(), hoy.getYear()).realizadaPor(analista);
        return consultas.save(consulta).informe(null, scoreMinimo);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InformeBuro> historial(String cedula) {
        var encontradas = consultas.findTop20ByCedulaClienteOrderByIdConsultaBuroDesc(cedula);
        var ids = encontradas.stream().map(ConsultaBuro::idEvaluacion).filter(Objects::nonNull).toList();
        var porId = evaluaciones.findByIdEvaluacionRiesgoIn(ids).stream()
                .collect(Collectors.toMap(EvaluacionRiesgo::id, Function.identity()));
        return encontradas.stream().map(consulta -> {
            var evaluacion = consulta.idEvaluacion() == null ? null : porId.get(consulta.idEvaluacion());
            return evaluacion == null ? consulta.informe(null, null)
                    : consulta.informe(evaluacion.idSolicitud(), evaluacion.scoreMinimo());
        }).toList();
    }
}
