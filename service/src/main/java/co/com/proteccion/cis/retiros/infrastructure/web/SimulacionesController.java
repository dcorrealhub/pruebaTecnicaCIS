package co.com.proteccion.cis.retiros.infrastructure.web;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroCommand;
import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionQuery;
import co.com.proteccion.cis.retiros.application.seguridad.Usuario;
import co.com.proteccion.cis.retiros.infrastructure.seguridad.UsuarioAutenticado;

import jakarta.validation.Valid;

@RestController
@RequestMapping(path = SimulacionesController.RUTA, produces = MediaType.APPLICATION_JSON_VALUE)
class SimulacionesController {

    static final String RUTA = "/api/v1/retiros-parciales/simulaciones";

    private final SimularRetiroHandler simular;
    private final ConsultarSimulacionHandler consultar;

    SimulacionesController(SimularRetiroHandler simular, ConsultarSimulacionHandler consultar) {
        this.simular = simular;
        this.consultar = consultar;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<ResultadoResponse> simular(
            @Valid @RequestBody SimulacionRequest cuerpo, Authentication autenticacion) {
        Usuario usuario = UsuarioAutenticado.desde(autenticacion);
        var comando = new SimularRetiroCommand(cuerpo.aSolicitud(), usuario);
        ResultadoResponse respuesta = ResultadoResponse.desde(simular.ejecutar(comando));
        return ResponseEntity.created(URI.create(RUTA + "/" + respuesta.id())).body(respuesta);
    }

    @GetMapping("/{id}")
    SimulacionResponse consultar(@PathVariable String id, Authentication autenticacion) {
        Usuario usuario = UsuarioAutenticado.desde(autenticacion);
        var consulta = new ConsultarSimulacionQuery(identificador(id), usuario);
        return consultar.ejecutar(consulta)
                .map(SimulacionResponse::desde)
                .orElseThrow(SimulacionNoEncontradaException::new);
    }

    /** Un id mal formado no corresponde a ninguna simulación: recibe el mismo 404. */
    private static UUID identificador(String id) {
        try {
            return UUID.fromString(id);
        } catch (IllegalArgumentException e) {
            throw new SimulacionNoEncontradaException();
        }
    }
}
