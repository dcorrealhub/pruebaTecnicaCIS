package co.com.proteccion.cis.retiros.paridad;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import co.com.proteccion.cis.retiros.domain.model.CalculadoraFechaValoracion;
import co.com.proteccion.cis.retiros.domain.model.SimuladorRetiroParcial;
import co.com.proteccion.cis.retiros.domain.port.Calendario;
import co.com.proteccion.cis.retiros.domain.port.PoliticaSaldoNeto;

/** Resultado de correr todos los casos con una política de saldo y un calendario. */
record EjecucionModo(String nombre, int casos, int festivos, List<Diferencia> diferencias) {

    record Diferencia(String caso, Salida esperada, Salida obtenida) {
    }

    static EjecucionModo ejecutar(String nombre, List<CasoDorado> casos, Set<LocalDate> festivos,
            PoliticaSaldoNeto politica, Calendario calendario) {
        var simulador = new SimuladorRetiroParcial(politica, new CalculadoraFechaValoracion(calendario));
        List<Diferencia> diferencias = casos.stream()
                .map(caso -> new Diferencia(
                        caso.id(), caso.esperada(), Salida.de(simulador.simular(caso.solicitud()))))
                .filter(diferencia -> !diferencia.esperada().equals(diferencia.obtenida()))
                .toList();
        return new EjecucionModo(nombre, casos.size(), festivos.size(), diferencias);
    }

    int coincidencias() {
        return casos - diferencias.size();
    }
}
