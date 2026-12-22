package co.com.proteccion.cis.retiros.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Interruptores del ADR 0001. Ambos en false = comportamiento corregido (por defecto).
 *
 * @param netoAbsoluto   true replica el %abs del legado (C-01)
 * @param festivosLegado true usa la tabla de festivos del RPG (2023-2024) en vez del calendario vigente (C-04)
 */
@ConfigurationProperties(prefix = "retiros.paridad")
public record PropiedadesParidad(boolean netoAbsoluto, boolean festivosLegado) {
}
