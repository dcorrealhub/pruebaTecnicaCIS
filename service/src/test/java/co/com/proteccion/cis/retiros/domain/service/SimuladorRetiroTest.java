package co.com.proteccion.cis.retiros.domain.service;

import co.com.proteccion.cis.retiros.domain.model.CodigoResultado;
import co.com.proteccion.cis.retiros.domain.model.ResultadoRetiro;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SimuladorRetiroTest {
    private final SimuladorRetiro simulador = new SimuladorRetiro();

    @Test
    void montoNoPositivoTienePrecedenciaSobreMotivoYSaldo() {
        var resultado = simular(solicitud(
                "XX", "2025-06-01", "2024-01-01",
                "1000.00", "1000.00", "0", "0"));

        assertEquals(CodigoResultado.MONTO_INVALIDO, resultado.codigo());
        assertEquals(BigDecimal.ZERO, resultado.montoAprobado());
        assertNull(resultado.fechaValoracion());
    }

    @Test
    void motivoNoValidoTienePrecedenciaSobreSaldoCero() {
        var resultado = simular(solicitud(
                "CA", "2025-06-01", "2024-01-01",
                "1000.00", "1000.00", "0", "1"));

        assertEquals(CodigoResultado.MOTIVO_NO_VALIDO, resultado.codigo());
    }

    @Test
    void saldoIgualAEmbargosDevuelveR03() {
        var resultado = simular(solicitud(
                "ED", "2025-06-01", "2025-05-01",
                "500.00", "500.00", "100", "1"));

        assertEquals(CodigoResultado.SIN_SALDO, resultado.codigo());
        assertEquals(BigDecimal.ZERO, resultado.montoAprobado());
    }

    @Test
    void usaValorAbsolutoYTruncaElNoventaPorCiento() {
        var resultado = simular(solicitud(
                "VI", "2025-09-24", "2009-03-28",
                "41071678.71", "150847591.79", "0", "107668404"));

        assertEquals(CodigoResultado.APROBADO_PARCIAL, resultado.codigo());
        assertEquals(new BigDecimal("98798321"), resultado.montoAprobado());
    }

    @Test
    void viviendaUsaDiferenciaDeMesCalendarioSinCompararElDia() {
        var resultado = simular(solicitud(
                "VI", "2026-10-17", "2025-10-18",
                "100000.00", "0", "0", "1000"));

        assertEquals(CodigoResultado.APROBADO_TOTAL, resultado.codigo());
    }

    @Test
    void viviendaConOnceMesesCalendarioDevuelveR02() {
        var resultado = simular(solicitud(
                "VI", "2026-09-30", "2025-10-01",
                "100000.00", "0", "0", "1000"));

        assertEquals(CodigoResultado.NO_CUMPLE_ANTIGUEDAD, resultado.codigo());
    }

    @Test
    void educacionNoValidaAntiguedadYAplicaTopeDeMatricula() {
        var resultado = simular(solicitud(
                "ED", "2025-06-01", "2025-05-31",
                "100000.00", "0", "2500", "5000"));

        assertEquals(CodigoResultado.APROBADO_PARCIAL, resultado.codigo());
        assertEquals(new BigDecimal("2500"), resultado.montoAprobado());
    }

    @Test
    void conservaElBordeCaracterizadoDeTopeCeroYMatriculaNegativa() {
        var conMatriculaCero = simular(solicitud(
                "ED", "2025-06-01", "2025-05-31",
                "100000.00", "0", "0", "5000"));
        var conMatriculaNegativa = simular(solicitud(
                "ED", "2025-06-01", "2025-05-31",
                "100000.00", "0", "-1", "5000"));

        assertEquals(CodigoResultado.APROBADO_PARCIAL, conMatriculaCero.codigo());
        assertEquals(BigDecimal.ZERO, conMatriculaCero.montoAprobado());
        assertEquals(CodigoResultado.APROBADO_PARCIAL, conMatriculaNegativa.codigo());
        assertEquals(new BigDecimal("-1"), conMatriculaNegativa.montoAprobado());
    }

    @Test
    void conservaFechaHastaElDiaVeinticincoAunqueSeaFinDeSemana() {
        var resultado = simular(solicitud(
                "ED", "2025-05-25", "2025-05-24",
                "100000.00", "0", "10000", "1000"));

        assertEquals(LocalDate.parse("2025-05-25"), resultado.fechaValoracion());
    }

    @Test
    void avanzaLuegoDelCorteHastaDiaLaborableYOmiteFestivoRpg() {
        var finDeSemana = simular(solicitud(
                "ED", "2025-05-30", "2025-05-29",
                "100000.00", "0", "10000", "1000"));
        var festivoEmbebido = simular(solicitud(
                "ED", "2023-12-31", "2023-12-30",
                "100000.00", "0", "10000", "1000"));

        assertEquals(LocalDate.parse("2025-06-02"), finDeSemana.fechaValoracion());
        assertEquals(LocalDate.parse("2024-01-02"), festivoEmbebido.fechaValoracion());
    }

    @Test
    void enumeraElCodigoR99Caracterizado() {
        assertEquals("R99", CodigoResultado.SOLICITUD_NO_EXISTE.codigo());
    }

    private ResultadoRetiro simular(SolicitudRetiro solicitud) {
        return simulador.simular(solicitud);
    }

    private SolicitudRetiro solicitud(
            String motivo,
            String radicacion,
            String afiliacion,
            String saldo,
            String embargos,
            String matricula,
            String monto) {
        return new SolicitudRetiro(
                "UT00000001",
                LocalDate.parse(radicacion),
                motivo,
                LocalDate.parse(afiliacion),
                new BigDecimal(saldo),
                new BigDecimal(embargos),
                new BigDecimal(matricula),
                new BigDecimal(monto));
    }
}
