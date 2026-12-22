import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Compara la salida de un servicio migrado contra los casos dorados de su programa legado.
 * No conoce ningún programa: archivos y columnas llegan por argumento.
 * Salidas: 0 = paridad explicada, 1 = diferencias sin explicar, 2 = entrada inválida.
 */
public class Comparar {

    static final String USO = """
            Uso: java Comparar.java --esperado <csv> --obtenido <csv> --clave <columna>
                 --columnas <esperada=obtenida,...> [--aceptadas <csv>]
            """;

    static class EntradaInvalida extends RuntimeException {
        EntradaInvalida(String mensaje) {
            super(mensaje);
        }
    }

    record Aceptada(String valor, String causa) { }

    public static void main(String[] args) {
        PrintStream salida = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        int codigo;
        try {
            codigo = comparar(leerArgumentos(args), salida);
        } catch (EntradaInvalida | IOException e) {
            salida.println("ENTRADA INVÁLIDA: " + e);
            salida.print(USO);
            codigo = 2;
        }
        System.exit(codigo);
    }

    static int comparar(Map<String, String> args, PrintStream salida) throws IOException {
        String clave = args.get("--clave");
        Map<String, String> columnas = leerColumnas(args.get("--columnas"));
        var esperados = leerCsv(args.get("--esperado"), clave, columnas.keySet());
        var obtenidos = leerCsv(args.get("--obtenido"), clave, columnas.values());
        var aceptadas = leerAceptadas(args.get("--aceptadas"));

        List<String> errores = new ArrayList<>();
        List<String> explicadas = new ArrayList<>();
        Set<String> usadas = new HashSet<>();
        int iguales = 0;
        int casosExplicados = 0;

        for (var caso : esperados.entrySet()) {
            String id = caso.getKey();
            var obtenido = obtenidos.get(id);
            if (obtenido == null) {
                errores.add(id + ": falta en la salida obtenida");
                continue;
            }
            int diferencias = 0;
            int sinExplicar = 0;
            for (var par : columnas.entrySet()) {
                String antes = caso.getValue().get(par.getKey());
                String ahora = obtenido.get(par.getValue());
                if (antes.equals(ahora)) {
                    continue;
                }
                diferencias++;
                String llave = id + "|" + par.getKey();
                String detalle = "%s: %s esperado [%s], obtenido [%s]".formatted(id, par.getKey(), antes, ahora);
                Aceptada aceptada = aceptadas.get(llave);
                if (aceptada != null && aceptada.valor().equals(ahora)) {
                    usadas.add(llave);
                    explicadas.add(detalle + " (" + aceptada.causa() + ")");
                } else {
                    sinExplicar++;
                    errores.add(detalle);
                }
            }
            if (diferencias == 0) {
                iguales++;
            } else if (sinExplicar == 0) {
                casosExplicados++;
            }
        }
        obtenidos.keySet().stream().filter(id -> !esperados.containsKey(id))
                .forEach(id -> errores.add(id + ": no existe en los casos dorados"));
        aceptadas.keySet().stream().filter(llave -> !usadas.contains(llave))
                .forEach(llave -> errores.add(llave + ": diferencia aceptada que no ocurre con ese valor"));

        salida.printf("Casos: %d%nIguales: %d%nExplicados: %d%nErrores: %d%n",
                esperados.size(), iguales, casosExplicados, errores.size());
        imprimir(salida, "Diferencias explicadas", explicadas);
        imprimir(salida, "Errores", errores);
        salida.println(errores.isEmpty() ? "RESULTADO: paridad explicada" : "RESULTADO: sin paridad");
        return errores.isEmpty() ? 0 : 1;
    }

    static void imprimir(PrintStream salida, String titulo, List<String> lineas) {
        if (!lineas.isEmpty()) {
            salida.println("\n" + titulo + ":");
            lineas.forEach(linea -> salida.println("- " + linea));
        }
    }

    static Map<String, String> leerArgumentos(String[] args) {
        Set<String> obligatorios = Set.of("--esperado", "--obtenido", "--clave", "--columnas");
        Map<String, String> valores = new LinkedHashMap<>();
        for (int i = 0; i < args.length; i += 2) {
            boolean conocido = obligatorios.contains(args[i]) || args[i].equals("--aceptadas");
            if (!conocido || i + 1 == args.length) {
                throw new EntradaInvalida("argumento desconocido o sin valor: " + args[i]);
            }
            valores.put(args[i], args[i + 1]);
        }
        if (!valores.keySet().containsAll(obligatorios)) {
            throw new EntradaInvalida("faltan argumentos obligatorios");
        }
        return valores;
    }

    static Map<String, String> leerColumnas(String texto) {
        Map<String, String> columnas = new LinkedHashMap<>();
        for (String par : texto.split(",")) {
            String[] partes = par.split("=");
            if (partes.length != 2) {
                throw new EntradaInvalida("par de columnas inválido: " + par);
            }
            columnas.put(partes[0].trim(), partes[1].trim());
        }
        return columnas;
    }

    static Map<String, Aceptada> leerAceptadas(String ruta) throws IOException {
        Map<String, Aceptada> aceptadas = new LinkedHashMap<>();
        if (ruta == null) {
            return aceptadas;
        }
        for (var fila : leerFilas(ruta, List.of("clave", "columna", "valor", "causa"))) {
            if (fila.get("causa").isEmpty()) {
                throw new EntradaInvalida("diferencia aceptada sin causa: " + fila.get("clave"));
            }
            aceptadas.put(fila.get("clave") + "|" + fila.get("columna"),
                    new Aceptada(fila.get("valor"), fila.get("causa")));
        }
        return aceptadas;
    }

    static Map<String, Map<String, String>> leerCsv(String ruta, String clave, Iterable<String> columnas)
            throws IOException {
        List<String> requeridas = new ArrayList<>(List.of(clave));
        columnas.forEach(requeridas::add);
        Map<String, Map<String, String>> casos = new LinkedHashMap<>();
        for (var fila : leerFilas(ruta, requeridas)) {
            if (casos.put(fila.get(clave), fila) != null) {
                throw new EntradaInvalida("clave duplicada en " + ruta + ": " + fila.get(clave));
            }
        }
        if (casos.isEmpty()) {
            throw new EntradaInvalida("sin casos: " + ruta);
        }
        return casos;
    }

    static List<Map<String, String>> leerFilas(String ruta, List<String> requeridas) throws IOException {
        List<String> lineas = Files.readAllLines(Path.of(ruta));
        if (lineas.isEmpty()) {
            throw new EntradaInvalida("archivo vacío: " + ruta);
        }
        List<String> encabezado = separar(lineas.get(0).replace("\uFEFF", ""));
        if (!encabezado.containsAll(requeridas)) {
            throw new EntradaInvalida(ruta + " no tiene las columnas " + requeridas);
        }
        List<Map<String, String>> filas = new ArrayList<>();
        for (int i = 1; i < lineas.size(); i++) {
            if (lineas.get(i).isBlank()) {
                continue;
            }
            List<String> valores = separar(lineas.get(i));
            if (valores.size() != encabezado.size()) {
                throw new EntradaInvalida(ruta + ", línea " + (i + 1) + ": número de columnas distinto al encabezado");
            }
            Map<String, String> fila = new LinkedHashMap<>();
            for (int c = 0; c < valores.size(); c++) {
                fila.put(encabezado.get(c), valores.get(c));
            }
            filas.add(fila);
        }
        return filas;
    }

    /** Separa por comas y respeta comillas dobles. No admite saltos de línea dentro de un campo. */
    static List<String> separar(String linea) {
        List<String> campos = new ArrayList<>();
        StringBuilder campo = new StringBuilder();
        boolean entreComillas = false;
        for (int i = 0; i < linea.length(); i++) {
            char c = linea.charAt(i);
            if (c == '"' && entreComillas && i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                campo.append('"');
                i++;
            } else if (c == '"') {
                entreComillas = !entreComillas;
            } else if (c == ',' && !entreComillas) {
                campos.add(campo.toString().trim());
                campo.setLength(0);
            } else {
                campo.append(c);
            }
        }
        campos.add(campo.toString().trim());
        return campos;
    }
}
