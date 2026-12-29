package co.com.proteccion.cis.retiros.domain.model.regla;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.Motivo;
import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaAntiguedad;
import java.util.Optional;

/** RN-05: vivienda exige una antigüedad mínima de 12 meses. Educación no la exige (RN-06). */
final class ReglaAntiguedad implements ReglaValidacion {

    private static final int MESES_MINIMOS = 12;

    private final PoliticaAntiguedad politica;

    ReglaAntiguedad(PoliticaAntiguedad politica) {
        this.politica = politica;
    }

    @Override
    public CodigoResultado codigoRechazo() {
        return CodigoResultado.R02;
    }

    @Override
    public Optional<ReglaAplicada> evaluar(SolicitudRetiro solicitud) {
        if (!solicitud.es(Motivo.VI)) {
            return Optional.empty();
        }
        long meses = politica.meses(solicitud.fechaAfiliacion(), solicitud.fechaRadicacion());
        return Optional.of(ReglaAplicada.validacion("RN-05", meses >= MESES_MINIMOS, politica,
                "La antigüedad es de " + meses + " meses y el mínimo es " + MESES_MINIMOS + "."));
    }
}
