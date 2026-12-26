package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;

/** Motivos activos (RN-03). Cada uno define su antigüedad (RN-06) y su tope (RN-07, RN-08). */
public enum Motivo {

    VIVIENDA("VI") {
        @Override
        boolean cumpleAntiguedad(SolicitudRetiro solicitud) {
            return AntiguedadVivienda.cumple(solicitud.fechaAfiliacion(), solicitud.fechaRadicacion());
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

    Motivo(String codigo) {
        this.codigo = codigo;
    }

    abstract boolean cumpleAntiguedad(SolicitudRetiro solicitud);

    abstract BigDecimal tope(BigDecimal maximo, SolicitudRetiro solicitud);

    public String codigo() {
        return codigo;
    }

    /** Compara el código exacto: no recorta espacios ni cambia mayúsculas. */
    public static Optional<Motivo> desdeCodigo(String codigo) {
        return Arrays.stream(values()).filter(m -> m.codigo.equals(codigo)).findFirst();
    }
}
