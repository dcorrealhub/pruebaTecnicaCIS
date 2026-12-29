package co.com.proteccion.cis.retiros.application.command;

import static co.com.proteccion.cis.retiros.SolicitudDePrueba.vivienda;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import co.com.proteccion.cis.retiros.application.seguridad.AccesoDenegadoException;
import co.com.proteccion.cis.retiros.application.seguridad.Perfil;
import co.com.proteccion.cis.retiros.application.seguridad.Usuario;
import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;

class SimularRetiroHandlerTest {

    private static final UUID ID = UUID.randomUUID();

    private final List<Simulacion> guardadas = new ArrayList<>();
    private final SimularRetiroHandler handler = new SimularRetiroHandler(
            SimuladorRetiro.conReglasDelLegado(fecha -> false), guardadas::add, () -> ID);

    @Test
    @DisplayName("SEG-02: guarda el resultado a nombre del usuario")
    void guardaLaSimulacion() {
        Simulacion simulacion = simular(vivienda().crear(), Perfil.AFILIADO);

        assertThat(guardadas).containsExactly(simulacion);
        assertThat(simulacion.id()).isEqualTo(ID);
        assertThat(simulacion.creadaPor()).isEqualTo("ana");
        assertThat(simulacion.resultado().codigo()).isEqualTo(CodigoResultado.A00);
    }

    @Test
    @DisplayName("Un rechazo de negocio también se guarda, como en el legado")
    void guardaLosRechazos() {
        simular(vivienda().motivo("CA").crear(), Perfil.AFILIADO);

        assertThat(guardadas).singleElement()
                .satisfies(s -> assertThat(s.resultado().codigo()).isEqualTo(CodigoResultado.R01));
    }

    @Test
    @DisplayName("El perfil no cambia el cálculo")
    void elPerfilNoCambiaElCalculo() {
        SolicitudRetiro solicitud = vivienda().monto("999999").crear();

        assertThat(simular(solicitud, Perfil.AFILIADO).resultado())
                .isEqualTo(simular(solicitud, Perfil.ASESOR).resultado());
    }

    @Test
    @DisplayName("SEG-01: un auditor no puede simular y no se guarda nada")
    void auditorNoSimula() {
        assertThatExceptionOfType(AccesoDenegadoException.class)
                .isThrownBy(() -> simular(vivienda().crear(), Perfil.AUDITOR));
        assertThat(guardadas).isEmpty();
    }

    private Simulacion simular(SolicitudRetiro solicitud, Perfil perfil) {
        return handler.ejecutar(new SimularRetiroCommand(solicitud, new Usuario("ana", perfil)));
    }
}
