package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import com.grupob.banquito.evaluacionriesgo.evaluacion.DictamenRiesgo;
import com.grupob.banquito.evaluacionriesgo.evaluacion.SolicitudEvaluacion;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Entity
@Table(name = "evaluacionesRiesgo")
class EvaluacionRiesgo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idEvaluacionRiesgo;
    private int idSolicitud;
    private String cedulaCliente;
    private BigDecimal monto;
    private int plazoMeses;
    private BigDecimal cuotaProyectada;
    private BigDecimal teaAplicada;
    private BigDecimal remanenteMensual;
    private BigDecimal limiteRemanente;
    private BigDecimal limiteSaldoPromedio;
    private boolean cumpleCapacidad;
    private boolean cumpleSaldo;
    private boolean cumpleBuro;
    private String dictamen;
    private String motivo;
    private int reglaScoreMinimo;
    private BigDecimal reglaRemanente;
    private BigDecimal reglaSaldoPromedio;
    private OffsetDateTime fechaEvaluacion;
    private UUID uuidDictamenRiesgo;
    private OffsetDateTime vigenteHasta;
    private String usuarioCreacion;
    @Transient
    private Integer scoreBuro;

    protected EvaluacionRiesgo() {
    }

    EvaluacionRiesgo(SolicitudEvaluacion solicitud, ReglasRiesgo reglas, ConsultaBuro buro, ConsultaSaldoPromedio saldo) {
        idSolicitud = solicitud.idSolicitud();
        cedulaCliente = solicitud.cedulaCliente();
        monto = solicitud.monto();
        plazoMeses = solicitud.plazoMeses();
        cuotaProyectada = solicitud.cuotaProyectada();
        teaAplicada = solicitud.teaAplicada();
        remanenteMensual = solicitud.ingresosMensuales().subtract(solicitud.gastosMensuales());
        reglaScoreMinimo = reglas.scoreMinimo();
        reglaRemanente = reglas.factorRemanente();
        reglaSaldoPromedio = reglas.factorSaldo();
        var resultado = reglas.evaluar(remanenteMensual, cuotaProyectada, buro, saldo);
        limiteRemanente = resultado.limiteRemanente();
        limiteSaldoPromedio = resultado.limiteSaldo();
        cumpleCapacidad = resultado.capacidad();
        cumpleSaldo = resultado.saldo();
        cumpleBuro = resultado.buro();
        scoreBuro = buro.exitosa() ? buro.score() : null;
        dictamen = resultado.dictamen();
        motivo = resultado.motivo();
        fechaEvaluacion = OffsetDateTime.now().truncatedTo(ChronoUnit.MICROS);
        uuidDictamenRiesgo = UUID.randomUUID();
        usuarioCreacion = "evaluacionriesgo";
    }

    int id() {
        return idEvaluacionRiesgo;
    }

    String cedulaCliente() {
        return cedulaCliente;
    }

    int scoreMinimo() {
        return reglaScoreMinimo;
    }

    DictamenRiesgo resultado() {
        return new DictamenRiesgo(uuidDictamenRiesgo, idSolicitud, dictamen, motivo, fechaEvaluacion,
                vigenteHasta, cumpleCapacidad, cumpleSaldo, cumpleBuro, limiteRemanente, limiteSaldoPromedio, scoreBuro);
    }
}
