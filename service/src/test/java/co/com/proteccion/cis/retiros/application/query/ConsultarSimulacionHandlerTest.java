package co.com.proteccion.cis.retiros.application.query;

import static co.com.proteccion.cis.retiros.SolicitudDePrueba.vivienda;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import co.com.proteccion.cis.retiros.application.seguridad.Perfil;
import co.com.proteccion.cis.retiros.application.seguridad.Usuario;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;

class ConsultarSimulacionHandlerTest {

    private static final UUID ID = UUID.randomUUID();

    private final SolicitudRetiro solicitud = vivienda().crear();
    private final Simulacion deAna = new Simulacion(
            ID, "ana", solicitud, SimuladorRetiro.conReglasDelLegado(fecha -> false).simular(solicitud));
    private final ConsultarSimulacionHandler handler =
            new ConsultarSimulacionHandler(id -> Optional.of(deAna).filter(s -> s.id().equals(id)));

    @ParameterizedTest(name = "{0} con perfil {1}: la ve = {2}, ve motivo e importes = {3}")
    @CsvSource({
        "ana,  AFILIADO, true,  true",
        "luis, AFILIADO, false, false",
        "ANA,  AFILIADO, false, false",
        "luis, ASESOR,   true,  true",
        "luis, AUDITOR,  true,  false"
    })
    @DisplayName("SEG-03 y SEG-04: cada perfil ve solo lo que permite la tabla")
    void permisosDeLectura(String nombre, Perfil perfil, boolean laVe, boolean veImportes) {
        Optional<SimulacionConsultada> vista = consultar(ID, nombre, perfil);

        assertThat(vista.isPresent()).isEqualTo(laVe);
        assertThat(vista.flatMap(SimulacionConsultada::importes).isPresent()).isEqualTo(veImportes);
        assertThat(vista.flatMap(SimulacionConsultada::motivo).isPresent()).isEqualTo(veImportes);
    }

    @Test
    @DisplayName("Una simulación inexistente no devuelve nada")
    void inexistente() {
        assertThat(consultar(UUID.randomUUID(), "ana", Perfil.ASESOR)).isEmpty();
    }

    private Optional<SimulacionConsultada> consultar(UUID id, String nombre, Perfil perfil) {
        return handler.ejecutar(new ConsultarSimulacionQuery(id, new Usuario(nombre, perfil)));
    }
}
