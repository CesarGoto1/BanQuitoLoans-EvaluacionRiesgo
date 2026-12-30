package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

@Entity
@Table(name = "consultasBuro")
class ConsultaBuro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idConsultaBuro;
    private int idEvaluacion;
    private String idConsultaProveedor;
    private String numeroAutorizacion;
    private Integer score;
    private Boolean tieneCastigadas;
    private String estado;
    private String codigoError;
    private OffsetDateTime consultadaEn = OffsetDateTime.now();
    private String usuarioCreacion = "evaluacionriesgo";

    protected ConsultaBuro() {
    }

    static ConsultaBuro exitosa(int idConsulta, Integer score, boolean castigadas) {
        if (idConsulta <= 0) {
            return fallida("RESPUESTA_INVALIDA");
        }
        return exitosa(Integer.toString(idConsulta), score, castigadas);
    }

    static ConsultaBuro exitosa(String idConsulta, Integer score, boolean castigadas) {
        if (idConsulta == null || idConsulta.isBlank() || idConsulta.length() > 100
                || (score != null && (score < 0 || score > 999))) {
            return fallida("RESPUESTA_INVALIDA");
        }
        ConsultaBuro consulta = new ConsultaBuro();
        consulta.idConsultaProveedor = idConsulta;
        consulta.score = score;
        consulta.tieneCastigadas = castigadas;
        consulta.estado = "EXITOSA";
        return consulta;
    }

    static ConsultaBuro fallida(String codigo) {
        ConsultaBuro consulta = new ConsultaBuro();
        consulta.estado = "DEADLINE_EXCEEDED".equals(codigo) ? "TIMEOUT" : "ERROR";
        consulta.codigoError = codigo;
        return consulta;
    }

    ConsultaBuro autorizada(String numeroAutorizacion) {
        this.numeroAutorizacion = numeroAutorizacion;
        return this;
    }

    void vincular(int idEvaluacion) {
        this.idEvaluacion = idEvaluacion;
    }

    boolean exitosa() {
        return "EXITOSA".equals(estado);
    }

    boolean sinHistorial() {
        return exitosa() && score == null;
    }

    Integer score() {
        return score;
    }

    boolean tieneCastigadas() {
        return Boolean.TRUE.equals(tieneCastigadas);
    }

    String numeroAutorizacion() {
        return numeroAutorizacion;
    }
}
