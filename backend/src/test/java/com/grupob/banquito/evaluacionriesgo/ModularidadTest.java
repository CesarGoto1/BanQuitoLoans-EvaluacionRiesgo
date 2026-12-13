package com.grupob.banquito.evaluacionriesgo;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class ModularidadTest {

    @Test
    void verificaLaEstructuraDeModulos() {
        ApplicationModules.of(EvaluacionRiesgoApplication.class).verify();
    }
}
