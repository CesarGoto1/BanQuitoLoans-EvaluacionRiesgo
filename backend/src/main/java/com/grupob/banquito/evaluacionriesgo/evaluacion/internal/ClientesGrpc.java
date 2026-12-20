package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class ClientesGrpc {

    @Value("${integraciones.grpc-tls:false}")
    private boolean tls;

    @Bean(destroyMethod = "shutdownNow")
    ManagedChannel canalBuro(@Value("${integraciones.buro}") String destino) {
        return canal(destino);
    }

    @Bean(destroyMethod = "shutdownNow")
    ManagedChannel canalParametros(@Value("${integraciones.parametros}") String destino) {
        return canal(destino);
    }

    private ManagedChannel canal(String destino) {
        var canal = ManagedChannelBuilder.forTarget(destino);
        if (!tls) {
            canal.usePlaintext();
        }
        return canal.build();
    }
}
