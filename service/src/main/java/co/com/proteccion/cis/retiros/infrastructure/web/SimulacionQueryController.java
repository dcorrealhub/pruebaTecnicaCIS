package co.com.proteccion.cis.retiros.infrastructure.web;

import java.util.Objects;
import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;

/** Lado de lectura. */
@RestController
@RequestMapping(RutasApi.SIMULACIONES)
public class SimulacionQueryController {

    private final ConsultarSimulacionHandler handler;

    public SimulacionQueryController(ConsultarSimulacionHandler handler) {
        this.handler = Objects.requireNonNull(handler, "handler");
    }

    @GetMapping(path = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    public SimulacionConsultadaResponse consultar(@PathVariable UUID id) {
        return handler.ejecutar(id)
                .map(SimulacionConsultadaResponse::de)
                .orElseThrow(SimulacionNoEncontradaException::new);
    }
}
