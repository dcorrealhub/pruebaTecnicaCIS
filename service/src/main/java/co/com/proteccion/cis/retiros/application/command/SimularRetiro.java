package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.Resultado;
import co.com.proteccion.cis.retiros.domain.model.Simulador;
import co.com.proteccion.cis.retiros.domain.port.Solicitudes;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SimularRetiro {
    private final Solicitudes solicitudes;
    private final Simulador simulador = new Simulador();

    public SimularRetiro(Solicitudes solicitudes) {
        this.solicitudes = solicitudes;
    }

    @Transactional
    public Resultado ejecutar(String id) {
        var solicitud = solicitudes.buscarParaActualizar(id);
        if (solicitud.isEmpty()) {
            return Resultado.inexistente();
        }
        Resultado resultado = simulador.evaluar(solicitud.get());
        solicitudes.actualizar(id, resultado);
        return resultado;
    }
}
