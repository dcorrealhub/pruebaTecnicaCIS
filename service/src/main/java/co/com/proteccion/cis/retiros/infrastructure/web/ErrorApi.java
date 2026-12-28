package co.com.proteccion.cis.retiros.infrastructure.web;

import java.util.List;

public record ErrorApi(String codigo, String mensaje, List<String> detalles) {
}
