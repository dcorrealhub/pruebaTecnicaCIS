package co.com.proteccion.cis.retiros.domain.model;

import co.com.proteccion.cis.retiros.domain.port.CalendarioNoDisponibleException;
import co.com.proteccion.cis.retiros.infrastructure.calendario.CalendarioFestivosCsv;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SimuladorRetiroTest {

    private final SimuladorRetiro simulador =
            new SimuladorRetiro(List.of(new ReglaVivienda(), new ReglaEducacion()));
    private final CalendarioFestivosCsv calendario =
            new CalendarioFestivosCsv("/festivos-colombia-2025-2027.csv");

    @DisplayName("Ejemplos Gherkin de la spec, sección 7 (RN-01 a RN-09)")
    @ParameterizedTest(name = "{0}: {8}")
    @CsvSource(delimiter = '|', nullValues = "-", textBlock = """
            # RN-01 y RN-09: monto inválido
            C065 | 2026-08-29 | VI | 2022-08-17 | 67629780.03 | 0.00 | 0 | 0 | R04 | 0 | -
            C105 | 2025-03-26 | VI | 2011-05-14 | 61356641.40 | 0.00 | 0 | -50000 | R04 | 0 | -
            # RN-02 y RN-09: motivo no válido, incluida calamidad (D5)
            C083 | 2025-08-04 | CA | 2018-02-11 | 144740906.22 | 0.00 | 0 | 16779000 | R01 | 0 | -
            C162 | 2025-11-09 | XX | 2016-11-29 | 115043908.01 | 0.00 | 0 | 34378000 | R01 | 0 | -
            # RN-03: sin saldo. C034 difiere del legado a propósito (D1)
            C034 | 2025-08-08 | VI | 2022-09-02 | 129823063.35 | 214520042.24 | 0 | 2612000 | R03 | 0 | -
            P01 | 2025-08-08 | VI | 2020-01-15 | 1000000.00 | 1000000.00 | 0 | 500000 | R03 | 0 | -
            # RN-04 y RN-07: el máximo se trunca (D3)
            C001 | 2025-09-24 | VI | 2009-03-28 | 150847591.79 | 41071678.71 | 0 | 107668404 | A01 | 98798321 | 2025-09-24
            P02 | 2025-08-08 | VI | 2020-01-15 | 1.00 | 0.00 | 0 | 500000 | A01 | 0 | 2025-08-08
            # RN-05: antigüedad en meses calendario (D4)
            C041 | 2025-10-02 | VI | 2025-05-09 | 98767226.79 | 0.00 | 0 | 98007304 | R02 | 0 | -
            C014 | 2026-10-17 | VI | 2025-10-18 | 103032869.42 | 0.00 | 0 | 5466000 | A00 | 5466000 | 2026-10-17
            P03 | 2026-09-24 | VI | 2025-10-01 | 1000000.00 | 0.00 | 0 | 500000 | R02 | 0 | -
            # RN-06: tope por matrícula
            C006 | 2025-08-07 | ED | 2007-03-05 | 58800732.87 | 0.00 | 19593000 | 57727361 | A01 | 19593000 | 2025-08-07
            C015 | 2025-10-11 | ED | 2010-03-05 | 4420367.31 | 0.00 | 10974000 | 8431559 | A01 | 3978330 | 2025-10-11
            P04 | 2025-08-08 | ED | 2020-01-15 | 1000000.00 | 0.00 | 0 | 500000 | A01 | 0 | 2025-08-08
            # RN-07: aprobado por el valor solicitado
            C003 | 2025-02-08 | VI | 2006-11-12 | 22212395.12 | 8591500.05 | 0 | 1300000 | A00 | 1300000 | 2025-02-08
            C010 | 2025-11-21 | ED | 2022-12-17 | 5553609.47 | 2996222.87 | 18078000 | 838000 | A00 | 838000 | 2025-11-21
            # RN-08: día de corte
            C020 | 2025-11-25 | ED | 2018-09-12 | 27552817.56 | 0.00 | 3206000 | 27294270 | A01 | 3206000 | 2025-11-25
            C002 | 2025-11-26 | ED | 2018-02-15 | 80326654.62 | 23497585.40 | 9490000 | 39522000 | A01 | 9490000 | 2025-11-27
            C069 | 2025-11-29 | VI | 2010-02-03 | 88800110.19 | 0.00 | 0 | 85912641 | A01 | 79920099 | 2025-12-01
            P05 | 2025-12-31 | VI | 2020-01-15 | 1000000.00 | 0.00 | 0 | 500000 | A00 | 500000 | 2026-01-02
            # RN-08: festivos vigentes. Difieren del legado a propósito (D2)
            C024 | 2026-04-30 | ED | 2020-11-07 | 123024534.00 | 0.00 | 7755000 | 121672641 | A01 | 7755000 | 2026-05-04
            C080 | 2026-10-30 | ED | 2021-05-09 | 134208233.49 | 0.00 | 17963000 | 94364000 | A01 | 17963000 | 2026-11-03
            # Orden de evaluación: R04 antes que R01, R01 antes que R03, R03 antes que R02
            P06 | 2025-08-08 | XX | 2025-07-01 | 1000000.00 | 2000000.00 | 0 | 0 | R04 | 0 | -
            P07 | 2025-08-08 | XX | 2025-07-01 | 1000000.00 | 2000000.00 | 0 | 500000 | R01 | 0 | -
            P08 | 2025-08-08 | VI | 2025-07-01 | 1000000.00 | 2000000.00 | 0 | 500000 | R03 | 0 | -
            # Bordes propios: ED sin antigüedad (RN-06), motivo en minúscula (RN-02), saldo 0 (RN-03), año nuevo tras 2024 (RN-08)
            P09 | 2025-08-08 | ED | 2025-08-01 | 1000000.00 | 0.00 | 500000 | 500000 | A00 | 500000 | 2025-08-08
            P10 | 2025-08-08 | vi | 2020-01-15 | 1000000.00 | 0.00 | 0 | 500000 | R01 | 0 | -
            P11 | 2025-08-08 | ED | 2020-01-15 | 0.00 | 0.00 | 500000 | 500000 | R03 | 0 | -
            P12 | 2024-12-31 | VI | 2020-01-15 | 1000000.00 | 0.00 | 0 | 900000 | A00 | 900000 | 2025-01-02
            """)
    void resultadoDeLaSimulacion(String caso, LocalDate radicacion, String motivo, LocalDate afiliacion,
                                 BigDecimal saldo, BigDecimal embargos, BigDecimal matricula, BigDecimal solicitado,
                                 CodigoResultado codigo, BigDecimal monto, LocalDate valoracion) {
        var solicitud = new SolicitudRetiro(radicacion, motivo, afiliacion, saldo, embargos, matricula, solicitado);

        assertThat(simulador.simular(solicitud, calendario::esFestivo))
                .isEqualTo(new ResultadoSimulacion(codigo, monto, valoracion));
    }

    @Test
    @DisplayName("RN-08: sin calendario del año necesario falla en lugar de valorar")
    void sinCalendario() {
        var solicitud = aprobable(LocalDate.of(2027, 12, 31));

        assertThatThrownBy(() -> simulador.simular(solicitud, calendario::esFestivo))
                .isInstanceOf(CalendarioNoDisponibleException.class)
                .hasMessageContaining("2028");
    }

    @Test
    @DisplayName("RN-08: hasta el día 25 no consulta el calendario")
    void hastaElCorteNoNecesitaCalendario() {
        var fecha = LocalDate.of(2030, 1, 25);

        assertThat(simulador.simular(aprobable(fecha), calendario::esFestivo).fechaValoracion()).isEqualTo(fecha);
    }

    private static SolicitudRetiro aprobable(LocalDate radicacion) {
        return new SolicitudRetiro(radicacion, "VI", LocalDate.of(2020, 1, 15),
                new BigDecimal("1000000.00"), BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("500000"));
    }
}
