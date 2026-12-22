package co.com.proteccion.cis.retiros.domain.service;

import static co.com.proteccion.cis.retiros.Solicitudes.educacion;
import static co.com.proteccion.cis.retiros.Solicitudes.vivienda;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import co.com.proteccion.cis.retiros.Solicitudes;
import co.com.proteccion.cis.retiros.domain.model.CalendarioNoDisponibleException;
import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Simulación de retiro parcial")
class SimuladorRetiroTest {

    private final SimuladorRetiro simulador = new SimuladorRetiro(new CalculadorFechaValoracion(fecha -> false));

    private void verificar(Solicitudes solicitud, String codigo, String monto, String fecha) {
        ResultadoSimulacion resultado = simulador.simular(solicitud.crear());

        assertThat(resultado.codigo()).isEqualTo(CodigoResultado.valueOf(codigo));
        assertThat(resultado.montoAprobado()).isEqualByComparingTo(monto);
        assertThat(resultado.fechaValoracion()).isEqualTo(fecha == null ? null : LocalDate.parse(fecha));
    }

    private void verificarRechazo(Solicitudes solicitud, String codigo) {
        verificar(solicitud, codigo, "0", null);
    }

    @Nested
    @DisplayName("Rechazos")
    class Rechazos {

        @ParameterizedTest(name = "monto {0}")
        @ValueSource(strings = {"0", "-1", "-50000"})
        @DisplayName("RN-01: un monto menor o igual a cero se rechaza con R04")
        void montoInvalido(String monto) {
            verificarRechazo(vivienda().monto(monto), "R04");
        }

        @Test
        @DisplayName("RN-01: un peso es un monto válido")
        void montoMinimo() {
            verificar(vivienda().monto("1"), "A00", "1", "2025-06-10");
        }

        @ParameterizedTest(name = "motivo {0}")
        @ValueSource(strings = {"CA", "XX", "vi", "ed", "Vi", "V", "E"})
        @DisplayName("RN-02: un motivo distinto de VI o ED se rechaza con R01, incluida calamidad")
        void motivoNoValido(String motivo) {
            verificarRechazo(vivienda().motivo(motivo), "R01");
        }

        @ParameterizedTest(name = "saldo {0}, embargos {1}")
        @CsvSource({"1000.00, 1000.00", "1000.00, 1000.01", "1000.00, 9000.00", "0.00, 0.00"})
        @DisplayName("RN-03 y D1: sin saldo neto se rechaza con R03, también si el embargo supera el saldo")
        void sinSaldo(String saldo, String embargos) {
            verificarRechazo(vivienda().saldo(saldo).embargos(embargos), "R03");
            verificarRechazo(educacion("500000").saldo(saldo).embargos(embargos), "R03");
        }

        @ParameterizedTest(name = "afiliado {0}, radicado {1}")
        @CsvSource({"2024-07-01, 2025-06-25", "2025-06-10, 2025-06-10", "2025-12-01, 2025-06-10", "2024-12-31, 2025-01-01"})
        @DisplayName("RN-05: vivienda con menos de 12 meses se rechaza con R02")
        void antiguedadInsuficiente(String afiliacion, String radicacion) {
            verificarRechazo(vivienda().afiliadoEl(afiliacion).radicadaEl(radicacion), "R02");
        }
    }

    @Nested
    @DisplayName("Precedencia de los rechazos")
    class Precedencia {

        @Test
        @DisplayName("R04 gana sobre todos los demás")
        void montoAntesQueMotivo() {
            verificarRechazo(vivienda().monto("0").motivo("XX").embargos("2000000.00").afiliadoEl("2025-06-01"), "R04");
        }

        @Test
        @DisplayName("R01 gana sobre R03")
        void motivoAntesQueSaldo() {
            verificarRechazo(vivienda().motivo("XX").embargos("2000000.00"), "R01");
        }

        @Test
        @DisplayName("R03 gana sobre R02")
        void saldoAntesQueAntiguedad() {
            verificarRechazo(vivienda().embargos("2000000.00").afiliadoEl("2025-06-01"), "R03");
        }
    }

    @Nested
    @DisplayName("Aprobaciones")
    class Aprobaciones {

        @ParameterizedTest(name = "afiliado {0}, radicado {1}")
        @CsvSource({"2024-06-30, 2025-06-01", "2024-06-10, 2025-06-10", "2024-05-31, 2025-06-01"})
        @DisplayName("RN-05 y D4: 12 meses por año y mes bastan, aunque falten días")
        void antiguedadSuficiente(String afiliacion, String radicacion) {
            verificar(vivienda().afiliadoEl(afiliacion).radicadaEl(radicacion), "A00", "500000", radicacion);
        }

        @Test
        @DisplayName("RN-05: educación no exige antigüedad")
        void educacionSinAntiguedad() {
            verificar(educacion("600000").afiliadoEl("2025-06-10"), "A00", "500000", "2025-06-10");
        }

        @ParameterizedTest(name = "neto {0} → {1}")
        @CsvSource({"1000.00, 900", "1000.55, 900", "1000.56, 900", "1001.10, 900", "1001.11, 900", "1001.12, 901"})
        @DisplayName("RN-04 y D3: el máximo se trunca a pesos, no se redondea")
        void maximoTruncado(String saldo, String maximo) {
            verificar(vivienda().saldo(saldo).monto("5000"), "A01", maximo, "2025-06-10");
        }

        @Test
        @DisplayName("RN-04: los embargos se descuentan antes de aplicar el 90%")
        void embargosAntesDelPorcentaje() {
            verificar(vivienda().saldo("1000.00").embargos("500.00").monto("5000"), "A01", "450", "2025-06-10");
        }

        @ParameterizedTest(name = "solicita {0} con tope 900 → {1} por {2}")
        @CsvSource({"899, A00, 899", "900, A00, 900", "901, A01, 900"})
        @DisplayName("RN-07 y RN-08: se aprueba lo menor entre lo solicitado y el tope")
        void aprobacionTotalOParcial(String monto, String codigo, String aprobado) {
            verificar(vivienda().saldo("1000.00").monto(monto), codigo, aprobado, "2025-06-10");
        }

        @ParameterizedTest(name = "matrícula {0} → {1} por {2}")
        @CsvSource({"899, A01, 899", "900, A01, 900", "901, A01, 900"})
        @DisplayName("RN-06: en educación el tope es lo menor entre el máximo y la matrícula")
        void topePorMatricula(String matricula, String codigo, String aprobado) {
            verificar(educacion(matricula).saldo("1000.00").monto("5000"), codigo, aprobado, "2025-06-10");
        }

        @Test
        @DisplayName("RN-06: en vivienda la matrícula no limita el monto")
        void matriculaNoAplicaEnVivienda() {
            verificar(vivienda().matricula("100"), "A00", "500000", "2025-06-10");
        }

        @Test
        @DisplayName("CB-06: educación con matrícula 0 se aprueba por 0, igual que el legado")
        void matriculaCero() {
            verificar(educacion("0"), "A01", "0", "2025-06-10");
        }

        @Test
        @DisplayName("CB-07: un neto cuyo 90% trunca a 0 se aprueba por 0, igual que el legado")
        void netoMinimo() {
            verificar(vivienda().saldo("1.11"), "A01", "0", "2025-06-10");
        }

        @Test
        @DisplayName("Los montos más grandes que admite el legado se calculan sin perder precisión")
        void montosMaximos() {
            verificar(vivienda().saldo("9999999999999.99").monto("9999999999999"), "A01", "8999999999999", "2025-06-10");
        }
    }

    @Nested
    @DisplayName("Fecha de valoración")
    class Fecha {

        private final SimuladorRetiro sinCalendario = new SimuladorRetiro(new CalculadorFechaValoracion(fecha -> {
            throw new CalendarioNoDisponibleException(fecha.getYear());
        }));

        @Test
        @DisplayName("RN-09: una aprobación radicada después del 25 se valora el siguiente día hábil")
        void siguienteDiaHabil() {
            verificar(vivienda().radicadaEl("2025-06-26"), "A00", "500000", "2025-06-27");
        }

        @Test
        @DisplayName("CB-10: una aprobación que necesita un calendario inexistente falla")
        void aprobacionSinCalendario() {
            var solicitud = vivienda().radicadaEl("2030-01-30").crear();

            assertThatThrownBy(() -> sinCalendario.simular(solicitud)).isInstanceOf(CalendarioNoDisponibleException.class);
        }

        @Test
        @DisplayName("RN-11: un rechazo no necesita el calendario")
        void rechazoSinCalendario() {
            var resultado = sinCalendario.simular(vivienda().radicadaEl("2030-01-30").monto("0").crear());

            assertThat(resultado).isEqualTo(ResultadoSimulacion.rechazado(CodigoResultado.R04));
        }
    }
}
