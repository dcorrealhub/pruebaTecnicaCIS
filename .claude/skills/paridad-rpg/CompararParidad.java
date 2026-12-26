import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Compara la salida de un servicio migrado con los casos dorados del legado.
 *
 * Uso: java CompararParidad.java dorados.csv obtenidos.csv diferencias.csv
 *
 *   dorados.csv      primera columna = identificador; salidas del legado en columnas "esperado_X"
 *   obtenidos.csv    identificador y las mismas salidas como "X"
 *   diferencias.csv  identificador, el valor nuevo de cada "X" y "causa"
 *
 * Cada caso debe dar exactamente lo esperado: el valor del legado o, si está declarado, el de
 * diferencias.csv. La comparación es de texto: 1000 y 1000.00 son distintos.
 * Salida: 0 = paridad demostrada, 1 = hay diferencias sin explicar, 2 = archivos no válidos.
 */
public class CompararParidad {

    private static final String PREFIJO = "esperado_";
    private static final PrintStream SALIDA = new PrintStream(System.out, true, StandardCharsets.UTF_8);

    record Tabla(String nombre, List<String> columnas, Map<String, Map<String, String>> filas) {
        List<String> valores(String id, List<String> cols, String prefijo) {
            Map<String, String> fila = filas.get(id);
            return cols.stream().map(c -> fila.get(prefijo + c)).toList();
        }
    }

    static class ArchivoNoValido extends RuntimeException {
        ArchivoNoValido(String mensaje) {
            super(mensaje);
        }
    }

    public static void main(String[] args) {
        if (args.length != 3) {
            SALIDA.println("Uso: java CompararParidad.java dorados.csv obtenidos.csv diferencias.csv");
            System.exit(2);
        }
        try {
            System.exit(comparar(leer(args[0]), leer(args[1]), leer(args[2])) ? 0 : 1);
        } catch (ArchivoNoValido | IOException e) {
            SALIDA.println("ARCHIVO NO VÁLIDO: " + e.getMessage());
            System.exit(2);
        }
    }

    static boolean comparar(Tabla dorados, Tabla obtenidos, Tabla declaradas) {
        List<String> salidas = dorados.columnas().stream()
                .filter(c -> c.startsWith(PREFIJO)).map(c -> c.substring(PREFIJO.length())).toList();
        if (salidas.isEmpty()) {
            throw new ArchivoNoValido(dorados.nombre() + " no tiene columnas " + PREFIJO + "*");
        }
        exigirColumnas(obtenidos, salidas);
        exigirColumnas(declaradas, salidas);
        exigirColumnas(declaradas, List.of("causa"));

        List<String> problemas = new ArrayList<>();
        List<String> explicadas = new ArrayList<>();
        int coincidencias = 0;

        for (String id : dorados.filas().keySet()) {
            List<String> legado = dorados.valores(id, salidas, PREFIJO);
            boolean declarada = declaradas.filas().containsKey(id);
            List<String> esperado = declarada ? declaradas.valores(id, salidas, "") : legado;

            if (declarada && esperado.equals(legado)) {
                problemas.add(id + ": declarada como diferencia, pero su valor es el del legado " + legado);
            }
            if (declarada && declaradas.filas().get(id).get("causa").isBlank()) {
                problemas.add(id + ": diferencia declarada sin causa");
            }
            if (!obtenidos.filas().containsKey(id)) {
                problemas.add(id + ": falta en " + obtenidos.nombre());
                continue;
            }
            List<String> obtenido = obtenidos.valores(id, salidas, "");
            if (obtenido.equals(legado)) {
                coincidencias++;
            }
            if (!obtenido.equals(esperado)) {
                String motivo = !declarada ? "diferencia no declarada"
                        : obtenido.equals(legado) ? "la diferencia declarada desapareció"
                        : "la diferencia declarada cambió";
                problemas.add(id + ": " + motivo + "; legado " + legado + ", esperado " + esperado
                        + ", obtenido " + obtenido);
            } else if (declarada) {
                explicadas.add("| " + id + " | " + String.join(" / ", legado) + " | "
                        + String.join(" / ", obtenido) + " | " + declaradas.filas().get(id).get("causa") + " |");
            }
        }
        sobrantes(obtenidos, dorados, problemas);
        sobrantes(declaradas, dorados, problemas);

        SALIDA.println("Columnas comparadas: " + String.join(", ", salidas));
        SALIDA.println("Casos dorados: " + dorados.filas().size());
        SALIDA.println("Coinciden con el legado: " + coincidencias);
        SALIDA.println("Diferencias declaradas y confirmadas: " + explicadas.size());
        SALIDA.println("Problemas: " + problemas.size());
        if (!explicadas.isEmpty()) {
            SALIDA.println("\n| Caso | Legado | Servicio nuevo | Causa |\n| --- | --- | --- | --- |");
            explicadas.forEach(SALIDA::println);
        }
        if (!problemas.isEmpty()) {
            SALIDA.println();
            problemas.forEach(p -> SALIDA.println("- " + p));
        }
        SALIDA.println("\nRESULTADO: " + (problemas.isEmpty() ? "PARIDAD DEMOSTRADA" : "SIN PARIDAD"));
        return problemas.isEmpty();
    }

    private static void sobrantes(Tabla tabla, Tabla dorados, List<String> problemas) {
        tabla.filas().keySet().stream().filter(id -> !dorados.filas().containsKey(id))
                .forEach(id -> problemas.add(id + ": está en " + tabla.nombre() + " y no en los casos dorados"));
    }

    private static void exigirColumnas(Tabla tabla, List<String> columnas) {
        for (String c : columnas) {
            if (!tabla.columnas().contains(c)) {
                throw new ArchivoNoValido("a " + tabla.nombre() + " le falta la columna " + c);
            }
        }
    }

    private static Tabla leer(String ruta) throws IOException {
        Path archivo = Path.of(ruta);
        if (!Files.isRegularFile(archivo)) {
            throw new ArchivoNoValido("no existe " + ruta);
        }
        String nombre = archivo.getFileName().toString();
        List<String> lineas = Files.readString(archivo, StandardCharsets.UTF_8).replace("\uFEFF", "")
                .lines().filter(l -> !l.isBlank()).toList();
        if (lineas.size() < 1) {
            throw new ArchivoNoValido(nombre + " está vacío");
        }
        List<String> columnas = separar(nombre, lineas.get(0));
        Map<String, Map<String, String>> filas = new LinkedHashMap<>();
        for (String linea : lineas.subList(1, lineas.size())) {
            List<String> celdas = separar(nombre, linea);
            if (celdas.size() != columnas.size()) {
                throw new ArchivoNoValido(nombre + ": se esperaban " + columnas.size() + " columnas en: " + linea);
            }
            Map<String, String> fila = new LinkedHashMap<>();
            for (int i = 0; i < columnas.size(); i++) {
                fila.put(columnas.get(i), celdas.get(i));
            }
            if (filas.put(celdas.get(0), fila) != null) {
                throw new ArchivoNoValido(nombre + ": caso repetido " + celdas.get(0));
            }
        }
        return new Tabla(nombre, columnas, filas);
    }

    private static List<String> separar(String nombre, String linea) {
        if (linea.contains("\"")) {
            throw new ArchivoNoValido(nombre + ": no se admiten comillas: " + linea);
        }
        return List.of(linea.split(",", -1)).stream().map(String::strip).toList();
    }
}
