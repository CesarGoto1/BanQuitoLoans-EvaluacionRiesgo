package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import com.grupob.banquito.burocredito.grpc.BuroCreditoGrpc;
import com.grupob.banquito.burocredito.grpc.PeticionPerfil;
import io.grpc.ManagedChannel;
import io.grpc.StatusRuntimeException;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class ClienteBuro {

    private final BuroCreditoGrpc.BuroCreditoBlockingStub cliente;
    private final int esperaMs;
    private final boolean simulado;

    ClienteBuro(@Qualifier("canalBuro") ManagedChannel canal, @Value("${integraciones.espera-ms}") int esperaMs,
                @Value("${integraciones.buro-simulado:false}") boolean simulado) {
        this.cliente = BuroCreditoGrpc.newBlockingStub(canal);
        this.esperaMs = esperaMs;
        this.simulado = simulado;
    }

    ConsultaBuro consultar(String cedula, int idSolicitud) {
        if (simulado) {
            return ConsultaBuro.local(idSolicitud, 750, false);
        }
        var peticion = PeticionPerfil.newBuilder()
                .setIdentificacion(cedula)
                .setConsumidor("evaluacionriesgo")
                .setMotivo("Admisión de solicitud " + idSolicitud)
                .build();
        try {
            var perfil = cliente.withDeadlineAfter(esperaMs, TimeUnit.MILLISECONDS).consultarPerfil(peticion);
            if (!perfil.hasScore() || !perfil.hasTieneCastigadas()) {
                return ConsultaBuro.fallida("BURO_B", "RESPUESTA_INVALIDA");
            }
            return ConsultaBuro.local(perfil.getIdConsulta(), perfil.getScore(), perfil.getTieneCastigadas());
        } catch (StatusRuntimeException ex) {
            return ConsultaBuro.fallida("BURO_B", ex.getStatus().getCode().name());
        }
    }
}
