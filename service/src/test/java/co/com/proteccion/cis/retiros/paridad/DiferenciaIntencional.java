package co.com.proteccion.cis.retiros.paridad;

import java.util.Map;

/** Las diferencias que la spec §3 autoriza en modo objetivo, con el resultado que cada decisión predice. */
record DiferenciaIntencional(String decision, Salida prediccion) {

    static final Map<String, String> CAUSAS = Map.of(
            "D-01", "Embargos mayores o iguales al saldo: se rechaza. El legado usa el valor absoluto y aprueba.",
            "D-02", "La valoración salta festivos vigentes. La tabla del legado termina en 2024.");

    static final Map<String, DiferenciaIntencional> POR_CASO = Map.of(
            "C034", sinSaldo(),
            "C061", sinSaldo(),
            "C170", sinSaldo(),
            "C188", sinSaldo(),
            "C024", festivo("A01", "7755000", "2026-05-04"),
            "C030", festivo("A00", "31824000", "2026-06-30"),
            "C080", festivo("A01", "17963000", "2026-11-03"),
            "C109", festivo("A00", "48942000", "2025-07-01"),
            "C115", festivo("A01", "2559000", "2026-06-30"));

    private static DiferenciaIntencional sinSaldo() {
        return new DiferenciaIntencional("D-01", new Salida("R03", "0", ""));
    }

    private static DiferenciaIntencional festivo(String codigo, String monto, String fecha) {
        return new DiferenciaIntencional("D-02", new Salida(codigo, monto, fecha));
    }
}
