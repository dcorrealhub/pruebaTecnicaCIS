package co.com.proteccion.cis.retiros;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Acceso a los casos dorados y a las diferencias aceptadas, tal como están en la raíz del repositorio. */
public final class CasosDorados {

    /** Salida comparable: código, monto y fecha, vacía en rechazos. */
    public record Salida(String codigo, String monto, String fecha) {
    }

    public record Caso(String id, String fechaRadicacion, String motivo, String fechaAfiliacion, String saldo,
            String embargos, String matricula, String monto, Salida dorado) {

        public Solicitudes solicitud() {
            return Solicitudes.vivienda().radicadaEl(fechaRadicacion).motivo(motivo).afiliadoEl(fechaAfiliacion)
                    .saldo(saldo).embargos(embargos).matricula(matricula).monto(monto);
        }
    }

    private CasosDorados() {
    }

    public static List<Caso> leer() {
        return filas("../golden/casos.csv").stream()
                .map(c -> new Caso(c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7], new Salida(c[8], c[9], c[10])))
                .toList();
    }

    public static Map<String, Salida> diferenciasAceptadas() {
        return filas("../spec/diferencias-paridad.csv").stream()
                .collect(Collectors.toMap(c -> c[0], c -> new Salida(c[1], c[2], c[3])));
    }

    private static List<String[]> filas(String ruta) {
        try {
            return Files.readAllLines(Path.of(ruta)).stream().skip(1).filter(linea -> !linea.isBlank())
                    .map(linea -> linea.strip().split(",", -1)).toList();
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
