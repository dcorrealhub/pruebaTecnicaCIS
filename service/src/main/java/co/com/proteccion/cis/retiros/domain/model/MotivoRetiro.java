package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Optional;

/**
 * Motivos de retiro activos, cada uno con sus propias condiciones. Un motivo nuevo se agrega aquí
 * sin modificar el simulador.
 *
 * <p>Calamidad (CA) no está activa: el legado la dejó pendiente de concepto jurídico.
 */
public enum MotivoRetiro {

    VIVIENDA("VI") {
        @Override
        public boolean cumpleAntiguedad(SolicitudRetiro solicitud) {
            return solicitud.mesesAfiliacion() >= MESES_MINIMOS_VIVIENDA;
        }

        @Override
        public BigDecimal tope(SolicitudRetiro solicitud, BigDecimal maximo) {
            return maximo;
        }
    },

    EDUCACION("ED") {
        @Override
        public boolean cumpleAntiguedad(SolicitudRetiro solicitud) {
            return true;
        }

        @Override
        public BigDecimal tope(SolicitudRetiro solicitud, BigDecimal maximo) {
            return maximo.min(solicitud.valorMatricula());
        }
    };

    private static final int MESES_MINIMOS_VIVIENDA = 12;

    private final String codigo;

    MotivoRetiro(String codigo) {
        this.codigo = codigo;
    }

    /** Busca el motivo por su código exacto; distingue mayúsculas (RN-02). */
    public static Optional<MotivoRetiro> desdeCodigo(String codigo) {
        return Arrays.stream(values()).filter(motivo -> motivo.codigo.equals(codigo)).findFirst();
    }

    /** Indica si se cumple la antigüedad que exige el motivo (RN-05). */
    public abstract boolean cumpleAntiguedad(SolicitudRetiro solicitud);

    /** Tope del motivo a partir del máximo permitido por saldo (RN-06). */
    public abstract BigDecimal tope(SolicitudRetiro solicitud, BigDecimal maximo);
}
