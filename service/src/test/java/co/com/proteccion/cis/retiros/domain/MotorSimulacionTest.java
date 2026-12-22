package co.com.proteccion.cis.retiros.domain;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.MotorSimulacion;
import co.com.proteccion.cis.retiros.domain.model.PoliticaSimulacion;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Pruebas unitarias de las reglas RN-xx y casos borde CB-xx de spec/spec.md (sin Spring). */
class MotorSimulacionTest {

    private static final Set<LocalDate> FESTIVOS = Set.of(LocalDate.parse("2026-06-29"), LocalDate.parse("2026-05-01"));
    private final MotorSimulacion motor = new MotorSimulacion(PoliticaSimulacion.corregida(), FESTIVOS::contains);

    /** Solicitud base válida: vivienda, afiliado desde 2010, radicada un día ≤ 25. */
    private static SolicitudRetiro solicitud(String motivo, String saldo, String embargos, String matricula,
                                             String monto, String radicacion, String afiliacion) {
        return new SolicitudRetiro(LocalDate.parse(radicacion), motivo, LocalDate.parse(afiliacion),
                new BigDecimal(saldo), new BigDecimal(embargos), new BigDecimal(matricula), new BigDecimal(monto));
    }

    private static SolicitudRetiro vivienda(String saldo, String embargos, String monto) {
        return solicitud("VI", saldo, embargos, "0", monto, "2026-03-10", "2010-01-15");
    }

    @Nested
    class Rechazos {

        @Test
        void rn01_montoCeroEsR04() {
            assertThat(motor.simular(vivienda("1000000", "0", "0")).codigo()).isEqualTo(CodigoResultado.R04);
        }

        @Test
        void rn01_montoNegativoEsR04() {
            assertThat(motor.simular(vivienda("1000000", "0", "-50000")).codigo()).isEqualTo(CodigoResultado.R04);
        }

        @Test
        void cb01_montoInvalidoTienePrioridadSobreMotivoInvalido() {
            var r = motor.simular(solicitud("XX", "1000000", "0", "0", "0", "2026-03-10", "2010-01-15"));
            assertThat(r.codigo()).isEqualTo(CodigoResultado.R04);
        }

        @Test
        void rn02_calamidadDomesticaNoEstaActivaEsR01() {
            var r = motor.simular(solicitud("CA", "1000000", "0", "0", "100000", "2026-03-10", "2010-01-15"));
            assertThat(r.codigo()).isEqualTo(CodigoResultado.R01);
        }

        @Test
        void cb11_motivoEnMinusculasOConEspaciosEsR01() {
            assertThat(motor.simular(solicitud("vi", "1000000", "0", "0", "100000", "2026-03-10", "2010-01-15")).codigo())
                    .isEqualTo(CodigoResultado.R01);
            assertThat(motor.simular(solicitud("V ", "1000000", "0", "0", "100000", "2026-03-10", "2010-01-15")).codigo())
                    .isEqualTo(CodigoResultado.R01);
        }

        @Test
        void cb02_saldoIgualAEmbargosEsR03() {
            assertThat(motor.simular(vivienda("5000000.00", "5000000.00", "100000")).codigo())
                    .isEqualTo(CodigoResultado.R03);
        }

        @Test
        void cb03_d01_embargosMayoresQueSaldoEsR03() {
            ResultadoSimulacion r = motor.simular(vivienda("129823063.35", "214520042.24", "2612000"));
            assertThat(r.codigo()).isEqualTo(CodigoResultado.R03);
            assertThat(r.montoAprobado()).isEqualByComparingTo("0");
            assertThat(r.fechaValoracion()).isNull();
        }

        @Test
        void cb03_politicaLegadoReplicaValorAbsoluto() {
            var legado = new MotorSimulacion(PoliticaSimulacion.legado(), f -> false);
            assertThat(legado.simular(vivienda("129823063.35", "214520042.24", "2612000")).codigo())
                    .isEqualTo(CodigoResultado.A00);
        }

        @Test
        void rn05_viviendaConOnceMesesEsR02() {
            var r = motor.simular(solicitud("VI", "1000000", "0", "0", "100000", "2026-10-11", "2026-06-19"));
            assertThat(r.codigo()).isEqualTo(CodigoResultado.R02);
        }

        @Test
        void rn10_sinSaldoTienePrioridadSobreAntiguedad() {
            var r = motor.simular(solicitud("VI", "100", "100", "0", "50", "2026-10-11", "2026-06-19"));
            assertThat(r.codigo()).isEqualTo(CodigoResultado.R03);
        }

        @Test
        void rn06_educacionNoExigeAntiguedad() {
            var r = motor.simular(solicitud("ED", "1000000", "0", "500000", "100000", "2026-10-11", "2026-10-01"));
            assertThat(r.codigo()).isEqualTo(CodigoResultado.A00);
        }
    }

    @Nested
    class Calculo {

        @Test
        void rn04_maximoSeTruncaNoSeRedondea_C001() {
            // (150847591.79 - 41071678.71) x 0.90 = 98798321.772 -> 98798321 (redondeando sería ...322)
            ResultadoSimulacion r = motor.simular(vivienda("150847591.79", "41071678.71", "107668404"));
            assertThat(r.codigo()).isEqualTo(CodigoResultado.A01);
            assertThat(r.montoAprobado()).isEqualByComparingTo("98798321");
        }

        @Test
        void rn08_montoDentroDelMaximoEsA00() {
            ResultadoSimulacion r = motor.simular(vivienda("22212395.12", "8591500.05", "1300000"));
            assertThat(r.codigo()).isEqualTo(CodigoResultado.A00);
            assertThat(r.montoAprobado()).isEqualByComparingTo("1300000");
        }

        @Test
        void rn08_montoIgualAlMaximoEsA00() {
            // 1000000 x 0.90 = 900000 exacto
            assertThat(motor.simular(vivienda("1000000", "0", "900000")).codigo()).isEqualTo(CodigoResultado.A00);
        }

        @Test
        void rn06_educacionTopadaPorMatricula_C002() {
            var r = motor.simular(solicitud("ED", "80326654.62", "23497585.40", "9490000", "39522000",
                    "2025-11-26", "2018-02-15"));
            assertThat(r.codigo()).isEqualTo(CodigoResultado.A01);
            assertThat(r.montoAprobado()).isEqualByComparingTo("9490000");
        }

        @Test
        void cb10_educacionConMatriculaMayorQueMaximoUsaMaximo() {
            var r = motor.simular(solicitud("ED", "4420367.31", "0", "10974000", "8431559", "2025-10-11", "2010-03-05"));
            assertThat(r.montoAprobado()).isEqualByComparingTo("3978330");
        }

        @Test
        void cb09_educacionConMatriculaCeroReplicaLegadoA01ConCero() {
            var r = motor.simular(solicitud("ED", "1000000", "0", "0", "100000", "2026-03-10", "2010-01-15"));
            assertThat(r.codigo()).isEqualTo(CodigoResultado.A01);
            assertThat(r.montoAprobado()).isEqualByComparingTo("0");
        }

        @Test
        void cb04_c03_antiguedadEnMesesDeCalendarioIgnoraDias_C014() {
            var r = motor.simular(solicitud("VI", "103032869.42", "0", "0", "5466000", "2026-10-17", "2025-10-18"));
            assertThat(r.codigo()).isEqualTo(CodigoResultado.A00);
        }
    }

    @Nested
    class FechaValoracion {

        private LocalDate valoracion(String radicacion) {
            return motor.simular(solicitud("VI", "1000000", "0", "0", "100000", radicacion, "2010-01-15"))
                    .fechaValoracion();
        }

        @Test
        void cb05_dia25SeValoraElMismoDia() {
            assertThat(valoracion("2026-09-25")).isEqualTo("2026-09-25");
        }

        @Test
        void cb07_diaMenorOIgual25EnFinDeSemanaSeValoraElMismoDia() {
            assertThat(valoracion("2025-02-08")).isEqualTo("2025-02-08"); // sábado
        }

        @Test
        void rn09_despuesDelCorteSiguienteDiaHabil() {
            assertThat(valoracion("2025-11-26")).isEqualTo("2025-11-27");
        }

        @Test
        void cb06_despuesDelCorteSaltaFinDeSemanaYCambiaDeMes() {
            assertThat(valoracion("2025-11-29")).isEqualTo("2025-12-01"); // sábado -> lunes
        }

        @Test
        void cb08_d02_saltaFestivoVigente_C030() {
            assertThat(valoracion("2026-06-26")).isEqualTo("2026-06-30"); // viernes; lunes 29 festivo
        }

        @Test
        void cb08_d02_saltaFestivoYFinDeSemana_C024() {
            assertThat(valoracion("2026-04-30")).isEqualTo("2026-05-04"); // 1 de mayo festivo + fin de semana
        }
    }
}
