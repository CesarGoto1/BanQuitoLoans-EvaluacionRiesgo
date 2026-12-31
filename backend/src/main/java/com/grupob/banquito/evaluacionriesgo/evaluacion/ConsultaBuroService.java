package com.grupob.banquito.evaluacionriesgo.evaluacion;

import java.util.List;

public interface ConsultaBuroService {

    InformeBuro consultar(String cedula, String analista);

    List<InformeBuro> historial(String cedula);
}
