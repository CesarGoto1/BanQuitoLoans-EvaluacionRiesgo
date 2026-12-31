package com.grupob.banquito.evaluacionriesgo.publicacion.internal;

import com.grupob.banquito.evaluacionriesgo.evaluacion.DictamenRiesgo;
import com.grupob.banquito.evaluacionriesgo.evaluacion.EvaluacionService;
import com.grupob.banquito.evaluacionriesgo.evaluacion.InformeBuro;
import com.grupob.banquito.evaluacionriesgo.evaluacion.SolicitudEvaluacion;
import java.net.URI;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/evaluaciones-riesgo")
@Tag(name = "Evaluación de riesgo", description = "Consulta para analistas activos. Requiere Identidad.")
@ApiResponse(responseCode = "400", description = "Datos inválidos")
@ApiResponse(responseCode = "401", description = "Falta identificación o rol, o la sesión no es válida")
@ApiResponse(responseCode = "403", description = "Solo para analistas activos")
@ApiResponse(responseCode = "404", description = "Dictamen no encontrado para la solicitud")
@ApiResponse(responseCode = "503", description = "Dependencia indispensable no disponible")
class EvaluacionController {

    private final EvaluacionService evaluaciones;
    private final AccesoAnalista acceso;

    EvaluacionController(EvaluacionService evaluaciones, AccesoAnalista acceso) {
        this.evaluaciones = evaluaciones;
        this.acceso = acceso;
    }

    @PostMapping
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(
            mediaType = "application/json", schema = @Schema(implementation = SolicitudEvaluacion.class),
            examples = @ExampleObject(name = "Datos de demostración", value = """
                        {
                            "idSolicitud": 10,
                            "idCliente": 1,
                            "cedulaCliente": "1721001400",
                            "monto": 5000.00,
                            "plazoMeses": 24,
                            "cuotaProyectada": 300.00,
                            "teaAplicada": 0.1560,
                            "ingresosMensuales": 1000.00,
                            "gastosMensuales": 250.00,
                            "fechaCorte": "2026-12-12"
                        }
                        """)))
    @Operation(summary = "Emite un nuevo dictamen con la cuota total y la fecha de corte de la solicitud",
            description = "TEA en fracción. Cada emisión genera otro UUID. La consulta posterior no reevalúa.")
    @ApiResponse(responseCode = "201", description = "Dictamen APTO, NO_APTO o INDETERMINADO",
            useReturnTypeSchema = true)
    ResponseEntity<DictamenRiesgo> evaluar(
            @Parameter(required = true, example = "1799999901")
            @RequestHeader(value = "X-Identificacion", required = false) String identificacion,
            @Parameter(required = true, example = "ANALISTA")
            @RequestHeader(value = "X-Rol", required = false) String rol,
            @Valid @RequestBody SolicitudEvaluacion solicitud) {
        acceso.verificar(identificacion, rol);
        var resultado = evaluaciones.evaluar(solicitud);
        URI ubicacion = URI.create("/api/v1/evaluaciones-riesgo/" + resultado.uuidDictamen()
                + "?idSolicitud=" + resultado.idSolicitud());
        return ResponseEntity.created(ubicacion).body(resultado);
    }

    @GetMapping("/informe-buro")
    @Operation(summary = "Informe de la última consulta al Buró de una solicitud, sin volver a consultarlo")
    @ApiResponse(responseCode = "200", description = "Informe registrado", useReturnTypeSchema = true)
    InformeBuro informeBuro(
            @Parameter(required = true, example = "1799999901")
            @RequestHeader(value = "X-Identificacion", required = false) String identificacion,
            @Parameter(required = true, example = "ANALISTA")
            @RequestHeader(value = "X-Rol", required = false) String rol,
            @Parameter(example = "10") @RequestParam int idSolicitud) {
        acceso.verificar(identificacion, rol);
        if (idSolicitud <= 0) {
            throw new IllegalArgumentException();
        }
        return evaluaciones.informeBuro(idSolicitud)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "La solicitud no tiene consultas al Buró."));
    }

    @GetMapping("/{uuid}")
    @Operation(summary = "Recupera el dictamen de una solicitud sin generar nuevas consultas")
    @ApiResponse(responseCode = "200", description = "Dictamen registrado", useReturnTypeSchema = true)
    DictamenRiesgo consultar(
            @Parameter(required = true, example = "1799999901")
            @RequestHeader(value = "X-Identificacion", required = false) String identificacion,
            @Parameter(required = true, example = "ANALISTA")
            @RequestHeader(value = "X-Rol", required = false) String rol,
            @PathVariable UUID uuid, @Parameter(example = "10") @RequestParam int idSolicitud) {
        acceso.verificar(identificacion, rol);
        if (idSolicitud <= 0) {
            throw new IllegalArgumentException();
        }
        return evaluaciones.consultar(uuid, idSolicitud)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dictamen no encontrado."));
    }
}
