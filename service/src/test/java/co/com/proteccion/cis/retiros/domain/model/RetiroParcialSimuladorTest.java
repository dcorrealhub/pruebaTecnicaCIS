package co.com.proteccion.cis.retiros.domain.model;

import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivosPort;
import co.com.proteccion.cis.retiros.infrastructure.persistence.CalendarioFestivosLegadoAdapter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Cubre las reglas de spec/spec.md con énfasis en los casos borde que golden/casos.csv no
 * ejercita (ver "Casos borde a cubrir con pruebas propias" en spec/spec.md). La paridad
 * contra los 200 casos dorados vive en {@link ParidadRetiroParcialTest}, no aquí.
 */
class RetiroParcialSimuladorTest {

    private static final CalendarioFestivosPort SIN_FESTIVOS = fecha -> false;

    @ParameterizedTest
    @ValueSource(strings = {"CA", "SA", "XX", "VJ"})
    void motivoNoSoportadoSeRechazaConR01(String motivoInvalido) {
        SolicitudRetiroParcial solicitud = solicitudBase(motivoInvalido, "2024-01-10", "2020-01-01",
                "10000000.00", "0.00", 0L, 1_000_000L);

        ResultadoSimulacion resultado = new RetiroParcialSimulador(SIN_FESTIVOS).simular(solicitud);

        assertThat(resultado.codigoResultado()).isEqualTo(CodigoResultado.R01);
        assertThat(resultado.montoAprobado()).isZero();
        assertThat(resultado.fechaValoracion()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L, -50_000L})
    void montoSolicitadoInvalidoSeRechazaConR04(long montoInvalido) {
        SolicitudRetiroParcial solicitud = solicitudBase("VI", "2024-01-10", "2020-01-01",
                "10000000.00", "0.00", 0L, montoInvalido);

        ResultadoSimulacion resultado = new RetiroParcialSimulador(SIN_FESTIVOS).simular(solicitud);

        assertThat(resultado.codigoResultado()).isEqualTo(CodigoResultado.R04);
    }

    @Test
    void elMontoInvalidoSeEvaluaAntesQueElMotivoInvalido() {
        // Replica el orden exacto de legacy/RETCES01.rpgle (línea 65 antes que línea 71):
        // con monto <= 0 y motivo inválido a la vez, debe ganar R04, no R01.
        SolicitudRetiroParcial solicitud = solicitudBase("XX", "2024-01-10", "2020-01-01",
                "10000000.00", "0.00", 0L, 0L);

        ResultadoSimulacion resultado = new RetiroParcialSimulador(SIN_FESTIVOS).simular(solicitud);

        assertThat(resultado.codigoResultado()).isEqualTo(CodigoResultado.R04);
    }

    @Test
    void saldoNetoCeroSeRechazaConR03() {
        SolicitudRetiroParcial solicitud = solicitudBase("VI", "2024-01-10", "2020-01-01",
                "5000000.00", "5000000.00", 0L, 1_000_000L);

        ResultadoSimulacion resultado = new RetiroParcialSimulador(SIN_FESTIVOS).simular(solicitud);

        assertThat(resultado.codigoResultado()).isEqualTo(CodigoResultado.R03);
    }

    @Test
    void embargosSuperioresAlSaldoApruebanUsandoElValorAbsoluto() {
        // Contradicción 1 de spec/spec.md: el legado NO limita el saldo neto a cero.
        SolicitudRetiroParcial solicitud = solicitudBase("VI", "2024-01-10", "2020-01-01",
                "1000000.00", "4000000.00", 0L, 1_000_000L);

        ResultadoSimulacion resultado = new RetiroParcialSimulador(SIN_FESTIVOS).simular(solicitud);

        assertThat(resultado.codigoResultado()).isEqualTo(CodigoResultado.A00);
        assertThat(resultado.montoAprobado()).isEqualTo(1_000_000L);
    }

    @Test
    void antiguedadInsuficienteParaViviendaSeRechazaConR02() {
        SolicitudRetiroParcial solicitud = solicitudBase("VI", "2024-06-01", "2024-01-01",
                "10000000.00", "0.00", 0L, 1_000_000L);

        ResultadoSimulacion resultado = new RetiroParcialSimulador(SIN_FESTIVOS).simular(solicitud);

        assertThat(resultado.codigoResultado()).isEqualTo(CodigoResultado.R02);
    }

    @Test
    void antiguedadSeCalculaPorMesesCalendarioIgnorandoElDiaDelMes() {
        // Afiliación 26/dic/2024 a radicación 3/dic/2025: 11 meses y 8 días reales, pero la
        // fórmula (añoRad-añoAfi)*12 + (mesRad-mesAfi) da exactamente 12 y debe aprobar.
        SolicitudRetiroParcial solicitud = solicitudBase("VI", "2025-12-03", "2024-12-26",
                "10000000.00", "0.00", 0L, 1_000_000L);

        ResultadoSimulacion resultado = new RetiroParcialSimulador(SIN_FESTIVOS).simular(solicitud);

        assertThat(resultado.codigoResultado()).isEqualTo(CodigoResultado.A00);
    }

    @Test
    void aprobacionTotalPorViviendaCuandoElMontoNoSuperaElTope() {
        SolicitudRetiroParcial solicitud = solicitudBase("VI", "2024-01-10", "2020-01-01",
                "10000000.00", "0.00", 0L, 5_000_000L);

        ResultadoSimulacion resultado = new RetiroParcialSimulador(SIN_FESTIVOS).simular(solicitud);

        assertThat(resultado.codigoResultado()).isEqualTo(CodigoResultado.A00);
        assertThat(resultado.montoAprobado()).isEqualTo(5_000_000L);
        assertThat(resultado.fechaValoracion()).contains(LocalDate.of(2024, 1, 10));
    }

    @Test
    void aprobacionParcialPorViviendaTruncaElTopeAlPeso() {
        // neto = 1000.01; 90% = 900.009 -> debe truncar a 900, no redondear a 900.01->900 ni a 900.
        SolicitudRetiroParcial solicitud = solicitudBase("VI", "2024-01-10", "2020-01-01",
                "1000.01", "0.00", 0L, 1_000L);

        ResultadoSimulacion resultado = new RetiroParcialSimulador(SIN_FESTIVOS).simular(solicitud);

        assertThat(resultado.codigoResultado()).isEqualTo(CodigoResultado.A01);
        assertThat(resultado.montoAprobado()).isEqualTo(900L);
    }

    @Test
    void motivoEducacionQuedaLimitadoPorElValorDeLaMatricula() {
        SolicitudRetiroParcial solicitud = solicitudBase("ED", "2024-01-10", "2020-01-01",
                "100000000.00", "0.00", 2_000_000L, 5_000_000L);

        ResultadoSimulacion resultado = new RetiroParcialSimulador(SIN_FESTIVOS).simular(solicitud);

        assertThat(resultado.codigoResultado()).isEqualTo(CodigoResultado.A01);
        assertThat(resultado.montoAprobado()).isEqualTo(2_000_000L);
    }

    @Test
    void motivoEducacionSeApruebaTotalCuandoElMontoNoSuperaLaMatricula() {
        SolicitudRetiroParcial solicitud = solicitudBase("ED", "2024-01-10", "2020-01-01",
                "100000000.00", "0.00", 2_000_000L, 1_500_000L);

        ResultadoSimulacion resultado = new RetiroParcialSimulador(SIN_FESTIVOS).simular(solicitud);

        assertThat(resultado.codigoResultado()).isEqualTo(CodigoResultado.A00);
        assertThat(resultado.montoAprobado()).isEqualTo(1_500_000L);
    }

    @Test
    void motivoEducacionConMatriculaCeroApruebaMontoCeroComoParcial() {
        // Caso borde documentado en spec/spec.md: el legado no distingue este caso de una
        // aprobación parcial normal. Se fija el comportamiento actual, no una corrección.
        SolicitudRetiroParcial solicitud = solicitudBase("ED", "2024-01-10", "2020-01-01",
                "100000000.00", "0.00", 0L, 500_000L);

        ResultadoSimulacion resultado = new RetiroParcialSimulador(SIN_FESTIVOS).simular(solicitud);

        assertThat(resultado.codigoResultado()).isEqualTo(CodigoResultado.A01);
        assertThat(resultado.montoAprobado()).isZero();
    }

    @Test
    void fechaDeValoracionNoCambiaCuandoElDiaDeRadicacionEsElDeCorteOMenor() {
        // 2024-03-25 es festivo (San José) en la tabla embebida, pero como el día (25) no
        // supera el corte, el salto de festivo/fin de semana ni siquiera se evalúa.
        SolicitudRetiroParcial solicitud = solicitudBase("VI", "2024-03-25", "2020-01-01",
                "10000000.00", "0.00", 0L, 1_000_000L);

        ResultadoSimulacion resultado = new RetiroParcialSimulador(new CalendarioFestivosLegadoAdapter()).simular(solicitud);

        assertThat(resultado.fechaValoracion()).contains(LocalDate.of(2024, 3, 25));
    }

    @Test
    void fechaDeValoracionSaltaElFinDeSemanaTrasElDiaDeCorte() {
        SolicitudRetiroParcial solicitud = solicitudBase("VI", "2026-10-30", "2020-01-01",
                "10000000.00", "0.00", 0L, 1_000_000L);

        ResultadoSimulacion resultado = new RetiroParcialSimulador(new CalendarioFestivosLegadoAdapter()).simular(solicitud);

        assertThat(resultado.fechaValoracion()).contains(LocalDate.of(2026, 11, 2));
    }

    @Test
    void fechaDeValoracionSaltaFestivosEmbebidosEncadenadosConElFinDeSemana() {
        // Radicación 27/mar/2024 (día > 25): 28 y 29 son festivo (Semana Santa) en la tabla
        // embebida, 30 y 31 son fin de semana -> la fecha de valoración cae en el 1 de abril.
        SolicitudRetiroParcial solicitud = solicitudBase("VI", "2024-03-27", "2020-01-01",
                "10000000.00", "0.00", 0L, 1_000_000L);

        ResultadoSimulacion resultado = new RetiroParcialSimulador(new CalendarioFestivosLegadoAdapter()).simular(solicitud);

        assertThat(resultado.fechaValoracion()).contains(LocalDate.of(2024, 4, 1));
    }

    private SolicitudRetiroParcial solicitudBase(String motivo, String fechaRadicacion, String fechaAfiliacion,
                                                  String saldoDisponible, String valorEmbargos,
                                                  long valorMatricula, long montoSolicitado) {
        return new SolicitudRetiroParcial(
                LocalDate.parse(fechaRadicacion),
                motivo,
                LocalDate.parse(fechaAfiliacion),
                new BigDecimal(saldoDisponible),
                new BigDecimal(valorEmbargos),
                valorMatricula,
                montoSolicitado
        );
    }
}
