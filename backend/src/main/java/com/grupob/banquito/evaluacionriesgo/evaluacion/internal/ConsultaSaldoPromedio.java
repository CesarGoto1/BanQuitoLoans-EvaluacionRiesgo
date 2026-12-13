package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "consultasSaldoPromedio")
class ConsultaSaldoPromedio {

    static final int DIAS = 90;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer idConsultaSaldoPromedio;
    private int idEvaluacion;
    private int ventanaDias = DIAS;
    private BigDecimal promedioMensual;
    private LocalDate fechaCorte;
    private String estado;
    private OffsetDateTime consultadaEn = OffsetDateTime.now();
    private String usuarioCreacion = "evaluacionriesgo";

    protected ConsultaSaldoPromedio() {
    }

    static ConsultaSaldoPromedio exitosa(LocalDate corte, BigDecimal promedio) {
        if (promedio == null || promedio.signum() < 0 || promedio.scale() > 2
                || promedio.precision() - promedio.scale() > 8) {
            return fallida(corte, false);
        }
        ConsultaSaldoPromedio consulta = new ConsultaSaldoPromedio();
        consulta.fechaCorte = corte;
        consulta.promedioMensual = promedio;
        consulta.estado = "EXITOSA";
        return consulta;
    }

    static ConsultaSaldoPromedio fallida(LocalDate corte, boolean esperaAgotada) {
        ConsultaSaldoPromedio consulta = new ConsultaSaldoPromedio();
        consulta.fechaCorte = corte;
        consulta.estado = esperaAgotada ? "TIMEOUT" : "ERROR";
        return consulta;
    }

    void vincular(int idEvaluacion) {
        this.idEvaluacion = idEvaluacion;
    }

    boolean exitosa() {
        return "EXITOSA".equals(estado);
    }

    BigDecimal promedio() {
        return promedioMensual;
    }
}
