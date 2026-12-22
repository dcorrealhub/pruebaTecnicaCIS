package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionQuery;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

/**
 * Adaptador REST. El comando y la consulta usan handlers distintos (CQRS).
 * Los rechazos de negocio (R01-R04) son resultados válidos de la simulación: 201, no 4xx (spec 6).
 */
@RestController
@RequestMapping("/api/v1/retiros-parciales/simulaciones")
public class SimulacionController {

    private final SimularRetiroHandler comando;
    private final ConsultarSimulacionHandler consulta;

    public SimulacionController(SimularRetiroHandler comando, ConsultarSimulacionHandler consulta) {
        this.comando = comando;
        this.consulta = consulta;
    }

    @PostMapping
    public ResponseEntity<SimulacionResponse> simular(@Valid @RequestBody SimularRetiroRequest request,
                                                      UriComponentsBuilder uri) {
        UUID id = comando.manejar(request.aComando());
        URI ubicacion = uri.path("/api/v1/retiros-parciales/simulaciones/{id}").buildAndExpand(id).toUri();
        return ResponseEntity.created(ubicacion)
                .body(SimulacionResponse.desde(consulta.manejar(new ConsultarSimulacionQuery(id))));
    }

    @GetMapping("/{id}")
    public SimulacionResponse consultar(@PathVariable UUID id) {
        return SimulacionResponse.desde(consulta.manejar(new ConsultarSimulacionQuery(id)));
    }
}
