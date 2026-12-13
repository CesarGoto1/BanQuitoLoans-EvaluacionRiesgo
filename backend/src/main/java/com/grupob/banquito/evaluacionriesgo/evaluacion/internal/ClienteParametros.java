package com.grupob.banquito.evaluacionriesgo.evaluacion.internal;

import com.grupob.banquito.evaluacionriesgo.evaluacion.ParametrosNoDisponiblesException;
import com.grupob.banquito.parametrizacion.grpc.ParametrizacionGrpcGrpc;
import com.grupob.banquito.parametrizacion.grpc.PeticionListarValoresParametro;
import com.grupob.banquito.parametrizacion.grpc.ValorParametro;
import io.grpc.ManagedChannel;
import io.grpc.StatusRuntimeException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class ClienteParametros {

    private static final List<String> CODIGOS = List.of("PAR-09", "PAR-17", "PAR-18");
    private final ParametrizacionGrpcGrpc.ParametrizacionGrpcBlockingStub cliente;
    private final int esperaMs;

    ClienteParametros(@Qualifier("canalParametros") ManagedChannel canal,
                      @Value("${integraciones.espera-ms}") int esperaMs) {
        this.cliente = ParametrizacionGrpcGrpc.newBlockingStub(canal);
        this.esperaMs = esperaMs;
    }

    ReglasRiesgo vigentes(LocalDate fecha) {
        var peticion = PeticionListarValoresParametro.newBuilder()
                .addAllCodigos(CODIGOS).setFecha(fecha.toString()).build();
        try {
            var respuesta = cliente.withDeadlineAfter(esperaMs, TimeUnit.MILLISECONDS).listarValoresParametro(peticion);
            return convertir(respuesta.getValoresParametroList());
        } catch (StatusRuntimeException | NumberFormatException | ArithmeticException ex) {
            throw new ParametrosNoDisponiblesException();
        }
    }

    static ReglasRiesgo convertir(List<ValorParametro> valores) {
        Map<String, BigDecimal> reglas = new HashMap<>();
        for (var valor : valores) {
            String codigo = valor.getCodigo();
            BigDecimal numero = new BigDecimal(valor.getValorNumerico());
            if (!"PAR-17".equals(codigo) && "PORCENTAJE".equalsIgnoreCase(valor.getUnidad())) {
                numero = numero.movePointLeft(2);
            }
            if (!CODIGOS.contains(codigo) || reglas.putIfAbsent(codigo, numero) != null) {
                throw new ParametrosNoDisponiblesException();
            }
        }
        if (reglas.size() != CODIGOS.size()) {
            throw new ParametrosNoDisponiblesException();
        }
        return new ReglasRiesgo(reglas.get("PAR-17").intValueExact(), reglas.get("PAR-09"), reglas.get("PAR-18"));
    }
}
