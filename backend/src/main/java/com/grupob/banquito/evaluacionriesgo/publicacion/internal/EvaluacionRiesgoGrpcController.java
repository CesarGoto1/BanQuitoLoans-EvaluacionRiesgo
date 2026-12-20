package com.grupob.banquito.evaluacionriesgo.publicacion.internal;

import com.grupob.banquito.evaluacionriesgo.evaluacion.DictamenRiesgo;
import com.grupob.banquito.evaluacionriesgo.evaluacion.EvaluacionService;
import com.grupob.banquito.evaluacionriesgo.evaluacion.ParametrosNoDisponiblesException;
import com.grupob.banquito.evaluacionriesgo.evaluacion.SolicitudEvaluacion;
import com.grupob.banquito.evaluacionriesgo.grpc.EvaluacionRiesgoGrpc;
import com.grupob.banquito.evaluacionriesgo.grpc.PeticionDictamen;
import com.grupob.banquito.evaluacionriesgo.grpc.PeticionEvaluacion;
import com.grupob.banquito.evaluacionriesgo.grpc.RespuestaDictamen;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.dao.DataAccessException;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
class EvaluacionRiesgoGrpcController extends EvaluacionRiesgoGrpc.EvaluacionRiesgoImplBase {

    private final EvaluacionService evaluaciones;

    EvaluacionRiesgoGrpcController(EvaluacionService evaluaciones) {
        this.evaluaciones = evaluaciones;
    }

    @Override
    public void evaluar(PeticionEvaluacion peticion, StreamObserver<RespuestaDictamen> respuesta) {
        responder(respuesta, () -> Optional.of(evaluaciones.evaluar(convertir(peticion))));
    }

    @Override
    public void consultarDictamen(PeticionDictamen peticion, StreamObserver<RespuestaDictamen> respuesta) {
        responder(respuesta, () -> {
            if (peticion.getIdSolicitud() <= 0 || peticion.getUuidDictamen().length() != 36) {
                throw new IllegalArgumentException();
            }
            return evaluaciones.consultar(UUID.fromString(peticion.getUuidDictamen()), peticion.getIdSolicitud());
        });
    }

    private SolicitudEvaluacion convertir(PeticionEvaluacion peticion) {
        return new SolicitudEvaluacion(peticion.getIdSolicitud(), peticion.getIdCliente(), peticion.getCedulaCliente(),
                decimal(peticion.getMonto()), peticion.getPlazoMeses(), decimal(peticion.getCuotaProyectada()),
                decimal(peticion.getTeaAplicada()), decimal(peticion.getIngresosMensuales()),
                decimal(peticion.getGastosMensuales()), LocalDate.parse(peticion.getFechaCorte()));
    }

    private BigDecimal decimal(String valor) {
        if (!valor.matches("[0-9]{1,8}([.][0-9]{1,4})?")) {
            throw new IllegalArgumentException();
        }
        return new BigDecimal(valor);
    }

    private void responder(StreamObserver<RespuestaDictamen> respuesta, Supplier<Optional<DictamenRiesgo>> accion) {
        try {
            var resultado = accion.get();
            if (resultado.isEmpty()) {
                respuesta.onError(Status.NOT_FOUND.withDescription("Dictamen no encontrado.").asRuntimeException());
                return;
            }
            respuesta.onNext(mensaje(resultado.orElseThrow()));
            respuesta.onCompleted();
        } catch (IllegalArgumentException | DateTimeParseException ex) {
            respuesta.onError(Status.INVALID_ARGUMENT.withDescription("Datos de evaluación inválidos.").asRuntimeException());
        } catch (ParametrosNoDisponiblesException | DataAccessException ex) {
            respuesta.onError(Status.UNAVAILABLE.withDescription("Evaluación no disponible.").asRuntimeException());
        }
    }

    private RespuestaDictamen mensaje(DictamenRiesgo resultado) {
        var respuesta = RespuestaDictamen.newBuilder()
                .setUuidDictamen(resultado.uuidDictamen().toString())
                .setIdSolicitud(resultado.idSolicitud())
                .setDictamen(resultado.dictamen())
                .setMotivo(resultado.motivo())
                .setFechaEvaluacion(resultado.fechaEvaluacion().toInstant().toString())
                .setCumpleCapacidad(resultado.cumpleCapacidad())
                .setCumpleSaldo(resultado.cumpleSaldo())
                .setCumpleBuro(resultado.cumpleBuro())
                .setLimiteRemanente(resultado.limiteRemanente().toPlainString())
                .setLimiteSaldoPromedio(resultado.limiteSaldoPromedio().toPlainString());
        if (resultado.scoreBuro() != null) {
            respuesta.setScoreBuro(resultado.scoreBuro());
        }
        if (resultado.vigenteHasta() != null) {
            respuesta.setVigenteHasta(resultado.vigenteHasta().toInstant().toString());
        }
        return respuesta.build();
    }
}
