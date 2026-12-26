package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Contrato REST (spec, sección 10). Solo traduce: las reglas están en domain. */
@RestController
// "produces" rechaza un Accept no admitido (406) antes de simular; si no, se guardaría igual.
@RequestMapping(path = SimulacionesController.RUTA, produces = MediaType.APPLICATION_JSON_VALUE)
public class SimulacionesController {

    static final String RUTA = "/api/v1/retiros-parciales/simulaciones";

    private final SimularRetiroHandler simular;
    private final ConsultarSimulacionHandler consultar;

    public SimulacionesController(SimularRetiroHandler simular, ConsultarSimulacionHandler consultar) {
        this.simular = simular;
        this.consultar = consultar;
    }

    @PostMapping
    ResponseEntity<SimulacionRespuesta> simular(@RequestBody JsonNode cuerpo) {
        Simulacion simulacion = simular.ejecutar(LectorSolicitud.leer(cuerpo));
        return ResponseEntity.created(URI.create(RUTA + "/" + simulacion.id()))
                .body(SimulacionRespuesta.de(simulacion));
    }

    @GetMapping("/{id}")
    ResponseEntity<Object> consultar(@PathVariable String id) {
        return uuid(id).flatMap(consultar::ejecutar)
                .map(simulacion -> ResponseEntity.ok().<Object>body(SimulacionRespuesta.de(simulacion)))
                .orElseGet(() -> ResponseEntity.status(404)
                        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                        .body(ErrorRespuesta.simulacionNoEncontrada()));
    }

    /** C-5: un id que no es UUID no existe, así que responde lo mismo que uno inexistente. */
    private static Optional<UUID> uuid(String id) {
        try {
            // fromString completa con ceros los grupos cortos: "1-1-1-1-1" pasaría por un UUID.
            return Optional.of(UUID.fromString(id)).filter(uuid -> uuid.toString().equalsIgnoreCase(id));
        } catch (IllegalArgumentException error) {
            return Optional.empty();
        }
    }
}
