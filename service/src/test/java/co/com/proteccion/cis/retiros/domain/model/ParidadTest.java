package co.com.proteccion.cis.retiros.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import co.com.proteccion.cis.retiros.Fuentes;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Ejecuta los 200 casos dorados contra el dominio y deja lo obtenido en target/paridad/obtenidos.csv.
 * Cada caso debe dar el valor del legado o, si está declarado, el de spec/diferencias-aceptadas.csv.
 */
class ParidadTest {

    private static final List<String> SALIDAS = List.of("codigo", "monto_aprobado", "fecha_valoracion");

    @Test
    @DisplayName("Paridad: 191 casos como el legado y exactamente las 9 diferencias declaradas")
    void paridadConLosCasosDorados() throws IOException {
        Map<String, List<String>> legado = porCaso("golden/casos.csv", "esperado_");
        Map<String, List<String>> declaradas = porCaso("spec/diferencias-aceptadas.csv", "");
        Map<String, List<String>> obtenidos = simularCasosDorados();
        guardar(obtenidos);

        Map<String, List<String>> esperados = new LinkedHashMap<>(legado);
        esperados.putAll(declaradas);
        long coincidencias = legado.keySet().stream().filter(id -> legado.get(id).equals(obtenidos.get(id))).count();
        System.out.printf("Paridad: %d de %d casos coinciden con el legado; %d diferencias declaradas%n",
                coincidencias, legado.size(), declaradas.size());

        assertThat(legado).hasSize(200);
        assertThat(obtenidos).isEqualTo(esperados);
        assertThat(declaradas).allSatisfy((id, valor) -> assertThat(valor).isNotEqualTo(legado.get(id)));
        assertThat(coincidencias).isEqualTo(191);
    }

    private static Map<String, List<String>> simularCasosDorados() {
        SimuladorRetiro simulador = new SimuladorRetiro();
        Calendario calendario = Fuentes.calendario();
        Map<String, List<String>> obtenidos = new LinkedHashMap<>();
        for (Map<String, String> c : Fuentes.csv("golden/casos.csv")) {
            ResultadoSimulacion r = simulador.simular(Solicitudes.de(c.get("fecha_radicacion"), c.get("motivo"),
                    c.get("fecha_afiliacion"), c.get("saldo_disponible"), c.get("valor_embargos"),
                    c.get("valor_matricula"), c.get("monto_solicitado")), calendario);
            obtenidos.put(c.get("caso_id"), List.of(r.codigo().name(), r.montoAprobado().toPlainString(),
                    r.fechaValoracion() == null ? "" : r.fechaValoracion().toString()));
        }
        return obtenidos;
    }

    private static Map<String, List<String>> porCaso(String ruta, String prefijo) {
        Map<String, List<String>> casos = new LinkedHashMap<>();
        for (Map<String, String> fila : Fuentes.csv(ruta)) {
            List<String> valores = SALIDAS.stream().map(s -> fila.get(prefijo + s)).toList();
            assertThat(casos.put(fila.get("caso_id"), valores)).as("caso repetido en " + ruta).isNull();
        }
        return casos;
    }

    private static void guardar(Map<String, List<String>> obtenidos) throws IOException {
        List<String> lineas = new ArrayList<>();
        lineas.add("caso_id," + String.join(",", SALIDAS));
        obtenidos.forEach((id, valores) -> lineas.add(id + "," + String.join(",", valores)));
        Path archivo = Path.of("target", "paridad", "obtenidos.csv");
        Files.createDirectories(archivo.getParent());
        Files.write(archivo, lineas);
    }
}
