package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroCommand;
import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionQuery;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping(SimulacionController.RUTA)
public class SimulacionController {

    static final String RUTA = "/api/v1/retiros-parciales/simulaciones";

    private final SimularRetiroHandler simular;
    private final ConsultarSimulacionHandler consultar;

    public SimulacionController(SimularRetiroHandler simular, ConsultarSimulacionHandler consultar) {
        this.simular = simular;
        this.consultar = consultar;
    }

    /** Los rechazos de negocio también crean una simulación (201). */
    // produces: un Accept incompatible da 406 antes de ejecutar (y persistir) el command.
    @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SimulacionResponse> crear(@Valid @RequestBody SimulacionRequest request) {
        var simulacion = simular.ejecutar(new SimularRetiroCommand(request.aSolicitud()));
        return ResponseEntity.created(URI.create(RUTA + "/" + simulacion.id()))
                .body(SimulacionResponse.de(simulacion));
    }

    @GetMapping("/{id}")
    public SimulacionResponse consultar(@PathVariable UUID id) {
        return consultar.ejecutar(new ConsultarSimulacionQuery(id))
                .map(SimulacionResponse::de)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
