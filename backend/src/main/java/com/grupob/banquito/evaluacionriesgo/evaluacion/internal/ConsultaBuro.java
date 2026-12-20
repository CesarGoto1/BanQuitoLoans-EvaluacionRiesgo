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
    private String proveedor;
    private String idConsultaProveedor;
    private Integer score;
    private Boolean tieneCastigadas;
    private String estado;
    private String codigoError;
    private OffsetDateTime consultadaEn = OffsetDateTime.now();
    private String usuarioCreacion = "evaluacionriesgo";

    protected ConsultaBuro() {
    }


    static ConsultaBuro local(int idConsulta, int score, boolean castigadas) {
        if (idConsulta <= 0) {
            return fallida("BURO_B", "RESPUESTA_INVALIDA");
        }
        return resultado("BURO_B", Integer.toString(idConsulta), score, castigadas);
    }

    static ConsultaBuro resultado(String proveedor, String id, Integer score, boolean castigadas) {
        if (id == null || id.isBlank() || id.length() > 100 || (score != null && (score < 0 || score > 999))) {
            return fallida(proveedor, "RESPUESTA_INVALIDA");
        }
        var consulta = new ConsultaBuro();
        consulta.proveedor = proveedor;
        consulta.idConsultaProveedor = id;
        consulta.score = score;
        consulta.tieneCastigadas = castigadas;
        consulta.estado = "EXITOSA";
        return consulta;
    }

    static ConsultaBuro fallida(String proveedor, String codigo) {
        var consulta = new ConsultaBuro();
        consulta.proveedor = proveedor;
        consulta.estado = "DEADLINE_EXCEEDED".equals(codigo) ? "TIMEOUT" : "ERROR";
        consulta.codigoError = codigo;
        return consulta;
    }

    void vincular(int idEvaluacion) {
        this.idEvaluacion = idEvaluacion;
    }

    boolean completa() {
        return "EXITOSA".equals(estado) && score != null && tieneCastigadas != null;
    }

    boolean scoreInsuficiente(int minimo) {
        return score != null && score < minimo;
    }

    boolean tieneCastigadas() {
        return Boolean.TRUE.equals(tieneCastigadas);
    }

    String proveedor() {
        return proveedor;
    }
}
