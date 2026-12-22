package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;

/** Calendario de festivos vigente, cargado por Flyway desde docs/festivos-colombia-2025-2027.csv (D-02). */
public class JdbcCalendarioFestivos implements CalendarioFestivos {

    private static final String SQL = "SELECT COUNT(*) FROM festivo WHERE fecha = ?";

    private final JdbcTemplate jdbc;

    public JdbcCalendarioFestivos(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean esFestivo(LocalDate fecha) {
        Integer cantidad = jdbc.queryForObject(SQL, Integer.class, fecha);
        return cantidad != null && cantidad > 0;
    }
}
