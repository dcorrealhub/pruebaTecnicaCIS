package co.com.proteccion.cis.retiros.paridad;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;
import co.com.proteccion.cis.retiros.domain.model.SolicitudRetiro;
import co.com.proteccion.cis.retiros.domain.service.SimuladorRetiro;
import co.com.proteccion.cis.retiros.infrastructure.calendario.CalendarioFestivosLegado;

/** Compara el dominio real con la salida del legado en todos los casos dorados. */
class ParidadTest {

    private static final Path DORADOS = Path.of("..", "golden", "casos.csv");
    private static final Path OBTENIDO = Path.of("target", "paridad", "obtenido.csv");
    private static final int TOTAL_CASOS = 200;
    private static final String ENCABEZADO = "caso_id,fecha_radicacion,motivo,fecha_afiliacion,saldo_disponible,"
            + "valor_embargos,valor_matricula,monto_solicitado,"
            + "esperado_codigo,esperado_monto_aprobado,esperado_fecha_valoracion";

    @Test
    @DisplayName("Los 200 casos dorados coinciden en código, monto y fecha")
    void paridadTotal() throws IOException {
        List<String> lineas = Files.readAllLines(DORADOS, StandardCharsets.UTF_8);
        assertThat(lineas.get(0)).isEqualTo(ENCABEZADO);

        SimuladorRetiro simulador = SimuladorRetiro.conReglasDelLegado(new CalendarioFestivosLegado());
        List<String> esperados = new ArrayList<>();
        List<String> obtenidos = new ArrayList<>();
        for (String linea : lineas.subList(1, lineas.size())) {
            String[] c = linea.split(",", -1);
            esperados.add(String.join(",", c[0], c[8], c[9], c[10]));
            obtenidos.add(c[0] + "," + describir(simulador.simular(solicitud(c))));
        }
        guardar(obtenidos);

        assertThat(esperados).hasSize(TOTAL_CASOS).doesNotHaveDuplicates();
        assertThat(obtenidos).containsExactlyElementsOf(esperados);
    }

    private static SolicitudRetiro solicitud(String[] c) {
        return new SolicitudRetiro(
                LocalDate.parse(c[1]), c[2], LocalDate.parse(c[3]),
                new BigDecimal(c[4]), new BigDecimal(c[5]), new BigDecimal(c[6]), new BigDecimal(c[7]));
    }

    private static String describir(ResultadoSimulacion r) {
        String fecha = r.fechaValoracion() == null ? "" : r.fechaValoracion().toString();
        return r.codigo() + "," + r.montoAprobado().toPlainString() + "," + fecha;
    }

    /** Se guarda antes de comparar para poder generar el reporte también cuando hay diferencias. */
    private static void guardar(List<String> obtenidos) throws IOException {
        Files.createDirectories(OBTENIDO.getParent());
        List<String> salida = new ArrayList<>(
                List.of("caso_id,obtenido_codigo,obtenido_monto_aprobado,obtenido_fecha_valoracion"));
        salida.addAll(obtenidos);
        Files.write(OBTENIDO, salida, StandardCharsets.UTF_8);
    }
}
