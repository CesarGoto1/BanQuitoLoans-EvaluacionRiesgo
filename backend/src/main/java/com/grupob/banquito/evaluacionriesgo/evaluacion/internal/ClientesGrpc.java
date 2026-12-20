package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class ClientesGrpc {

    private final boolean grpcLocal;
    private final Boolean tls;

    ClientesGrpc(@Value("${integraciones.grpc-local}") boolean grpcLocal,
                 @Value("${integraciones.grpc-tls}") Boolean tls) {
        this.grpcLocal = grpcLocal;
        this.tls = tls;
    }

    @Bean(destroyMethod = "shutdownNow")
    ManagedChannel canalBuro(@Value("${integraciones.buro}") String destino) {
        return canal(destino);
    }

    @Bean(destroyMethod = "shutdownNow")
    ManagedChannel canalParametros(@Value("${integraciones.parametros}") String destino) {
        return canal(destino);
    }

    @Bean(destroyMethod = "shutdownNow")
    ManagedChannel canalPasivos(@Value("${integraciones.pasivos-grpc}") String destino) {
        return canal(destino);
    }

    private ManagedChannel canal(String destino) {
        var canal = ManagedChannelBuilder.forTarget(destino);
        boolean local = grpcLocal || destino.startsWith("localhost:") || destino.startsWith("127.0.0.1:");
        if (tls == null ? local : !tls) {
            canal.usePlaintext();
        }
        return canal.build();
    }
}
