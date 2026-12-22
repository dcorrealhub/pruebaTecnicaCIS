package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * Datos de entrada de una simulación, dentro de los límites del archivo legado RETCESPF.
 *
 * <p>Un motivo desconocido o un monto menor o igual a cero son solicitudes representables: el
 * simulador las rechaza con un código de negocio.
 */
public record SolicitudRetiro(
        LocalDate fechaRadicacion,
        String motivo,
        LocalDate fechaAfiliacion,
        BigDecimal saldoDisponible,
        BigDecimal valorEmbargos,
        BigDecimal valorMatricula,
        BigDecimal montoSolicitado) {

    private static final int DIGITOS_ENTEROS = 13;

    public SolicitudRetiro {
        exigirFecha(fechaRadicacion, "fechaRadicacion");
        exigir(motivo != null && !motivo.isBlank() && motivo.length() <= 2, "motivo");
        exigirFecha(fechaAfiliacion, "fechaAfiliacion");
        saldoDisponible = noNegativo(saldoDisponible, 2, "saldoDisponible");
        valorEmbargos = noNegativo(valorEmbargos, 2, "valorEmbargos");
        valorMatricula = noNegativo(valorMatricula, 0, "valorMatricula");
        montoSolicitado = decimal(montoSolicitado, 0, "montoSolicitado");
    }

    /** Saldo después de embargos. Puede ser negativo: el simulador lo trata como sin saldo. */
    public BigDecimal saldoNeto() {
        return saldoDisponible.subtract(valorEmbargos);
    }

    /** Meses entre afiliación y radicación por diferencia de año y mes. El día no cuenta (RN-05). */
    public int mesesAfiliacion() {
        return (fechaRadicacion.getYear() - fechaAfiliacion.getYear()) * 12
                + fechaRadicacion.getMonthValue() - fechaAfiliacion.getMonthValue();
    }

    private static void exigirFecha(LocalDate fecha, String campo) {
        exigir(fecha != null && fecha.getYear() >= 1 && fecha.getYear() <= 9999, campo);
    }

    private static BigDecimal noNegativo(BigDecimal valor, int decimales, String campo) {
        exigir(valor != null && valor.signum() >= 0, campo);
        return decimal(valor, decimales, campo);
    }

    private static BigDecimal decimal(BigDecimal valor, int decimales, String campo) {
        // long: con un exponente extremo la resta desborda un int y evadiría el límite.
        exigir(valor != null && (long) valor.precision() - valor.scale() <= DIGITOS_ENTEROS, campo);
        BigDecimal minimo = valor.stripTrailingZeros();
        exigir(minimo.scale() <= decimales, campo);
        return minimo.setScale(decimales, RoundingMode.UNNECESSARY);
    }

    private static void exigir(boolean condicion, String campo) {
        if (!condicion) {
            throw new SolicitudInvalidaException(campo);
        }
    }
}
