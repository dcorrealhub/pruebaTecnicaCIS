package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroCommand;
import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lado de comandos: simula y guarda. Responde 201 también cuando el resultado es un rechazo de negocio. */
@RestController
@RequestMapping(RegistroSimulacionController.RUTA)
public class RegistroSimulacionController {

    static final String RUTA = "/api/v1/retiros-parciales/simulaciones";

    private final SimularRetiroHandler simular;

    public RegistroSimulacionController(SimularRetiroHandler simular) {
        this.simular = simular;
    }

    @PostMapping
    ResponseEntity<SimulacionResponse> simular(@Valid @RequestBody SimulacionRequest solicitud) {
        var simulacion = simular.ejecutar(new SimularRetiroCommand(solicitud.aDominio()));
        return ResponseEntity.created(URI.create(RUTA + "/" + simulacion.id()))
                .body(SimulacionResponse.de(simulacion));
    }
}
