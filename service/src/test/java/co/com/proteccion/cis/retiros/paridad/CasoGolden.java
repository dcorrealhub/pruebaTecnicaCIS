package co.com.proteccion.cis.retiros.paridad;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Fila de golden/casos.csv. La fecha esperada es {@code null} en los rechazos. */
public record CasoGolden(
        String casoId,
        SolicitudRetiro solicitud,
        CodigoResultado codigo,
        BigDecimal montoAprobado,
        LocalDate fechaValoracion) {

    public record DiferenciaFecha(LocalDate golden, LocalDate esperada) {
    }

    /** El legado no salta festivos 2025+; nosotros sí (decisión P1). */
    public static final Map<String, DiferenciaFecha> DIFERENCIAS_CONOCIDAS = Map.of(
            "C024", diferencia("2026-05-01", "2026-05-04"),
            "C030", diferencia("2026-06-29", "2026-06-30"),
            "C080", diferencia("2026-11-02", "2026-11-03"),
            "C109", diferencia("2025-06-30", "2025-07-01"),
            "C115", diferencia("2026-06-29", "2026-06-30"));

    public static List<CasoGolden> cargar() {
        try {
            List<CasoGolden> casos = Files.readAllLines(Path.of("..", "golden", "casos.csv")).stream()
                    .skip(1)
                    .filter(linea -> !linea.isBlank())
                    .map(CasoGolden::leer)
                    .toList();
            if (casos.size() != 200) {
                throw new IllegalStateException("El golden debe tener 200 casos y tiene " + casos.size());
            }
            return casos;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static CasoGolden leer(String linea) {
        String[] c = linea.split(",", -1);
        var solicitud = new SolicitudRetiro(
                LocalDate.parse(c[1]), c[2], LocalDate.parse(c[3]),
                new BigDecimal(c[4]), new BigDecimal(c[5]), new BigDecimal(c[6]), new BigDecimal(c[7]));
        return new CasoGolden(c[0], solicitud, CodigoResultado.valueOf(c[8]), new BigDecimal(c[9]),
                c[10].isBlank() ? null : LocalDate.parse(c[10]));
    }

    private static DiferenciaFecha diferencia(String golden, String esperada) {
        return new DiferenciaFecha(LocalDate.parse(golden), LocalDate.parse(esperada));
    }
}
