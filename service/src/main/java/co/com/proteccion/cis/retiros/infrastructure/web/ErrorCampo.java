package co.com.proteccion.cis.retiros.infrastructure.web;

/** Un campo inválido. El mensaje explica la regla de formato y nunca repite el valor recibido. */
public record ErrorCampo(String campo, String mensaje) {
}
