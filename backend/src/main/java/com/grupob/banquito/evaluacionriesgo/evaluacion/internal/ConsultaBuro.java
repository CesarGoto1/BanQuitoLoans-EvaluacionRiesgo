package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import com.grupob.banquito.evaluacionriesgo.evaluacion.InformeBuro;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "consultasBuro")
class ConsultaBuro {

    private static final String USUARIO_SERVICIO = "evaluacionriesgo";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idConsultaBuro;
    private Integer idEvaluacion;
    private String cedulaCliente;
    private String idConsultaProveedor;
    private String numeroAutorizacion;
    private Integer score;
    private Boolean tieneCastigadas;
    private String estado;
    private String codigoError;
    private OffsetDateTime consultadaEn = OffsetDateTime.now();
    private OffsetDateTime fechaProveedor;
    private Integer obligacionesVigentes;
    private Integer obligacionesVencidas;
    private Integer obligacionesCastigadas;
    private BigDecimal montoTotalCastigado;
    private BigDecimal deudaTotal;
    @OneToMany(mappedBy = "consulta", cascade = CascadeType.PERSIST)
    @OrderBy("idObligacionBuro")
    private List<ObligacionBuro> obligaciones = new ArrayList<>();
    private String usuarioCreacion = USUARIO_SERVICIO;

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

    ConsultaBuro delCliente(String cedula) {
        this.cedulaCliente = cedula;
        return this;
    }

    ConsultaBuro realizadaPor(String analista) {
        this.usuarioCreacion = analista;
        return this;
    }

    Integer idEvaluacion() {
        return idEvaluacion;
    }

    ConsultaBuro detallada(DetalleBuro detalle) {
        if (!exitosa()) {
            return this;
        }
        fechaProveedor = detalle.fechaProveedor();
        var resumen = detalle.resumen();
        if (resumen != null) {
            obligacionesVigentes = resumen.obligacionesVigentes();
            obligacionesVencidas = resumen.obligacionesVencidas();
            obligacionesCastigadas = resumen.obligacionesCastigadas();
            montoTotalCastigado = resumen.montoTotalCastigado();
            deudaTotal = resumen.deudaTotal();
        }
        detalle.obligaciones().forEach(datos -> obligaciones.add(new ObligacionBuro(this, datos)));
        return this;
    }

    InformeBuro informe(Integer idSolicitud, Integer scoreMinimo) {
        var resumen = deudaTotal == null ? null : new InformeBuro.Resumen(obligacionesVigentes,
                obligacionesVencidas, obligacionesCastigadas, montoTotalCastigado, deudaTotal);
        return new InformeBuro(idSolicitud, USUARIO_SERVICIO.equals(usuarioCreacion) ? null : usuarioCreacion,
                cedulaCliente, estado, idConsultaProveedor, numeroAutorizacion,
                fechaProveedor != null ? fechaProveedor : consultadaEn, score, scoreMinimo, resumen,
                obligaciones.stream().map(ObligacionBuro::datos).toList());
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
