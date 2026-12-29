package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Datos de entrada de la simulación, con los límites de los campos de RETCESPF.
 * Un motivo desconocido o un monto menor o igual a cero son válidos aquí: los rechazan las reglas RN-02 y RN-03.
 */
public record SolicitudRetiro(
        LocalDate fechaRadicacion,
        String motivo,
        LocalDate fechaAfiliacion,
        BigDecimal saldoDisponible,
        BigDecimal valorEmbargos,
        BigDecimal valorMatricula,
        BigDecimal montoSolicitado) {

    public static final String VIVIENDA = "VI";
    public static final String EDUCACION = "ED";

    private static final int LARGO_MAXIMO_MOTIVO = 10;
    private static final int ENTEROS = 13;
    private static final int CENTAVOS = 2;
    private static final int ANIO_MAXIMO = 9999;
    private static final LocalDate ULTIMA_FECHA = LocalDate.of(ANIO_MAXIMO, 12, 31);

    public SolicitudRetiro {
        validarFecha("fechaRadicacion", fechaRadicacion);
        if (!fechaRadicacion.isBefore(ULTIMA_FECHA)) {
            throw new DatoInvalidoException("fechaRadicacion", "no deja un día posterior para la valoración");
        }
        validarMotivo(motivo);
        validarFecha("fechaAfiliacion", fechaAfiliacion);
        // MEJORA M5: el legado calcula con importes negativos; se propone rechazarlos. No corregir sin aprobación.
        saldoDisponible = normalizar("saldoDisponible", saldoDisponible, CENTAVOS);
        valorEmbargos = normalizar("valorEmbargos", valorEmbargos, CENTAVOS);
        if (valorMatricula == null && !EDUCACION.equals(motivo)) {
            valorMatricula = BigDecimal.ZERO;
        }
        valorMatricula = normalizar("valorMatricula", valorMatricula, 0);
        montoSolicitado = normalizar("montoSolicitado", montoSolicitado, 0);
        normalizar("saldoDisponible - valorEmbargos", saldoDisponible.subtract(valorEmbargos), CENTAVOS);
    }

    /** Sin importes, para que no lleguen a los logs. */
    @Override
    public String toString() {
        return "SolicitudRetiro[motivo=" + motivo + ", fechaRadicacion=" + fechaRadicacion + "]";
    }

    private static void exigir(String campo, Object valor) {
        if (valor == null) {
            throw new DatoInvalidoException(campo, "es obligatorio");
        }
    }

    /** Un motivo desconocido es válido (R01), pero no un texto que no se pueda guardar. */
    private static void validarMotivo(String motivo) {
        exigir("motivo", motivo);
        if (motivo.length() > LARGO_MAXIMO_MOTIVO || motivo.chars().anyMatch(Character::isISOControl)) {
            throw new DatoInvalidoException(
                    "motivo", "admite como máximo " + LARGO_MAXIMO_MOTIVO + " caracteres, sin caracteres de control");
        }
    }

    private static void validarFecha(String campo, LocalDate fecha) {
        exigir(campo, fecha);
        if (fecha.getYear() < 1 || fecha.getYear() > ANIO_MAXIMO) {
            throw new DatoInvalidoException(campo, "el año debe estar entre 1 y " + ANIO_MAXIMO);
        }
    }

    /** Comprueba que el importe cabe en el campo del legado y le fija su escala, para que no dependa de cómo se escribió. */
    private static BigDecimal normalizar(String campo, BigDecimal importe, int decimales) {
        exigir(campo, importe);
        BigDecimal normalizado = importe.stripTrailingZeros();
        if (normalizado.scale() > decimales) {
            throw new DatoInvalidoException(campo, "admite como máximo " + decimales + " decimales");
        }
        // En long: con exponentes extremos (1E+2147483647) la resta en int se desborda y evade el límite.
        if ((long) normalizado.precision() - normalizado.scale() > ENTEROS) {
            throw new DatoInvalidoException(campo, "admite como máximo " + ENTEROS + " dígitos enteros");
        }
        return normalizado.setScale(decimales);
    }
}
