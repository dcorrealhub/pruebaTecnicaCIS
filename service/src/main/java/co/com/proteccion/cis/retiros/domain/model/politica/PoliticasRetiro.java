package co.com.proteccion.cis.retiros.domain.model.politica;

import java.util.Objects;

/** Las cuatro políticas activas (spec, sección 7). Cada una se elige por separado. */
public record PoliticasRetiro(
        PoliticaEmbargos embargos,
        PoliticaFestivos festivos,
        PoliticaRedondeo redondeo,
        PoliticaAntiguedad antiguedad) {

    public PoliticasRetiro {
        Objects.requireNonNull(embargos, "embargos");
        Objects.requireNonNull(festivos, "festivos");
        Objects.requireNonNull(redondeo, "redondeo");
        Objects.requireNonNull(antiguedad, "antiguedad");
    }

    /** Valores aprobados en ADR-0001. */
    public static PoliticasRetiro aprobadas() {
        return new PoliticasRetiro(PoliticaEmbargos.RECHAZAR, PoliticaFestivos.VIGENTE, PoliticaRedondeo.TRUNCAR,
                PoliticaAntiguedad.MES_CALENDARIO);
    }

    /** Comportamiento original de RETCES01. */
    public static PoliticasRetiro legado() {
        return new PoliticasRetiro(PoliticaEmbargos.LEGADO, PoliticaFestivos.LEGADO, PoliticaRedondeo.TRUNCAR,
                PoliticaAntiguedad.MES_CALENDARIO);
    }

    public PoliticasRetiro con(PoliticaEmbargos nueva) {
        return new PoliticasRetiro(nueva, festivos, redondeo, antiguedad);
    }

    public PoliticasRetiro con(PoliticaFestivos nueva) {
        return new PoliticasRetiro(embargos, nueva, redondeo, antiguedad);
    }

    public PoliticasRetiro con(PoliticaRedondeo nueva) {
        return new PoliticasRetiro(embargos, festivos, nueva, antiguedad);
    }

    public PoliticasRetiro con(PoliticaAntiguedad nueva) {
        return new PoliticasRetiro(embargos, festivos, redondeo, nueva);
    }
}
