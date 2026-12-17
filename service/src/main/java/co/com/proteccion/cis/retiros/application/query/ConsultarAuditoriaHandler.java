package co.com.proteccion.cis.retiros.application.query;

import co.com.proteccion.cis.retiros.domain.model.AuditoriaSimulacion;
import co.com.proteccion.cis.retiros.infrastructure.persistence.AuditoriaJdbcRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ConsultarAuditoriaHandler {

    private final AuditoriaJdbcRepository repositorio;

    public ConsultarAuditoriaHandler(AuditoriaJdbcRepository repositorio) {
        this.repositorio = repositorio;
    }

    /**
     * Consulta la auditoría por motivo y deja rastro de quién consultó.
     */
    public List<AuditoriaSimulacion> consultar(String motivo, String orden, String usuario) {
        List<AuditoriaSimulacion> resultado = repositorio.buscarPorMotivo(motivo, orden);
        repositorio.registrar(new AuditoriaSimulacion(
                "N/A", usuario, motivo, "CONSULTA", 0, "CONSULTA_AUDITORIA", LocalDateTime.now()));
        return resultado;
    }

    /**
     * Listado de solo lectura para el reporte diario.
     */
    @Transactional(readOnly = true)
    public double totalAprobadoPorMotivo(String motivo) {
        return AuditoriaSimulacion.totalAprobado(repositorio.buscarPorMotivo(motivo, null));
    }
}
