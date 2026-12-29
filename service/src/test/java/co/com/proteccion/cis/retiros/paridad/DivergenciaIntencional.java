package co.com.proteccion.cis.retiros.paridad;

import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaEmbargos;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaFestivos;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticasRetiro;
import co.com.proteccion.cis.retiros.soporte.CasoDorado.Salida;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Casos que difieren del legado a propósito (spec, sección 8). Los valores se transcriben de la spec: no se
 * calculan con el código que se prueba.
 */
record DivergenciaIntencional(String caso, Motivo motivo, Salida legado, Salida corregida) {

    /** Contradicción que causa la divergencia, regla que la explica y cómo revertirla. */
    enum Motivo {
        D01("RN-03", "RECHAZAR", politicas -> politicas.con(PoliticaEmbargos.LEGADO)),
        D02("RN-09", "VIGENTE", politicas -> politicas.con(PoliticaFestivos.LEGADO));

        final String regla;
        final String politica;
        final UnaryOperator<PoliticasRetiro> revertir;

        Motivo(String regla, String politica, UnaryOperator<PoliticasRetiro> revertir) {
            this.regla = regla;
            this.politica = politica;
            this.revertir = revertir;
        }
    }

    static final Map<String, DivergenciaIntencional> DECLARADAS = Stream.of(
            festivo("C024", "A01", "7755000", "2026-05-01", "2026-05-04"),
            festivo("C030", "A00", "31824000", "2026-06-29", "2026-06-30"),
            festivo("C080", "A01", "17963000", "2026-11-02", "2026-11-03"),
            festivo("C109", "A00", "48942000", "2025-06-30", "2025-07-01"),
            festivo("C115", "A01", "2559000", "2026-06-29", "2026-06-30"),
            embargo("C034", "2612000", "2025-08-08"),
            embargo("C061", "6877000", "2026-06-19"),
            embargo("C170", "1420000", "2026-02-17"),
            embargo("C188", "4311000", "2026-09-01"))
            .collect(Collectors.toUnmodifiableMap(DivergenciaIntencional::caso, d -> d));

    private static DivergenciaIntencional festivo(String caso, String codigo, String monto, String fechaLegado,
            String fechaCorregida) {
        return new DivergenciaIntencional(caso, Motivo.D02, Salida.de(codigo, monto, fechaLegado),
                Salida.de(codigo, monto, fechaCorregida));
    }

    private static DivergenciaIntencional embargo(String caso, String montoLegado, String fechaLegado) {
        return new DivergenciaIntencional(caso, Motivo.D01, Salida.de("A00", montoLegado, fechaLegado),
                Salida.de("R03", "0", ""));
    }
}
