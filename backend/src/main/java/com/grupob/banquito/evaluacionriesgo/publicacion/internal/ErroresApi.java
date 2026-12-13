package com.grupob.banquito.evaluacionriesgo.publicacion.internal;

import com.grupob.banquito.evaluacionriesgo.evaluacion.ParametrosNoDisponiblesException;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class ErroresApi {

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail datosInvalidos() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Verifique los datos de la solicitud.");
    }

    @ExceptionHandler({DataAccessException.class, ParametrosNoDisponiblesException.class})
    ProblemDetail servicioNoDisponible() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, "Servicio temporalmente no disponible.");
    }
}
