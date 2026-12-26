package co.com.proteccion.cis.retiros.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.within;

import co.com.proteccion.cis.retiros.application.command.SimularRetiroHandler;
import co.com.proteccion.cis.retiros.application.query.ConsultarSimulacionHandler;
import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.Simulacion;
import co.com.proteccion.cis.retiros.domain.model.SimulacionConsultada;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.port.ConsultaSimulaciones;
import co.com.proteccion.cis.retiros.domain.port.RepositorioSimulaciones;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

/** Pruebas comunes a H2 y PostgreSQL. Cada una deshace sus cambios al terminar. */
@Transactional
abstract class PersistenciaSimulacionesContrato {

    private static final LocalDate FECHA = LocalDate.of(2026, 3, 10);

    @Autowired
    private SimularRetiroHandler simular;
    @Autowired
    private ConsultarSimulacionHandler consultar;
    @Autowired
    private RepositorioSimulaciones repositorio;
    @Autowired
    private ConsultaSimulaciones consulta;
    @Autowired
    private JdbcClient jdbc;

    @ParameterizedTest(name = "{5}: motivo \"{0}\", embargos {1}, matrícula {2}, solicitado {3}")
    @DisplayName("RN-01, RN-15: lo simulado se guarda y se consulta con el mismo resultado")
    @CsvSource({
            "VI, 0, 0, 500000, 500000, A00",
            "VI, 0, 0, 1000000, 900000, A01",
            "ED, 0, -7000, 500000, -7000, A01",
            "VI, 1000000, 0, 500000, 0, R03",
            "VI, 0, 0, 0, 0, R04",
            "vi, 0, 0, 500000, 0, R01",
            "'', 0, 0, 500000, 0, R01"
    })
    void idaYVuelta(String motivo, String embargos, String matricula, String solicitado,
            BigDecimal aprobado, CodigoResultado codigo) {
        var solicitud = new SolicitudRetiro(FECHA, motivo, LocalDate.of(2019, 5, 20), new BigDecimal("1000000"),
                new BigDecimal(embargos), new BigDecimal(matricula), new BigDecimal(solicitado));

        UUID id = simular.ejecutar(solicitud).id();

        LocalDate fecha = codigo.name().startsWith("A") ? FECHA : null;
        assertThat(consultar.ejecutar(id)).contains(new SimulacionConsultada(id, codigo, aprobado, fecha));
        assertThat(columna("motivo", id, String.class)).isEqualTo(motivo);
    }

    @Test
    @DisplayName("RN-01: un id que no existe da un resultado vacío")
    void inexistente() {
        assertThat(consultar.ejecutar(UUID.randomUUID())).isEmpty();
    }

    @ParameterizedTest(name = "importe {0}, entero {1}, fechas {2} y {3}")
    @DisplayName("C-12: la entrada se guarda exacta, hasta los límites de la spec")
    @CsvSource({
            "9999999999999.99, 9999999999999, 0001-01-01, 9999-12-31",
            "-9999999999999.99, -9999999999999, 9999-12-31, 0001-01-01",
            "0.01, 1, 1582-10-10, 1900-02-28"
    })
    void entradaExacta(BigDecimal importe, BigDecimal entero, LocalDate radicacion, LocalDate afiliacion) {
        var solicitud = new SolicitudRetiro(radicacion, "ED", afiliacion, importe, importe.negate(), entero, entero);
        var simulacion = new Simulacion(UUID.randomUUID(), solicitud,
                new ResultadoSimulacion(CodigoResultado.A00, entero, radicacion));

        repositorio.guardar(simulacion);

        UUID id = simulacion.id();
        assertThat(columna("fecha_radicacion", id, LocalDate.class)).isEqualTo(radicacion);
        assertThat(columna("fecha_afiliacion", id, LocalDate.class)).isEqualTo(afiliacion);
        assertThat(columna("saldo_disponible", id, BigDecimal.class)).isEqualTo(importe);
        assertThat(columna("valor_embargos", id, BigDecimal.class)).isEqualTo(importe.negate());
        assertThat(columna("valor_matricula", id, BigDecimal.class)).isEqualTo(entero);
        assertThat(columna("monto_solicitado", id, BigDecimal.class)).isEqualTo(entero);
        assertThat(consulta.buscar(id))
                .contains(new SimulacionConsultada(id, CodigoResultado.A00, entero, radicacion));
    }

    @ParameterizedTest(name = "saldo {0}, solicitado {1}")
    @DisplayName("C-12: un importe con decimales de más da error y no se guarda redondeado")
    @CsvSource({"1000.001, 500", "1000.00, 500.5"})
    void decimalesDeMas(BigDecimal saldo, BigDecimal solicitado) {
        var simulacion = simulacion(saldo, solicitado, ResultadoSimulacion.rechazado(CodigoResultado.R01));

        assertThatThrownBy(() -> repositorio.guardar(simulacion)).isInstanceOf(ArithmeticException.class);
        assertThat(consulta.buscar(simulacion.id())).isEmpty();
    }

    @Test
    @DisplayName("C-11: un entero escrito con decimal cero se guarda como entero")
    void decimalCero() {
        var simulacion = simulacion(BigDecimal.TEN, new BigDecimal("1000.0"),
                new ResultadoSimulacion(CodigoResultado.A00, new BigDecimal("1000.0"), FECHA));

        repositorio.guardar(simulacion);

        assertThat(consulta.buscar(simulacion.id()).orElseThrow().montoAprobado()).isEqualTo(new BigDecimal("1000"));
    }

    @Test
    @DisplayName("C-12: un importe que no cabe en la columna da error")
    void importeQueNoCabe() {
        var simulacion = simulacion(new BigDecimal("10000000000000.00"), BigDecimal.ONE,
                ResultadoSimulacion.rechazado(CodigoResultado.R01));

        assertThatThrownBy(() -> repositorio.guardar(simulacion)).isInstanceOf(DataAccessException.class);
    }

    @ParameterizedTest(name = "{0} por {1} con fecha {2}")
    @DisplayName("RN-02: la tabla rechaza un resultado incoherente, sin mostrar datos en el error")
    @CsvSource({
            "A00, 7654321, ",
            "R01, 0, 2026-03-10",
            "R01, 7654321, "
    })
    void resultadoIncoherente(CodigoResultado codigo, BigDecimal monto, LocalDate fecha) {
        var simulacion = simulacion(new BigDecimal("8765432.10"), new BigDecimal("7654321"),
                new ResultadoSimulacion(codigo, monto, fecha));

        Throwable error = catchThrowable(() -> repositorio.guardar(simulacion));

        assertThat(error).isInstanceOf(DataIntegrityViolationException.class);
        var traza = new StringWriter();
        error.printStackTrace(new PrintWriter(traza));
        assertThat(traza.toString()).doesNotContain("8765432", "7654321");
    }

    @Test
    @DisplayName("C-4: un id repetido no sobrescribe la simulación anterior")
    void idRepetido() {
        var simulacion = simulacion(BigDecimal.TEN, BigDecimal.ONE, ResultadoSimulacion.rechazado(CodigoResultado.R01));
        repositorio.guardar(simulacion);

        assertThatThrownBy(() -> repositorio.guardar(simulacion)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    @DisplayName("C-13: la base de datos asigna la fecha y hora de creación")
    void fechaDeCreacion() {
        var simulacion = simulacion(BigDecimal.TEN, BigDecimal.ONE, ResultadoSimulacion.rechazado(CodigoResultado.R01));

        repositorio.guardar(simulacion);

        assertThat(columna("creada_en", simulacion.id(), OffsetDateTime.class))
                .isCloseTo(OffsetDateTime.now(), within(1, ChronoUnit.MINUTES));
    }

    private static Simulacion simulacion(BigDecimal saldo, BigDecimal solicitado, ResultadoSimulacion resultado) {
        var solicitud = new SolicitudRetiro(
                FECHA, "VI", LocalDate.of(2019, 5, 20), saldo, BigDecimal.ZERO, BigDecimal.ZERO, solicitado);
        return new Simulacion(UUID.randomUUID(), solicitud, resultado);
    }

    /** El nombre de la columna es siempre una constante de esta clase, no un dato externo. */
    private <T> T columna(String nombre, UUID id, Class<T> tipo) {
        return jdbc.sql("SELECT " + nombre + " FROM simulacion_retiro WHERE id = :id")
                .param("id", id)
                .query((fila, numero) -> fila.getObject(1, tipo))
                .single();
    }
}
