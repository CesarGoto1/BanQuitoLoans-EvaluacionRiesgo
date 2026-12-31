package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import com.grupob.banquito.evaluacionriesgo.evaluacion.InformeBuro;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "obligacionesBuro")
class ObligacionBuro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idObligacionBuro;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "idConsultaBuro", nullable = false)
    private ConsultaBuro consulta;
    private String entidad;
    private String numeroOperacion;
    private String tipo;
    private String estado;
    private BigDecimal saldoPendiente;
    private Integer diasMora;
    private BigDecimal montoCastigado;
    private String usuarioCreacion = "evaluacionriesgo";

    protected ObligacionBuro() {
    }

    ObligacionBuro(ConsultaBuro consulta, InformeBuro.Obligacion datos) {
        this.consulta = consulta;
        this.entidad = datos.entidad();
        this.numeroOperacion = datos.numeroOperacion();
        this.tipo = datos.tipo();
        this.estado = datos.estado();
        this.saldoPendiente = datos.saldoPendiente();
        this.diasMora = datos.diasMora();
        this.montoCastigado = datos.montoCastigado();
    }

    InformeBuro.Obligacion datos() {
        return new InformeBuro.Obligacion(entidad, numeroOperacion, tipo, estado, saldoPendiente, diasMora,
                montoCastigado);
    }
}
