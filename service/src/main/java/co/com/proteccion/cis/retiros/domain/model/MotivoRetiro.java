package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;

/**
 * Motivos de retiro activos, cada uno con su antigüedad y su tope.
 */
enum MotivoRetiro {

    VIVIENDA("VI") {
        @Override
        boolean cumpleAntiguedad(SolicitudRetiro solicitud) {
            return AntiguedadAfiliacion.cumpleMinimo(solicitud.fechaAfiliacion(), solicitud.fechaRadicacion());
        }

        @Override
        BigDecimal tope(BigDecimal maximo, SolicitudRetiro solicitud) {
            return maximo;
        }
    },

    EDUCACION("ED") {
        @Override
        boolean cumpleAntiguedad(SolicitudRetiro solicitud) {
            return true;
        }

        @Override
        BigDecimal tope(BigDecimal maximo, SolicitudRetiro solicitud) {
            return maximo.min(solicitud.valorMatricula());
        }
    };

    private final String codigo;

    MotivoRetiro(String codigo) {
        this.codigo = codigo;
    }

    /** Busca por el código exacto del legado, sin normalizar mayúsculas (RN-02). */
    static Optional<MotivoRetiro> desdeCodigo(String codigo) {
        return Arrays.stream(values()).filter(motivo -> motivo.codigo.equals(codigo)).findFirst();
    }

    abstract boolean cumpleAntiguedad(SolicitudRetiro solicitud);

    abstract BigDecimal tope(BigDecimal maximo, SolicitudRetiro solicitud);
}
