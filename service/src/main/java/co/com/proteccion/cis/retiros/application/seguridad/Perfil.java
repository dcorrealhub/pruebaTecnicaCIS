package co.com.proteccion.cis.retiros.application.seguridad;

import static co.com.proteccion.cis.retiros.application.seguridad.Permiso.CONSULTAR;
import static co.com.proteccion.cis.retiros.application.seguridad.Permiso.SIMULAR;
import static co.com.proteccion.cis.retiros.application.seguridad.Permiso.VER_AJENAS;
import static co.com.proteccion.cis.retiros.application.seguridad.Permiso.VER_IMPORTES;
import static co.com.proteccion.cis.retiros.application.seguridad.Permiso.VER_MOTIVO;

import java.util.Set;

/** Tabla de permisos de la sección 11 de la especificación. Lo que un perfil no declara, no lo puede hacer. */
public enum Perfil {
    AFILIADO(SIMULAR, CONSULTAR, VER_MOTIVO, VER_IMPORTES),
    ASESOR(SIMULAR, CONSULTAR, VER_AJENAS, VER_MOTIVO, VER_IMPORTES),
    AUDITOR(CONSULTAR, VER_AJENAS, VER_MOTIVO);

    private final Set<Permiso> permisos;

    Perfil(Permiso... permisos) {
        this.permisos = Set.of(permisos);
    }

    public boolean permite(Permiso permiso) {
        return permisos.contains(permiso);
    }
}
