package com.grupob.banquito.evaluacionriesgo.publicacion.internal;

import com.grupob.banquito.identidadacceso.grpc.IdentidadAccesoGrpcGrpc;
import com.grupob.banquito.identidadacceso.grpc.PeticionValidarUsuario;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import jakarta.annotation.PreDestroy;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
class AccesoAnalista {

    private final ManagedChannel canal;
    private final int esperaMs;

    AccesoAnalista(@Value("${integraciones.identidad}") String destino,
                   @Value("${integraciones.espera-ms}") int esperaMs,
                   @Value("${integraciones.grpc-local}") boolean grpcLocal,
                   @Value("${integraciones.grpc-tls}") Boolean tls) {
        var constructor = ManagedChannelBuilder.forTarget(destino);
        boolean local = grpcLocal || destino.startsWith("localhost:") || destino.startsWith("127.0.0.1:");
        if (tls == null ? local : !tls) {
            constructor.usePlaintext();
        }
        this.canal = constructor.build();
        this.esperaMs = esperaMs;
    }

    void verificar(String cedula, String rol) {
        if (cedula == null || !cedula.matches("[0-9]{10}") || rol == null || rol.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión requerida.");
        }
        if (!"ANALISTA".equalsIgnoreCase(rol)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Se requiere un analista.");
        }
        try {
            var usuario = IdentidadAccesoGrpcGrpc.newBlockingStub(canal)
                    .withDeadlineAfter(esperaMs, TimeUnit.MILLISECONDS)
                    .validarUsuario(PeticionValidarUsuario.newBuilder().setCedula(cedula).build());
            if (!usuario.getActivo() || !cedula.equals(usuario.getCedula()) || !rol.equalsIgnoreCase(usuario.getRol())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Usuario inactivo o sin autorización.");
            }
        } catch (StatusRuntimeException ex) {
            var codigo = ex.getStatus().getCode();
            if (codigo == Status.Code.NOT_FOUND || codigo == Status.Code.INVALID_ARGUMENT) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión inválida.");
            }
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Identidad no disponible.");
        }
    }

    @PreDestroy
    void cerrar() {
        canal.shutdownNow();
    }
}
