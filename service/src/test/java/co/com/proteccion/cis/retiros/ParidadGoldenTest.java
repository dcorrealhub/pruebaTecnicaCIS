package co.com.proteccion.cis.retiros;

import co.com.proteccion.cis.retiros.application.command.SimularRetiro;
import co.com.proteccion.cis.retiros.domain.model.Resultado;
import co.com.proteccion.cis.retiros.domain.model.Solicitud;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("paridad")
class ParidadGoldenTest {
    private static final Path CORPUS = Path.of("../golden/casos.csv");
    private static final String CABECERA = "caso_id,fecha_radicacion,motivo,fecha_afiliacion,saldo_disponible,"
            + "valor_embargos,valor_matricula,monto_solicitado,esperado_codigo,esperado_monto_aprobado,"
            + "esperado_fecha_valoracion";

    @Autowired SimularRetiro comando;
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate transaccion;

    @Test
    void ejecutar200SolicitudesPorElComandoDeProduccion() throws Exception {
        String huella = huella();
        System.out.println("SHA-256 golden/casos.csv " + huella);
        String motor = jdbc.execute((ConnectionCallback<String>) conexion -> {
            var datos = conexion.getMetaData();
            return datos.getDatabaseProductName() + " " + datos.getDatabaseProductVersion();
        });
        System.out.println("Motor de paridad " + motor);
        if (Boolean.parseBoolean(System.getenv("REQUIRE_POSTGRES"))) {
            assertThat(motor).as("CI exige PostgreSQL para la paridad").startsWith("PostgreSQL ");
        }
        Map<String, Solicitud> entradas = leerEntradas();
        Map<String, Observado> obtenidos = new LinkedHashMap<>();
        List<String> errores = new ArrayList<>();
        int intentados = 0;
        for (var caso : entradas.entrySet()) {
            String clave = "G" + (++intentados);
            try {
                obtenidos.put(caso.getKey(), evaluar(clave, caso.getValue()));
            } catch (RuntimeException ex) {
                errores.add(caso.getKey() + " " + ex.getClass().getSimpleName());
            }
        }
        assertThat(huella()).isEqualTo(huella);
        comparar(entradas, obtenidos, errores, intentados);
    }

    private String huella() throws Exception {
        byte[] bytes = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(CORPUS));
        return HexFormat.of().formatHex(bytes);
    }

    private Map<String, Solicitud> leerEntradas() throws Exception {
        var entradas = new LinkedHashMap<String, Solicitud>();
        try (var lector = Files.newBufferedReader(CORPUS)) {
            assertThat(lector.readLine()).isEqualTo(CABECERA);
            String linea;
            while ((linea = lector.readLine()) != null) {
                String[] campos = linea.split(",", 9);
                assertThat(campos).hasSize(9);
                assertThat(campos[0]).isNotBlank().isNotIn(entradas.keySet());
                entradas.put(campos[0], new Solicitud(LocalDate.parse(campos[1]), campos[2],
                        LocalDate.parse(campos[3]), new BigDecimal(campos[4]), new BigDecimal(campos[5]),
                        new BigDecimal(campos[6]), new BigDecimal(campos[7])));
            }
        }
        assertThat(entradas).hasSize(200);
        return entradas;
    }

    private Observado evaluar(String clave, Solicitud entrada) {
        return transaccion.execute(estado -> {
            estado.setRollbackOnly();
            jdbc.update("""
                    INSERT INTO solicitudes (id_solicitud, fecha_radicacion, motivo, fecha_afiliacion,
                        saldo_disponible, valor_embargos, valor_matricula, monto_solicitado)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """, clave, entrada.fechaRadicacion(), entrada.motivo(), entrada.fechaAfiliacion(),
                    entrada.saldoDisponible(), entrada.valorEmbargos(), entrada.valorMatricula(),
                    entrada.montoSolicitado());
            Resultado real = comando.ejecutar(clave);
            return jdbc.queryForObject("""
                    SELECT codigo, monto_aprobado, fecha_valoracion FROM solicitudes WHERE id_solicitud = ?
                    """, (rs, fila) -> new Observado(real, rs.getString(1), rs.getBigDecimal(2),
                    rs.getObject(3, LocalDate.class)), clave);
        });
    }

    private void comparar(Map<String, Solicitud> entradas, Map<String, Observado> obtenidos,
                          List<String> errores, int intentados) throws Exception {
        int codigos = 0;
        int montos = 0;
        int fechas = 0;
        int completos = 0;
        List<String> diferencias = new ArrayList<>();
        Set<String> vistos = new HashSet<>();
        try (var lector = Files.newBufferedReader(CORPUS)) {
            lector.readLine();
            String linea;
            while ((linea = lector.readLine()) != null) {
                String[] campos = linea.split(",", -1);
                assertThat(campos).hasSize(11);
                String id = campos[0];
                assertThat(vistos.add(id)).isTrue();
                Observado observado = obtenidos.get(id);
                if (observado == null) {
                    continue;
                }
                Resultado real = observado.respuesta();
                boolean codigo = campos[8].equals(real.codigo().name()) && campos[8].equals(observado.codigo());
                BigDecimal esperado = new BigDecimal(campos[9]);
                boolean monto = esperado.compareTo(real.montoAprobado()) == 0
                        && esperado.compareTo(observado.monto()) == 0;
                boolean fecha = campos[10].equals(observable(real.codigo().name(), real.fechaValoracion()))
                        && campos[10].equals(observable(observado.codigo(), observado.fecha()));
                if (codigo) codigos++;
                if (monto) montos++;
                if (fecha) fechas++;
                if (codigo && monto && fecha) {
                    completos++;
                } else {
                    diferencias.add(id + " " + entradas.get(id) + " esperado=" + String.join(",", campos[8], campos[9], campos[10])
                            + " observado=" + observado);
                }
            }
        }
        assertThat(vistos).containsExactlyInAnyOrderElementsOf(entradas.keySet());
        int omitidos = entradas.size() - intentados;
        System.out.printf("Paridad IDs=%d intentados=%d completados=%d codigo=%d monto=%d fecha=%d "
                        + "completos=%d diferencias=%d errores=%d omitidos=%d%n",
                vistos.size(), intentados, obtenidos.size(), codigos, montos, fechas, completos,
                diferencias.size(), errores.size(), omitidos);
        errores.forEach(System.out::println);
        diferencias.forEach(System.out::println);
        assertThat(completos + diferencias.size() + errores.size() + omitidos).isEqualTo(200);
        assertThat(completos).isEqualTo(200);
    }

    private String observable(String codigo, LocalDate fecha) {
        if (codigo.startsWith("R") && LocalDate.of(1, 1, 1).equals(fecha)) {
            return "";
        }
        return fecha.toString();
    }

    private record Observado(Resultado respuesta, String codigo, BigDecimal monto, LocalDate fecha) {}
}
