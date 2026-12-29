package co.com.proteccion.cis.retiros.application.query;

import java.util.Optional;

import co.com.proteccion.cis.retiros.application.query.SimulacionConsultada.Importes;
import co.com.proteccion.cis.retiros.application.seguridad.AccesoDenegadoException;
import co.com.proteccion.cis.retiros.application.seguridad.Permiso;
import co.com.proteccion.cis.retiros.application.seguridad.Usuario;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;

/** Busca una simulación y aplica los permisos de lectura del perfil. Nunca escribe. */
public final class ConsultarSimulacionHandler {

    private final ConsultaSimulaciones consultas;

    public ConsultarSimulacionHandler(ConsultaSimulaciones consultas) {
        this.consultas = consultas;
    }

    /** Vacío tanto si no existe como si es ajena y el perfil no puede verla (SEG-03). */
    public Optional<SimulacionConsultada> ejecutar(ConsultarSimulacionQuery consulta) {
        Usuario usuario = consulta.usuario();
        if (!usuario.perfil().permite(Permiso.CONSULTAR)) {
            throw new AccesoDenegadoException();
        }
        return consultas.buscar(consulta.id())
                .filter(simulacion -> puedeVer(usuario, simulacion))
                .map(simulacion -> presentar(usuario, simulacion));
    }

    private static boolean puedeVer(Usuario usuario, Simulacion simulacion) {
        return usuario.perfil().permite(Permiso.VER_AJENAS) || simulacion.creadaPor().equals(usuario.nombre());
    }

    private static SimulacionConsultada presentar(Usuario usuario, Simulacion simulacion) {
        var solicitud = simulacion.solicitud();
        var resultado = simulacion.resultado();
        Optional<Importes> importes = usuario.perfil().permite(Permiso.VER_IMPORTES)
                ? Optional.of(new Importes(
                        solicitud.saldoDisponible(),
                        solicitud.valorEmbargos(),
                        solicitud.valorMatricula(),
                        solicitud.montoSolicitado(),
                        resultado.montoAprobado()))
                : Optional.empty();
        return new SimulacionConsultada(
                simulacion.id(),
                resultado.codigo(),
                Optional.of(solicitud.motivo()).filter(motivo -> usuario.perfil().permite(Permiso.VER_MOTIVO)),
                solicitud.fechaRadicacion(),
                solicitud.fechaAfiliacion(),
                resultado.fechaValoracion(),
                importes);
    }
}
