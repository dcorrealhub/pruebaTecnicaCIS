package co.com.proteccion.cis.retiros.paridad;

import java.util.List;
import java.util.stream.Collectors;

/** Arma {@code paridad.md}. No lleva fecha ni hora para que solo cambie cuando cambia el comportamiento. */
final class ReporteParidad {

    private static final String SIN_DECISION = "DEFECTO";

    private ReporteParidad() {
    }

    static String generar(List<EjecucionModo> modos) {
        var reporte = new StringBuilder()
                .append("# Reporte de paridad — RETCES01\n\n")
                .append("Lo genera `ParidadGoldenTest`; no se edita a mano.\n\n")
                .append("| Modo | Casos leídos | Festivos cargados | Coinciden | Difieren |\n")
                .append("| --- | ---: | ---: | ---: | ---: |\n");
        modos.forEach(modo -> reporte.append("| %s | %d | %d | %d/%d | %d |%n".formatted(
                modo.nombre(), modo.casos(), modo.festivos(), modo.coincidencias(), modo.casos(),
                modo.diferencias().size())));
        modos.forEach(modo -> reporte.append(seccion(modo)));
        reporte.append("\n## Causas\n\n");
        DiferenciaIntencional.CAUSAS.keySet().stream().sorted().forEach(decision -> reporte
                .append("- **").append(decision).append(":** ")
                .append(DiferenciaIntencional.CAUSAS.get(decision)).append('\n'));
        return reporte.toString().replace("\r\n", "\n");
    }

    private static String seccion(EjecucionModo modo) {
        String titulo = "\n## Diferencias en modo " + modo.nombre() + "\n\n";
        if (modo.diferencias().isEmpty()) {
            return titulo + "Ninguna.\n";
        }
        return titulo
                + "| Caso | Esperado (golden) | Obtenido | D-xx |\n| --- | --- | --- | --- |\n"
                + modo.diferencias().stream().map(ReporteParidad::fila).collect(Collectors.joining());
    }

    private static String fila(EjecucionModo.Diferencia diferencia) {
        DiferenciaIntencional intencional = DiferenciaIntencional.POR_CASO.get(diferencia.caso());
        boolean autorizada = intencional != null && intencional.prediccion().equals(diferencia.obtenida());
        return "| " + diferencia.caso() + " | " + diferencia.esperada().texto() + " | "
                + diferencia.obtenida().texto() + " | " + (autorizada ? intencional.decision() : SIN_DECISION)
                + " |\n";
    }
}
