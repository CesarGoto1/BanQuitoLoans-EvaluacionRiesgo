package com.grupob.banquito.evaluacionriesgo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.modulith.Modulithic;

@Modulithic(systemName = "Evaluación de Riesgo")
@SpringBootApplication
public class EvaluacionRiesgoApplication {

    public static void main(String[] args) {
        SpringApplication.run(EvaluacionRiesgoApplication.class, args);
    }
}
