package co.com.proteccion.cis.retiros.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SolicitudRetiroTest {

    @Test
    @DisplayName("Sección 4.1: saldo y embargos llevan 2 decimales; matrícula y monto, ninguno")
    void normalizaDecimales() {
        SolicitudRetiro s = Solicitudes.de("2026-03-10", "ED", "2020-01-01", "1000", "0.5", "500.0", "1E+2");

        assertThat(s.saldoDisponible().toString()).isEqualTo("1000.00");
        assertThat(s.valorEmbargos().toString()).isEqualTo("0.50");
        assertThat(s.valorMatricula().toString()).isEqualTo("500");
        assertThat(s.montoSolicitado().toString()).isEqualTo("100");
    }

    @Test
    @DisplayName("Un monto con decimales de más falla; nunca se redondea en silencio")
    void noRedondea() {
        assertThatThrownBy(() -> Solicitudes.vivienda("1000.005", "0", "100")).isInstanceOf(ArithmeticException.class);
        assertThatThrownBy(() -> Solicitudes.vivienda("1000", "0", "100.5")).isInstanceOf(ArithmeticException.class);
    }
}
