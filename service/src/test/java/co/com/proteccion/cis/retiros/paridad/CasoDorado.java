package co.com.proteccion.cis.retiros.paridad;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.soporte.Repositorio;

/** Una fila de {@code golden/casos.csv}. */
record CasoDorado(String id, SolicitudRetiro solicitud, Salida esperada) {

    private static final String RUTA = "golden/casos.csv";
    private static final String ENCABEZADO = "caso_id,fecha_radicacion,motivo,fecha_afiliacion,saldo_disponible,"
            + "valor_embargos,valor_matricula,monto_solicitado,esperado_codigo,esperado_monto_aprobado,"
            + "esperado_fecha_valoracion";

    static List<CasoDorado> leerTodos() {
        List<String> lineas = Repositorio.lineas(RUTA);
        // Si cambian las columnas, leer por posición compararía datos equivocados.
        if (!ENCABEZADO.equals(lineas.get(0))) {
            throw new IllegalStateException("El encabezado de " + RUTA + " no es el esperado");
        }
        return lineas.stream().skip(1).filter(linea -> !linea.isBlank()).map(CasoDorado::de).toList();
    }

    private static CasoDorado de(String linea) {
        String[] columna = linea.split(",", -1);
        SolicitudRetiro solicitud = new SolicitudRetiro(
                LocalDate.parse(columna[1]),
                columna[2],
                LocalDate.parse(columna[3]),
                new BigDecimal(columna[4]),
                new BigDecimal(columna[5]),
                new BigDecimal(columna[6]),
                new BigDecimal(columna[7]));
        String monto = columna[9].isEmpty() ? "0" : columna[9];
        return new CasoDorado(columna[0], solicitud, new Salida(columna[8], monto, columna[10]));
    }
}
