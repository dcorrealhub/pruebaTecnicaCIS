package co.com.proteccion.cis.retiros.domain.port;

import co.com.proteccion.cis.retiros.domain.model.Resultado;
import co.com.proteccion.cis.retiros.domain.model.Solicitud;

import java.util.Optional;

public interface Solicitudes {
    Optional<Solicitud> buscarParaActualizar(String id);
    void actualizar(String id, Resultado resultado);

    // Vacío indica fila pendiente. Una clave ausente devuelve R99.
    Optional<Resultado> consultar(String id);
}
