package co.com.proteccion.cis.retiros.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Solicitud de retiro parcial con estructura válida (spec, sección 2).
 * Un motivo desconocido o un monto no positivo sí se admiten: son rechazos de negocio (RN-01, RN-02).
 */
public record SolicitudRetiro(
        LocalDate fechaRadicacion,
        String motivo,
        LocalDate fechaAfiliacion,
        BigDecimal saldoDisponible,
        BigDecimal valorEmbargos,
        BigDecimal valorMatricula,
        BigDecimal montoSolicitado) {

    private static final int ENTEROS = 13;
    private static final int CENTAVOS = 2;
    private static final int PESOS = 0;
    private static final int LONGITUD_MOTIVO = 2;
    private static final int ANIO_MAXIMO = 9999;

    public SolicitudRetiro {
        validarFecha("fechaRadicacion", fechaRadicacion);
        validarFecha("fechaAfiliacion", fechaAfiliacion);
        exigir("motivo", motivo);
        if (motivo.isBlank() || motivo.length() != LONGITUD_MOTIVO) {
            throw new SolicitudInvalidaException("motivo", "debe tener exactamente 2 caracteres");
        }
        if (motivo.chars().anyMatch(SolicitudRetiro::noEsTexto)) {
            throw new SolicitudInvalidaException("motivo", "contiene caracteres no admitidos");
        }
        saldoDisponible = noNegativo("saldoDisponible", dinero("saldoDisponible", saldoDisponible, CENTAVOS));
        valorEmbargos = noNegativo("valorEmbargos", dinero("valorEmbargos", valorEmbargos, CENTAVOS));
        valorMatricula = noNegativo("valorMatricula", dinero("valorMatricula", valorMatricula, PESOS));
        montoSolicitado = dinero("montoSolicitado", montoSolicitado, PESOS);
    }

    /** Sin montos ni saldos: este texto puede terminar en un log. */
    @Override
    public String toString() {
        return "SolicitudRetiro[datos omitidos]";
    }

    /** PostgreSQL no puede guardar el carácter nulo ni mitades de un par sustituto. */
    private static boolean noEsTexto(int caracter) {
        return Character.isISOControl(caracter) || Character.isSurrogate((char) caracter);
    }

    private static void exigir(String campo, Object valor) {
        if (valor == null) {
            throw new SolicitudInvalidaException(campo, "es obligatorio");
        }
    }

    private static void validarFecha(String campo, LocalDate fecha) {
        exigir(campo, fecha);
        if (fecha.getYear() < 1 || fecha.getYear() > ANIO_MAXIMO) {
            throw new SolicitudInvalidaException(campo, "el año debe tener 4 dígitos");
        }
    }

    /** Rechaza en lugar de redondear. Comprueba el tamaño antes de ajustar la escala: 1E+999999999 agotaría la memoria. */
    private static BigDecimal dinero(String campo, BigDecimal valor, int decimales) {
        exigir(campo, valor);
        BigDecimal normalizado = valor.stripTrailingZeros();
        long enteros = (long) normalizado.precision() - normalizado.scale();
        if (normalizado.scale() > decimales || enteros > ENTEROS) {
            throw new SolicitudInvalidaException(campo,
                    "admite máximo " + ENTEROS + " enteros y " + decimales + " decimales");
        }
        return normalizado.setScale(decimales);
    }

    private static BigDecimal noNegativo(String campo, BigDecimal valor) {
        if (valor.signum() < 0) {
            throw new SolicitudInvalidaException(campo, "no puede ser negativo");
        }
        return valor;
    }
}
