package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.command.SimularRetiro;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacion;
import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.Resultado;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.Pattern;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/v1/retiros-parciales/simulaciones")
public class SimulacionesController {
    private static final String CLAVE = "(?U)(?!.*\\p{Cc})\\S(?:.{0,8}\\S)?";
    private final SimularRetiro comando;
    private final ConsultarSimulacion consulta;

    public SimulacionesController(SimularRetiro comando, ConsultarSimulacion consulta) {
        this.comando = comando;
        this.consulta = consulta;
    }

    @PostMapping(consumes = "application/json")
    public Object simular(@RequestBody JsonNode cuerpo) {
        String id = cuerpo.path("idSolicitud").textValue();
        if (cuerpo.size() != 1 || id == null || !id.matches(CLAVE)) {
            throw new ResponseStatusException(BAD_REQUEST);
        }
        return respuesta(id, comando.ejecutar(id));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> consultar(@PathVariable @Pattern(regexp = CLAVE) String id) {
        var actual = consulta.ejecutar(id);
        if (actual.isEmpty()) {
            return ResponseEntity.status(NOT_FOUND).body(Map.of("error", "SIN_SIMULACION"));
        }
        Resultado resultado = actual.get();
        return ResponseEntity.status(resultado.codigo() == CodigoResultado.R99 ? NOT_FOUND : OK)
                .body(respuesta(id, resultado));
    }

    private Object respuesta(String id, Resultado resultado) {
        if (resultado.codigo() == CodigoResultado.R99) {
            return Map.of("codigo", resultado.codigo());
        }
        LocalDate fecha = resultado.codigo().esAprobacion() ? resultado.fechaValoracion() : null;
        return new Respuesta(id, resultado.codigo(), resultado.montoAprobado(), fecha);
    }

    @ExceptionHandler({ArithmeticException.class, DataAccessException.class,
            TransactionException.class, IllegalStateException.class})
    ResponseEntity<?> errorTecnico() {
        return ResponseEntity.internalServerError().body(Map.of("error", "ERROR_TECNICO"));
    }

    record Respuesta(String idSolicitud, CodigoResultado codigo, BigDecimal montoAprobado,
                     LocalDate fechaValoracion) {}
}
