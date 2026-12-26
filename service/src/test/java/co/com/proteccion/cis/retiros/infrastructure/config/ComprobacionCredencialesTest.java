package co.com.proteccion.cis.retiros.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.mock.env.MockEnvironment;

/** Usa un entorno simulado: no depende de las variables del equipo ni se conecta a una base. */
class ComprobacionCredencialesTest {

    private static final String MENSAJE = "Faltan variables de entorno obligatorias o están vacías: ";

    @ParameterizedTest(name = "DB_USER=[{0}], DB_PASSWORD=[{1}]: falta {2}")
    @DisplayName("Una credencial ausente, vacía o en blanco detiene el arranque; el mensaje solo la nombra")
    @CsvSource(nullValues = "ausente", value = {
            "ausente, valor-sintetico, DB_USER",
            "'', valor-sintetico, DB_USER",
            "'  ', valor-sintetico, DB_USER",
            "valor-sintetico, ausente, DB_PASSWORD",
            "valor-sintetico, '', DB_PASSWORD",
            "valor-sintetico, '  ', DB_PASSWORD",
            "ausente, ausente, 'DB_USER, DB_PASSWORD'"
    })
    void faltaUnaCredencial(String usuario, String clave, String faltantes) {
        assertThatThrownBy(() -> ComprobacionCredenciales.comprobar(entorno(usuario, clave)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage(MENSAJE + faltantes);
    }

    @Test
    @DisplayName("Con las dos credenciales, el arranque continúa")
    void credencialesCompletas() {
        assertThatCode(() -> ComprobacionCredenciales.comprobar(entorno("usuario", "clave"))).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("El arranque se detiene antes de crear la conexión")
    void antesDeConectarse() {
        var conexionCreada = new AtomicBoolean();

        assertThatThrownBy(() -> arrancar(entorno("usuario", null), conexionCreada))
                .hasStackTraceContaining(MENSAJE + "DB_PASSWORD");
        assertThat(conexionCreada).isFalse();

        arrancar(entorno("usuario", "clave"), conexionCreada);
        assertThat(conexionCreada).isTrue();
    }

    @Test
    @DisplayName("El perfil test no exige credenciales")
    void perfilDePruebas() {
        var entorno = entorno(null, null);
        entorno.setActiveProfiles("test");
        var conexionCreada = new AtomicBoolean();

        arrancar(entorno, conexionCreada);

        assertThat(conexionCreada).isTrue();
    }

    /** Arranca un contexto con la comprobación y un objeto que ocupa el lugar de la conexión. */
    private static void arrancar(MockEnvironment entorno, AtomicBoolean conexionCreada) {
        try (var contexto = new AnnotationConfigApplicationContext()) {
            contexto.setEnvironment(entorno);
            contexto.registerBean("conexion", Object.class, () -> {
                conexionCreada.set(true);
                return new Object();
            });
            contexto.register(ComprobacionCredenciales.class);
            contexto.refresh();
        }
    }

    private static MockEnvironment entorno(String usuario, String clave) {
        var entorno = new MockEnvironment();
        if (usuario != null) {
            entorno.setProperty("DB_USER", usuario);
        }
        if (clave != null) {
            entorno.setProperty("DB_PASSWORD", clave);
        }
        return entorno;
    }
}
