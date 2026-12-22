package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionQuery;
import co.com.proteccion.cis.retiros.application.query.SimulacionDetalle;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lado de lectura: consulta simulaciones guardadas. */
@RestController
@RequestMapping("/api/v1/retiros-parciales/simulaciones")
class SimulacionConsultaController {

    /** Formato canónico: {@code UUID.fromString} por sí solo acepta valores como 1-1-1-1-1. */
    private static final String UUID_CANONICO = "[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}";

    private final ConsultarSimulacionHandler handler;

    SimulacionConsultaController(ConsultarSimulacionHandler handler) {
        this.handler = handler;
    }

    @GetMapping("/{id}")
    ResponseEntity<SimulacionDetalle> consultar(
            @PathVariable("id") @Pattern(regexp = UUID_CANONICO, message = "debe ser un UUID") String id) {
        SimulacionDetalle detalle = handler.ejecutar(new ConsultarSimulacionQuery(UUID.fromString(id)));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(detalle);
    }
}
