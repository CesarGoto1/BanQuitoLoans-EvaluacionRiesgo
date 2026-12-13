package com.grupob.banquito.evaluacionriesgo.evaluacion;

public class ParametrosNoDisponiblesException extends RuntimeException {

    public ParametrosNoDisponiblesException() {
        super("No se pudieron obtener las tres reglas vigentes.");
    }
}
