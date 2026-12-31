package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

interface ConsultaBuroRepository extends Repository<ConsultaBuro, Integer> {

    Optional<ConsultaBuro> findFirstByIdEvaluacionOrderByIdConsultaBuroDesc(int idEvaluacion);

    List<ConsultaBuro> findTop20ByCedulaClienteOrderByIdConsultaBuroDesc(String cedulaCliente);

    ConsultaBuro save(ConsultaBuro consulta);

    @Query(value = "select nextval('\"riesgo\".\"seqAutorizacionBuro\"')", nativeQuery = true)
    int siguienteAutorizacion();
}
