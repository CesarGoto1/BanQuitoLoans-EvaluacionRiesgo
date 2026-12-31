package com.grupob.banquito.evaluacionriesgo.publicacion.internal;

import com.grupob.banquito.evaluacionriesgo.evaluacion.ConsultaBuroService;
import com.grupob.banquito.evaluacionriesgo.evaluacion.InformeBuro;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/evaluaciones-riesgo/consultas-buro")
@Tag(name = "Consulta de Buró", description = "Consulta por cédula para analistas activos, con la autorización del cliente")
class ConsultaBuroController {

    private final ConsultaBuroService consultas;
    private final AccesoAnalista acceso;

    ConsultaBuroController(ConsultaBuroService consultas, AccesoAnalista acceso) {
        this.consultas = consultas;
        this.acceso = acceso;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Consulta el Buró y registra el resultado, aunque el Buró no responda")
    InformeBuro consultar(@RequestHeader(value = "X-Identificacion", required = false) String identificacion,
                          @RequestHeader(value = "X-Rol", required = false) String rol,
                          @RequestBody PeticionConsultaBuro peticion) {
        acceso.verificar(identificacion, rol);
        validarCedula(peticion.cedula());
        if (!peticion.autorizacionCliente()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                    "Se necesita la autorización del cliente para consultar el Buró.");
        }
        return consultas.consultar(peticion.cedula(), identificacion);
    }

    @GetMapping
    @Operation(summary = "Últimas 20 consultas del banco sobre un cliente, de la más reciente a la más antigua")
    List<InformeBuro> historial(@RequestHeader(value = "X-Identificacion", required = false) String identificacion,
                                @RequestHeader(value = "X-Rol", required = false) String rol,
                                @RequestParam String cedula) {
        acceso.verificar(identificacion, rol);
        validarCedula(cedula);
        return consultas.historial(cedula);
    }

    private void validarCedula(String cedula) {
        if (cedula == null || !cedula.matches("[0-9]{10}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cédula debe tener 10 dígitos.");
        }
    }

    record PeticionConsultaBuro(String cedula, boolean autorizacionCliente) {
    }
}
