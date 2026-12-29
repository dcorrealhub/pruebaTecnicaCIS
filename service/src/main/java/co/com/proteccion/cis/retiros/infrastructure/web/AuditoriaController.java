package co.com.proteccion.cis.retiros.infrastructure.web;

import co.com.proteccion.cis.retiros.application.query.ConsultarAuditoriaHandler;
import co.com.proteccion.cis.retiros.domain.model.AuditoriaSimulacion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/auditoria")
public class AuditoriaController {

    private static final Logger log = LoggerFactory.getLogger(AuditoriaController.class);

    private final ConsultarAuditoriaHandler handler;

    public AuditoriaController(ConsultarAuditoriaHandler handler) {
        this.handler = handler;
    }

    public record ConsultaAuditoriaRequest(String motivo, String orden, String usuario,
                                           String numeroDocumentoAfiliado) {}

    @PostMapping("/consultas")
    public List<AuditoriaSimulacion> consultar(@RequestBody ConsultaAuditoriaRequest request) {
        log.info("Consulta de auditoría recibida: {}", request);
        return handler.consultar(request.motivo(), request.orden(), request.usuario());
    }

    @GetMapping("/total/{motivo}")
    public double total(@PathVariable String motivo) {
        return handler.totalAprobadoPorMotivo(motivo);
    }
}
