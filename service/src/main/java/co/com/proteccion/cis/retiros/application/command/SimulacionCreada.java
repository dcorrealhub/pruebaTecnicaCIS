package co.com.proteccion.cis.retiros.application.command;

import co.com.proteccion.cis.retiros.domain.model.ResultadoSimulacion;

import java.util.UUID;

public record SimulacionCreada(UUID id, ResultadoSimulacion resultado) {
}
