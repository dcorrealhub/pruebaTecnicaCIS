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

    private static final int ENTEROS = 13;
    private static final int CENTAVOS = 2;
    private static final int ANIO_MAXIMO = 9999;
    private static final LocalDate ULTIMA_FECHA = LocalDate.of(ANIO_MAXIMO, 12, 31);

    public SolicitudRetiro {
        validarFecha("fechaRadicacion", fechaRadicacion);
        if (!fechaRadicacion.isBefore(ULTIMA_FECHA)) {
            throw new DatoInvalidoException("fechaRadicacion", "no deja un día posterior para la valoración");
        }
        exigir("motivo", motivo);
        validarFecha("fechaAfiliacion", fechaAfiliacion);
        // MEJORA M5: el legado calcula con importes negativos; se propone rechazarlos. No corregir sin aprobación.
        validarImporte("saldoDisponible", saldoDisponible, CENTAVOS);
        validarImporte("valorEmbargos", valorEmbargos, CENTAVOS);
        if (valorMatricula == null && !EDUCACION.equals(motivo)) {
            valorMatricula = BigDecimal.ZERO;
        }
        validarImporte("valorMatricula", valorMatricula, 0);
        validarImporte("montoSolicitado", montoSolicitado, 0);
        validarImporte("saldoDisponible - valorEmbargos", saldoDisponible.subtract(valorEmbargos), CENTAVOS);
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

    private static void validarFecha(String campo, LocalDate fecha) {
        exigir(campo, fecha);
        if (fecha.getYear() < 1 || fecha.getYear() > ANIO_MAXIMO) {
            throw new DatoInvalidoException(campo, "el año debe estar entre 1 y " + ANIO_MAXIMO);
        }
    }

    private static void validarImporte(String campo, BigDecimal importe, int decimales) {
        exigir(campo, importe);
        BigDecimal normalizado = importe.stripTrailingZeros();
        if (normalizado.scale() > decimales) {
            throw new DatoInvalidoException(campo, "admite como máximo " + decimales + " decimales");
        }
        // En long: con exponentes extremos (1E+2147483647) la resta en int se desborda y evade el límite.
        if ((long) normalizado.precision() - normalizado.scale() > ENTEROS) {
            throw new DatoInvalidoException(campo, "admite como máximo " + ENTEROS + " dígitos enteros");
        }
    }
}
