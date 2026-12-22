package co.com.proteccion.cis.retiros.infrastructure.web;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Cuerpo de error. Solo lleva textos fijos: nunca el valor recibido ni detalles internos. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(String codigoResultado, String mensaje) {

    static ErrorResponse de(String mensaje) {
        return new ErrorResponse(null, mensaje);
    }
}
