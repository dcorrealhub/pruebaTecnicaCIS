package co.com.proteccion.cis.retiros.infrastructure.persistence;

import co.com.proteccion.cis.retiros.domain.model.Calendario;
import co.com.proteccion.cis.retiros.domain.port.CalendarioFestivos;
import java.time.LocalDate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class CalendarioFestivosJdbc implements CalendarioFestivos {

    private final JdbcClient jdbc;

    CalendarioFestivosJdbc(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Calendario vigente() {
        return new Calendario(jdbc.sql("SELECT fecha FROM festivo")
                .query((fila, n) -> fila.getObject("fecha", LocalDate.class))
                .set());
    }
}
