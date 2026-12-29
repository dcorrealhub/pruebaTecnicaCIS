package co.com.proteccion.cis.retiros.soporte;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Un caso de {@code golden/casos.csv}: la solicitud y la salida que produce hoy el legado. */
public record CasoDorado(String id, SolicitudRetiro solicitud, Salida legado) {

    /** Los tres campos de salida del legado, comparables entre sí. */
    public record Salida(String codigo, BigDecimal monto, LocalDate fechaValoracion) {

        public static Salida de(ResultadoSimulacion resultado) {
            return new Salida(resultado.codigo().name(), resultado.montoAprobado(), resultado.fechaValoracion());
        }

        public static Salida de(String codigo, String monto, String fecha) {
            return new Salida(codigo, new BigDecimal(monto), fecha.isEmpty() ? null : LocalDate.parse(fecha));
        }
    }

    static CasoDorado desdeCsv(String linea) {
        String[] c = linea.split(",", -1);
        if (c.length != 11) {
            throw new IllegalArgumentException("Caso dorado mal formado: " + linea);
        }
        return new CasoDorado(c[0],
                new SolicitudRetiro(LocalDate.parse(c[1]), c[2], LocalDate.parse(c[3]), new BigDecimal(c[4]),
                        new BigDecimal(c[5]), new BigDecimal(c[6]), new BigDecimal(c[7])),
                Salida.de(c[8], c[9], c[10].strip()));
    }
}
