package co.com.proteccion.cis.retiros.paridad;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;

/** Las tres columnas que se comparan contra el golden. Una fecha vacía significa sin fecha. */
record Salida(String codigo, String monto, String fecha) {

    static Salida de(ResultadoSimulacion resultado) {
        return new Salida(
                resultado.codigo().name(),
                resultado.montoAprobado().setScale(0).toPlainString(),
                resultado.fechaValoracion().map(Object::toString).orElse(""));
    }

    String texto() {
        return codigo + " / " + monto + " / " + (fecha.isEmpty() ? "sin fecha" : fecha);
    }
}
