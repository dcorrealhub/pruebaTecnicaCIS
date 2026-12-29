import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * Compara las columnas esperado_X de un CSV dorado con las columnas obtenido_X de otro CSV.
 * Uso: java CompararParidad.java dorados.csv obtenido.csv columna_clave
 */
public class CompararParidad {

    private static final String ESPERADO = "esperado_";
    private static final String OBTENIDO = "obtenido_";

    public static void main(String[] args) {
        PrintStream salida = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        PrintStream error = new PrintStream(System.err, true, StandardCharsets.UTF_8);
        if (args.length != 3) {
            error.println("Uso: java CompararParidad.java dorados.csv obtenido.csv columna_clave");
            System.exit(2);
        }
        try {
            Tabla dorados = Tabla.leer(Path.of(args[0]), args[2]);
            Tabla obtenido = Tabla.leer(Path.of(args[1]), args[2]);
            System.exit(comparar(dorados, obtenido, salida) ? 0 : 1);
        } catch (IOException | IllegalArgumentException e) {
            error.println("No se pudo comparar: " + e.getMessage());
            System.exit(2);
        }
    }

    private static boolean comparar(Tabla dorados, Tabla obtenido, PrintStream salida) {
        List<String> campos = dorados.columnas().stream()
                .filter(c -> c.startsWith(ESPERADO))
                .map(c -> c.substring(ESPERADO.length()))
                .toList();
        if (campos.isEmpty() || dorados.filas().isEmpty()) {
            throw new IllegalArgumentException("los dorados no tienen filas o columnas " + ESPERADO + "*");
        }
        for (String campo : campos) {
            if (!obtenido.columnas().contains(OBTENIDO + campo)) {
                throw new IllegalArgumentException("falta la columna " + OBTENIDO + campo);
            }
        }

        List<String> diferencias = new ArrayList<>();
        int coinciden = 0;
        for (var caso : dorados.filas().entrySet()) {
            Map<String, String> real = obtenido.filas().get(caso.getKey());
            if (real == null) {
                diferencias.add("| " + caso.getKey() + " | (caso) | presente | ausente |");
                continue;
            }
            int previas = diferencias.size();
            for (String campo : campos) {
                String e = caso.getValue().get(ESPERADO + campo);
                String o = real.get(OBTENIDO + campo);
                if (!e.equals(o)) {
                    diferencias.add("| " + caso.getKey() + " | " + campo + " | " + mostrar(e) + " | " + mostrar(o) + " |");
                }
            }
            if (diferencias.size() == previas) {
                coinciden++;
            }
        }
        var sobrantes = new TreeSet<>(obtenido.filas().keySet());
        sobrantes.removeAll(dorados.filas().keySet());
        sobrantes.forEach(c -> diferencias.add("| " + c + " | (caso) | ausente | presente |"));

        salida.println("# Reporte de paridad\n");
        salida.println("- Campos comparados: " + String.join(", ", campos));
        salida.println("- Casos en paridad: **" + coinciden + " de " + dorados.filas().size() + "**");
        if (!diferencias.isEmpty()) {
            salida.println("\n| Caso | Campo | Esperado | Obtenido |\n| --- | --- | --- | --- |");
            diferencias.forEach(salida::println);
        }
        return diferencias.isEmpty();
    }

    private static String mostrar(String valor) {
        return valor.isEmpty() ? "(vacío)" : valor;
    }

    private record Tabla(List<String> columnas, Map<String, Map<String, String>> filas) {

        static Tabla leer(Path ruta, String clave) throws IOException {
            if (!Files.isRegularFile(ruta)) {
                throw new IllegalArgumentException("no existe " + ruta);
            }
            List<String> lineas = Files.readAllLines(ruta, StandardCharsets.UTF_8);
            if (lineas.isEmpty()) {
                throw new IllegalArgumentException(ruta + " está vacío");
            }
            List<String> columnas = separar(lineas.get(0).replace("\uFEFF", ""), ruta);
            if (!columnas.contains(clave)) {
                throw new IllegalArgumentException(ruta + " no tiene la columna " + clave);
            }
            Map<String, Map<String, String>> filas = new LinkedHashMap<>();
            for (int i = 1; i < lineas.size(); i++) {
                if (lineas.get(i).isBlank()) {
                    continue;
                }
                List<String> valores = separar(lineas.get(i), ruta);
                if (valores.size() != columnas.size()) {
                    throw new IllegalArgumentException(ruta + ", línea " + (i + 1) + ": número de columnas incorrecto");
                }
                Map<String, String> fila = new LinkedHashMap<>();
                for (int c = 0; c < columnas.size(); c++) {
                    fila.put(columnas.get(c), valores.get(c));
                }
                if (filas.put(fila.get(clave), fila) != null) {
                    throw new IllegalArgumentException(ruta + ": clave repetida " + fila.get(clave));
                }
            }
            return new Tabla(columnas, filas);
        }

        private static List<String> separar(String linea, Path ruta) {
            if (linea.indexOf('"') >= 0) {
                throw new IllegalArgumentException(ruta + " usa comillas, que este comparador no admite");
            }
            return List.of(linea.split(",", -1));
        }
    }
}
