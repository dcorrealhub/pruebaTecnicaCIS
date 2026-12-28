package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroCommand;
import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/retiros-parciales/simulaciones")
public class SimulacionesCommandController {
    private final SimularRetiroHandler manejador;
    private final SimuladorRetiro simulador;

    public SimulacionesCommandController(SimularRetiroHandler manejador, SimuladorRetiro simulador) {
        this.manejador = manejador;
        this.simulador = simulador;
    }

    @PostMapping
    public ResponseEntity<?> simular(
            @Valid @RequestBody SolicitudSimulacionRequest solicitud) {
        var comando = new SimularRetiroCommand(solicitud.aDominio());
        var resultado = simulador.simular(comando.solicitud());
        boolean esAprobacion = resultado.codigo() == CodigoResultado.APROBADO_TOTAL
                || resultado.codigo() == CodigoResultado.APROBADO_PARCIAL;
        if (esAprobacion && resultado.montoAprobado().signum() <= 0) {
            throw new ResultadoMontoNoPositivoPendienteException();
        }

        var simulacion = manejador.persistir(comando, resultado);
        var ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(simulacion.id())
                .toUri();
        return ResponseEntity.created(ubicacion).body(SimulacionResponse.desde(simulacion));
    }
}
