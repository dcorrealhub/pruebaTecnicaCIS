package co.com.proteccion.cis.retiros.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Validación estructural (spec, sección 2)")
class SolicitudRetiroTest {

    @ParameterizedTest(name = "{0} = [{1}]")
    @CsvSource(nullValues = "ausente", value = {
            "fechaRadicacion, ausente",
            "fechaRadicacion, +10000-01-01",
            "fechaAfiliacion, ausente",
            "fechaAfiliacion, 0000-01-01",
            "motivo, ausente",
            "motivo, ''",
            "motivo, '  '",
            "motivo, VIV",
            "saldoDisponible, ausente",
            "saldoDisponible, -0.01",
            "saldoDisponible, 0.001",
            "saldoDisponible, 10000000000000.00",
            "valorEmbargos, ausente",
            "valorEmbargos, -0.01",
            "valorMatricula, ausente",
            "valorMatricula, -1",
            "valorMatricula, 0.5",
            "montoSolicitado, ausente",
            "montoSolicitado, 0.5",
            "montoSolicitado, 10000000000000",
            "montoSolicitado, 1E+999999999",
            "montoSolicitado, 1E-999999999"
    })
    void rechazaEstructuraInvalida(String campo, String valor) {
        assertThatThrownBy(() -> solicitudCon(campo, valor))
                .isInstanceOfSatisfying(SolicitudInvalidaException.class,
                        e -> assertThat(e.campo()).isEqualTo(campo));
    }

    @Test
    @DisplayName("Admite los límites de la tabla y normaliza la escala")
    void admiteLimites() {
        assertThat(solicitudCon("saldoDisponible", "9999999999999.99").saldoDisponible())
                .isEqualTo(new BigDecimal("9999999999999.99"));
        assertThat(solicitudCon("saldoDisponible", "1E+3").saldoDisponible()).isEqualTo(new BigDecimal("1000.00"));
        assertThat(solicitudCon("montoSolicitado", "9999999999999").montoSolicitado())
                .isEqualTo(new BigDecimal("9999999999999"));
    }

    @Test
    @DisplayName("RN-01 y RN-02: monto no positivo y motivo desconocido no son errores de estructura")
    void admiteRechazosDeNegocio() {
        assertThat(solicitudCon("montoSolicitado", "-50000").montoSolicitado()).isEqualTo(new BigDecimal("-50000"));
        assertThat(solicitudCon("motivo", "vi").motivo()).isEqualTo("vi");
    }

    private static SolicitudRetiro solicitudCon(String campo, String valor) {
        return new SolicitudRetiro(
                fecha(campo.equals("fechaRadicacion") ? valor : "2025-08-08"),
                campo.equals("motivo") ? valor : "VI",
                fecha(campo.equals("fechaAfiliacion") ? valor : "2020-01-15"),
                numero(campo.equals("saldoDisponible") ? valor : "1000000.00"),
                numero(campo.equals("valorEmbargos") ? valor : "0"),
                numero(campo.equals("valorMatricula") ? valor : "0"),
                numero(campo.equals("montoSolicitado") ? valor : "500000"));
    }

    private static LocalDate fecha(String valor) {
        return valor == null ? null : LocalDate.parse(valor);
    }

    private static BigDecimal numero(String valor) {
        return valor == null ? null : new BigDecimal(valor);
    }
}
