package co.com.proteccion.cis.retiros.domain.model.regla;

import static co.com.proteccion.cis.retiros.soporte.SolicitudDePrueba.aprobable;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponibleException;
import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ReglaAplicada;
import co.com.proteccion.cis.retiros.domain.model.ResultadoRegla;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaAntiguedad;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaEmbargos;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaFestivos;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticaRedondeo;
import co.com.proteccion.cis.retiros.domain.model.politica.PoliticasRetiro;
import co.com.proteccion.cis.retiros.soporte.FuentesDelReto;
import co.com.proteccion.cis.retiros.soporte.SolicitudDePrueba;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Reglas RN-01 a RN-11, con énfasis en lo que los 200 casos dorados no ejercitan (spec, sección 10). */
class SimuladorRetiroTest {

    private static final PoliticasRetiro APROBADAS = PoliticasRetiro.aprobadas();

    private static ResultadoSimulacion simular(SolicitudDePrueba solicitud) {
        return simular(solicitud, APROBADAS);
    }

    private static ResultadoSimulacion simular(SolicitudDePrueba solicitud, PoliticasRetiro politicas) {
        return new SimuladorRetiro(politicas, FuentesDelReto.calendario()).simular(solicitud.crear());
    }

    private static void comprobar(ResultadoSimulacion resultado, String codigo, String monto) {
        assertThat(resultado.codigo()).isEqualTo(CodigoResultado.valueOf(codigo));
        assertThat(resultado.montoAprobado()).isEqualByComparingTo(monto);
    }

    @Nested
    @Tag("RN-01")
    class MontoSolicitado {

        @ParameterizedTest
        @ValueSource(strings = {"0", "-1", "-500000"})
        void rechazaMontosQueNoSonPositivos(String monto) {
            comprobar(simular(aprobable().monto(monto)), "R04", "0");
        }

        @Test
        void aceptaElMenorMontoPositivo() {
            comprobar(simular(aprobable().monto("1")), "A00", "1");
        }
    }

    @Nested
    @Tag("RN-02")
    class Motivo {

        @ParameterizedTest
        @ValueSource(strings = {"CA", "XX", "vi", "ed", "V", " "})
        void rechazaMotivosNoActivos(String motivo) {
            comprobar(simular(aprobable().motivo(motivo)), "R01", "0");
        }

        @ParameterizedTest
        @ValueSource(strings = {"VI", "ED"})
        void aceptaViviendaYEducacion(String motivo) {
            comprobar(simular(aprobable().motivo(motivo).matricula("9000000")), "A00", "500000");
        }
    }

    @Nested
    @Tag("RN-03")
    class SaldoNeto {

        @ParameterizedTest
        @CsvSource({"1000000.00, 1000000.00", "1000000.00, 1000000.01", "0.00, 0.00"})
        void rechazaSinSaldoNeto(String saldo, String embargos) {
            comprobar(simular(aprobable().saldo(saldo).embargos(embargos)), "R03", "0");
        }

        @Test
        void aplicaIgualAEducacion() {
            comprobar(simular(aprobable().motivo("ED").matricula("600000").embargos("2000000")), "R03", "0");
        }

        @Test
        void aceptaUnNetoPositivo() {
            comprobar(simular(aprobable().saldo("1000000.00").embargos("999000.00").monto("900")), "A00", "900");
        }

        @Test
        void enModoLegadoUsaElValorAbsoluto() {
            var legado = APROBADAS.con(PoliticaEmbargos.LEGADO);
            comprobar(simular(aprobable().saldo("0").embargos("1000000"), legado), "A00", "500000");
            comprobar(simular(aprobable().embargos("1000000"), legado), "R03", "0");
        }
    }

    @Nested
    @Tag("RN-04")
    class Maximo {

        @Test
        void truncaLosDecimales() {
            // 111,10 x 0,90 = 99,99
            comprobar(simular(aprobable().saldo("111.10")), "A01", "99");
        }

        @ParameterizedTest
        @CsvSource({"111.10, 100", "105.00, 95", "104.99, 94"})
        void redondeaAlPesoCercanoSiLaPoliticaLoPide(String saldo, String esperado) {
            comprobar(simular(aprobable().saldo(saldo), APROBADAS.con(PoliticaRedondeo.PESO_CERCANO)), "A01", esperado);
        }

        @ParameterizedTest
        @CsvSource({"0.01, 0", "1.11, 0", "1.12, 1"})
        void unNetoMinimoPuedeTruncarACero(String saldo, String esperado) {
            comprobar(simular(aprobable().saldo(saldo)), "A01", esperado);
        }

        @Test
        void conservaLaPrecisionEnElMayorSaldoPosible() {
            comprobar(simular(aprobable().saldo("9999999999999.99").monto("9999999999999")), "A01", "8999999999999");
        }
    }

    @Nested
    @Tag("RN-05")
    class Antiguedad {

        @ParameterizedTest
        @CsvSource({
            "2025-10-18, 2026-10-17, A00",
            "2025-10-31, 2026-10-01, A00",
            "2025-10-01, 2026-09-30, R02",
            "2026-03-10, 2026-03-10, R02"
        })
        void porMesCalendarioIgnoraElDia(String afiliacion, String radicacion, String codigo) {
            var resultado = simular(aprobable().afiliada(afiliacion).radicada(radicacion));
            assertThat(resultado.codigo().name()).isEqualTo(codigo);
        }

        @ParameterizedTest
        @CsvSource({
            "2025-10-18, 2026-10-17, R02",
            "2025-10-18, 2026-10-18, A00",
            "2024-02-29, 2025-02-28, R02",
            "2024-02-29, 2025-03-01, A00"
        })
        void porFechaExactaExigeElAniversario(String afiliacion, String radicacion, String codigo) {
            var resultado = simular(aprobable().afiliada(afiliacion).radicada(radicacion),
                    APROBADAS.con(PoliticaAntiguedad.FECHA_EXACTA));
            assertThat(resultado.codigo().name()).isEqualTo(codigo);
        }
    }

    @Nested
    @Tag("RN-06")
    class TopePorMatricula {

        @Test
        void educacionSeTopaConLaMatricula() {
            comprobar(simular(aprobable().motivo("ED").matricula("300000")), "A01", "300000");
        }

        @Test
        void educacionSeTopaConElMaximoSiLaMatriculaEsMayor() {
            comprobar(simular(aprobable().motivo("ED").matricula("5000000").monto("950000")), "A01", "900000");
        }

        @Test
        void educacionNoExigeAntiguedad() {
            comprobar(simular(aprobable().motivo("ED").afiliada("2026-03-01").matricula("600000")), "A00", "500000");
        }

        @Test
        void matriculaEnCeroApruebaCeroComoElLegado() {
            comprobar(simular(aprobable().motivo("ED").matricula("0")), "A01", "0");
        }

        @Test
        void viviendaIgnoraLaMatricula() {
            comprobar(simular(aprobable().matricula("1")), "A00", "500000");
        }
    }

    @Nested
    @Tag("RN-07")
    class Aprobacion {

        @ParameterizedTest
        @CsvSource({"899999, A00, 899999", "900000, A00, 900000", "900001, A01, 900000"})
        void comparaLoSolicitadoConElTope(String monto, String codigo, String aprobado) {
            comprobar(simular(aprobable().monto(monto)), codigo, aprobado);
        }
    }

    @Nested
    @Tag("RN-08")
    class FechaValoracion {

        @ParameterizedTest(name = "radicada {0} se valora {1}")
        @CsvSource({
            "2026-09-25, 2026-09-25",
            "2025-02-08, 2025-02-08",
            "2026-05-01, 2026-05-01",
            "2025-11-26, 2025-11-27",
            "2026-12-31, 2027-01-04"
        })
        void soloSeMueveDespuesDelDia25(String radicacion, String valoracion) {
            assertThat(simular(aprobable().radicada(radicacion)).fechaValoracion()).isEqualTo(valoracion);
        }
    }

    @Nested
    @Tag("RN-09")
    class DiaHabil {

        @ParameterizedTest(name = "radicada {0} se valora {1}")
        @CsvSource({
            "2025-11-28, 2025-12-01",
            "2026-04-30, 2026-05-04",
            "2025-06-27, 2025-07-01",
            "2024-03-27, 2024-04-01",
            "2023-04-30, 2023-05-02"
        })
        void saltaFinesDeSemanaYFestivos(String radicacion, String valoracion) {
            assertThat(simular(aprobable().radicada(radicacion)).fechaValoracion()).isEqualTo(valoracion);
        }

        @ParameterizedTest(name = "con la tabla del legado, radicada {0} se valora {1}")
        @CsvSource({"2024-03-27, 2024-04-01", "2026-04-30, 2026-05-01", "2027-12-31, 2028-01-03"})
        void laTablaDelLegadoSoloConoce2023Y2024(String radicacion, String valoracion) {
            var resultado = simular(aprobable().radicada(radicacion), APROBADAS.con(PoliticaFestivos.LEGADO));
            assertThat(resultado.fechaValoracion()).isEqualTo(valoracion);
        }
    }

    @Nested
    @Tag("RN-10")
    class Rechazos {

        @Test
        void unRechazoNoTieneMontoNiFecha() {
            for (var solicitud : new SolicitudDePrueba[] {aprobable().monto("0"), aprobable().motivo("CA"),
                aprobable().embargos("1000000"), aprobable().afiliada("2026-01-01")}) {
                var resultado = simular(solicitud.radicada("2026-03-30"));
                assertThat(resultado.codigo().esRechazo()).isTrue();
                assertThat(resultado.montoAprobado()).isEqualByComparingTo(BigDecimal.ZERO);
                assertThat(resultado.fechaValoracion()).isNull();
            }
        }

        @Test
        void elResultadoNoAdmiteUnRechazoConMontoOFecha() {
            var regla = new ReglaAplicada("RN-01", ResultadoRegla.NO_CUMPLE, null, "x");
            var reglas = java.util.List.of(regla);
            var fecha = LocalDate.of(2026, 1, 1);
            assertThatThrownBy(() -> new ResultadoSimulacion(CodigoResultado.R04, BigDecimal.ONE, null, reglas))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new ResultadoSimulacion(CodigoResultado.R04, BigDecimal.ZERO, fecha, reglas))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new ResultadoSimulacion(CodigoResultado.A00, BigDecimal.ONE, null, reglas))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @Tag("RN-11")
    class CalendarioSinDatos {

        @ParameterizedTest(name = "radicada {0} necesita {1}")
        @CsvSource({"2027-12-31, 2028", "2028-02-28, 2028", "2022-06-28, 2022"})
        void fallaSiFaltanLosFestivosDelAnio(String radicacion, int anio) {
            assertThatThrownBy(() -> simular(aprobable().radicada(radicacion)))
                    .isInstanceOfSatisfying(CalendarioNoDisponibleException.class,
                            e -> assertThat(e.anio()).isEqualTo(anio));
        }

        @Test
        void noFallaSiNoNecesitaElCalendario() {
            assertThat(simular(aprobable().radicada("2030-05-25")).fechaValoracion()).isEqualTo("2030-05-25");
            comprobar(simular(aprobable().radicada("2030-05-30").monto("0")), "R04", "0");
        }
    }

    /** D-06: el documento no define el orden; manda el del RPG. */
    @Nested
    @Tag("D-06")
    class OrdenDeValidacion {

        @Test
        void laPrimeraReglaQueFallaDecideElCodigo() {
            comprobar(simular(aprobable().monto("0").motivo("XX")), "R04", "0");
            comprobar(simular(aprobable().motivo("CA").embargos("1000000")), "R01", "0");
            comprobar(simular(aprobable().embargos("1000000").afiliada("2026-01-10")), "R03", "0");
        }
    }

    @Nested
    @Tag("reglasAplicadas")
    class Explicacion {

        private static String resumen(ResultadoSimulacion resultado) {
            return resultado.reglasAplicadas().stream()
                    .map(r -> r.regla() + ":" + r.resultado() + (r.politica() == null ? "" : ":" + r.politica()))
                    .reduce((a, b) -> a + " " + b).orElse("");
        }

        @Test
        void unRechazoTerminaEnLaReglaQueFallo() {
            var resultado = simular(aprobable().saldo("129823063.35").embargos("214520042.24"));
            assertThat(resumen(resultado)).isEqualTo("RN-01:CUMPLE RN-02:CUMPLE RN-03:NO_CUMPLE:RECHAZAR");
            assertThat(resultado.reglasAplicadas().getLast().detalle())
                    .isEqualTo("Los embargos superan el saldo disponible en 84696978.89.");
        }

        @Test
        void unaViviendaAprobadaDespuesDelCorteExplicaTodasSusReglas() {
            assertThat(resumen(simular(aprobable().radicada("2026-04-30")))).isEqualTo(
                    "RN-01:CUMPLE RN-02:CUMPLE RN-03:CUMPLE:RECHAZAR RN-05:CUMPLE:MES_CALENDARIO "
                            + "RN-04:APLICADA:TRUNCAR RN-07:APLICADA RN-08:APLICADA RN-09:APLICADA:VIGENTE");
        }

        @Test
        void unaEducacionAntesDelCorteNoMencionaAntiguedadNiFestivos() {
            assertThat(resumen(simular(aprobable().motivo("ED").matricula("300000")))).isEqualTo(
                    "RN-01:CUMPLE RN-02:CUMPLE RN-03:CUMPLE:RECHAZAR RN-04:APLICADA:TRUNCAR "
                            + "RN-06:APLICADA RN-07:APLICADA RN-08:APLICADA");
        }

        @Test
        void avisaCuandoElLegadoIgnoraUnEmbargoMayorQueElSaldo() {
            var resultado = simular(aprobable().saldo("0").embargos("1000000"), APROBADAS.con(PoliticaEmbargos.LEGADO));
            assertThat(resultado.reglasAplicadas().get(2).detalle()).contains("superan el saldo", "valor absoluto");
        }

        @Test
        void laListaNoSePuedeModificar() {
            var reglas = simular(aprobable()).reglasAplicadas();
            assertThatThrownBy(reglas::clear).isInstanceOf(UnsupportedOperationException.class);
        }
    }
}
