package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.command.SimulacionCreada;
import co.com.proteccion.cis.retiros.application.command.SimularRetiroParcialCommand;
import co.com.proteccion.cis.retiros.application.command.SimularRetiroParcialCommandHandler;
import co.com.proteccion.cis.retiros.application.query.ObtenerSimulacionQuery;
import co.com.proteccion.cis.retiros.application.query.ObtenerSimulacionQueryHandler;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SimulacionGuardada;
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

@RestController
@RequestMapping("/api/v1/retiros-parciales/simulaciones")
public class RetirosParcialesController {

    private final SimularRetiroParcialCommandHandler comandoHandler;
    private final ObtenerSimulacionQueryHandler consultaHandler;

    public RetirosParcialesController(SimularRetiroParcialCommandHandler comandoHandler,
                                       ObtenerSimulacionQueryHandler consultaHandler) {
        this.comandoHandler = comandoHandler;
        this.consultaHandler = consultaHandler;
    }

    @PostMapping
    public ResponseEntity<SimulacionResponse> simular(@Valid @RequestBody SimularRetiroParcialRequest request,
                                                        UriComponentsBuilder uriBuilder) {
        SimularRetiroParcialCommand comando = new SimularRetiroParcialCommand(
                request.fechaRadicacion(),
                request.motivo(),
                request.fechaAfiliacion(),
                request.saldoDisponible(),
                request.valorEmbargos(),
                request.valorMatricula(),
                request.montoSolicitado()
        );

        SimulacionCreada creada = comandoHandler.ejecutar(comando);
        URI ubicacion = uriBuilder.path("/api/v1/retiros-parciales/simulaciones/{id}")
                .buildAndExpand(creada.id())
                .toUri();

        return ResponseEntity.created(ubicacion).body(aRespuesta(creada.id(), creada.resultado()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SimulacionResponse> obtener(@PathVariable UUID id) {
        SimulacionGuardada simulacion = consultaHandler.ejecutar(new ObtenerSimulacionQuery(id));
        return ResponseEntity.ok(aRespuesta(simulacion.id(), simulacion.resultado()));
    }

    private SimulacionResponse aRespuesta(UUID id, ResultadoSimulacion resultado) {
        return new SimulacionResponse(
                id,
                resultado.codigoResultado().name(),
                resultado.montoAprobado(),
                resultado.fechaValoracion().orElse(null)
        );
    }
}
