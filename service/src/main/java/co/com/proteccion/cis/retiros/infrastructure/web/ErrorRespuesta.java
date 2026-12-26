package co.com.proteccion.cis.retiros.infrastructure.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/**
 * Cuerpo de error (spec 10.4). errores solo va en los 400 y codigoResultado solo en el 404
 * de una simulación; en los demás casos no aparecen.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorRespuesta(
        String title, int status, String detail, List<ErrorCampo> errores, String codigoResultado) {

    static ErrorRespuesta general(int status, String title, String detail) {
        return new ErrorRespuesta(title, status, detail, null, null);
    }

    static ErrorRespuesta peticionInvalida(List<ErrorCampo> errores) {
        String detail = errores.isEmpty()
                ? "El cuerpo de la petición no es un objeto JSON válido."
                : "La petición tiene campos ausentes o inválidos.";
        return new ErrorRespuesta("Petición mal formada", 400, detail, errores, null);
    }

    /** RN-01: R99 solo existe aquí; ninguna simulación guardada lo tiene. */
    static ErrorRespuesta simulacionNoEncontrada() {
        return new ErrorRespuesta("Simulación no encontrada", 404,
                "No existe una simulación con el id indicado.", null, "R99");
    }
}
