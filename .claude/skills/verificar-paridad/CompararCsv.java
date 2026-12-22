import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Compara dos CSV por identificador y muestra las diferencias en Markdown.
 * No conoce ningún programa en particular: las columnas llegan como argumentos.
 *
 * Uso: java CompararCsv.java dorado.csv obtenido.csv columna_id dorada=obtenida [dorada=obtenida ...]
 * Salida: 0 sin diferencias, 1 con diferencias, 2 si los archivos no se pueden comparar.
 */
public class CompararCsv {

    public static void main(String[] args) {
        if (args.length < 4) {
            terminarConError("Uso: dorado.csv obtenido.csv columna_id dorada=obtenida [...]");
        }
        try {
            Map<String, Map<String, String>> dorados = leer(Path.of(args[0]), args[2]);
            Map<String, Map<String, String>> obtenidos = leer(Path.of(args[1]), args[2]);
            List<String[]> pares = Arrays.stream(args).skip(3).map(CompararCsv::separarPar).toList();
            System.exit(comparar(dorados, obtenidos, pares) ? 0 : 1);
        } catch (IOException | IllegalArgumentException e) {
            terminarConError(e.getMessage());
        }
    }

    private static boolean comparar(Map<String, Map<String, String>> dorados,
                                    Map<String, Map<String, String>> obtenidos, List<String[]> pares) {
        List<String> diferencias = new ArrayList<>();
        int coinciden = 0;
        for (var dorado : dorados.entrySet()) {
            List<String> delCaso = compararCaso(dorado.getKey(), dorado.getValue(), obtenidos.get(dorado.getKey()), pares);
            diferencias.addAll(delCaso);
            coinciden += delCaso.isEmpty() ? 1 : 0;
        }
        obtenidos.keySet().stream().filter(id -> !dorados.containsKey(id))
                .forEach(id -> diferencias.add(fila(id, "(caso)", "no existe", "sobra")));

        System.out.printf("Coinciden %d de %d casos.%n", coinciden, dorados.size());
        if (!diferencias.isEmpty()) {
            System.out.printf("%n| Caso | Campo | Esperado | Obtenido |%n| --- | --- | --- | --- |%n");
            diferencias.forEach(System.out::println);
        }
        return diferencias.isEmpty();
    }

    private static List<String> compararCaso(String id, Map<String, String> dorado,
                                             Map<String, String> obtenido, List<String[]> pares) {
        if (obtenido == null) {
            return List.of(fila(id, "(caso)", "existe", "falta"));
        }
        List<String> diferencias = new ArrayList<>();
        for (String[] par : pares) {
            String esperado = valor(dorado, par[0]);
            String actual = valor(obtenido, par[1]);
            if (!iguales(esperado, actual)) {
                diferencias.add(fila(id, par[0], esperado, actual));
            }
        }
        return diferencias;
    }

    /** Los números se comparan por valor (0 y 0.00 son iguales); lo demás, como texto. */
    private static boolean iguales(String a, String b) {
        try {
            return new BigDecimal(a).compareTo(new BigDecimal(b)) == 0;
        } catch (NumberFormatException e) {
            return a.equals(b);
        }
    }

    private static Map<String, Map<String, String>> leer(Path archivo, String columnaId) throws IOException {
        List<String> lineas = Files.readAllLines(archivo, StandardCharsets.UTF_8);
        if (lineas.isEmpty()) {
            throw new IllegalArgumentException("Archivo vacío: " + archivo);
        }
        String[] columnas = lineas.get(0).replace("\uFEFF", "").split(",", -1);
        Map<String, Map<String, String>> casos = new LinkedHashMap<>();
        for (String linea : lineas.subList(1, lineas.size())) {
            if (linea.isBlank()) {
                continue;
            }
            Map<String, String> caso = leerFila(archivo, columnas, linea);
            if (casos.put(valor(caso, columnaId), caso) != null) {
                throw new IllegalArgumentException("Caso repetido en " + archivo + ": " + valor(caso, columnaId));
            }
        }
        if (casos.isEmpty()) {
            throw new IllegalArgumentException("Sin casos: " + archivo);
        }
        return casos;
    }

    /** No admite comas entre comillas: es preferible detenerse a comparar columnas corridas. */
    private static Map<String, String> leerFila(Path archivo, String[] columnas, String linea) {
        String[] valores = linea.split(",", -1);
        if (linea.contains("\"") || valores.length != columnas.length) {
            throw new IllegalArgumentException("Fila no admitida en " + archivo + ": " + linea);
        }
        Map<String, String> caso = new LinkedHashMap<>();
        for (int i = 0; i < columnas.length; i++) {
            caso.put(columnas[i].trim(), valores[i].trim());
        }
        return caso;
    }

    private static String valor(Map<String, String> caso, String columna) {
        String valor = caso.get(columna);
        if (valor == null) {
            throw new IllegalArgumentException("No existe la columna " + columna);
        }
        return valor;
    }

    private static String[] separarPar(String argumento) {
        String[] par = argumento.split("=", -1);
        if (par.length != 2) {
            throw new IllegalArgumentException("Se esperaba dorada=obtenida: " + argumento);
        }
        return par;
    }

    private static String fila(String... celdas) {
        return "| " + String.join(" | ", celdas) + " |";
    }

    private static void terminarConError(String mensaje) {
        System.err.println("ERROR: " + mensaje);
        System.exit(2);
    }
}
