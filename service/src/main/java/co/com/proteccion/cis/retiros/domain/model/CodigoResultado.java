package co.com.proteccion.cis.retiros.domain.model;

/**
 * Códigos observados en RETCES01.
 */
public enum CodigoResultado {
    APROBADO_TOTAL("A00"),
    APROBADO_PARCIAL("A01"),
    MOTIVO_NO_VALIDO("R01"),
    NO_CUMPLE_ANTIGUEDAD("R02"),
    SIN_SALDO("R03"),
    MONTO_INVALIDO("R04"),
    SOLICITUD_NO_EXISTE("R99");

    private final String codigo;

    CodigoResultado(String codigo) {
        this.codigo = codigo;
    }

    public String codigo() {
        return codigo;
    }

    public static CodigoResultado valueOfCodigo(String codigo) {
        for (CodigoResultado resultado : values()) {
            if (resultado.codigo.equals(codigo.trim())) {
                return resultado;
            }
        }
        throw new IllegalArgumentException("Código de resultado desconocido: " + codigo);
    }
}
