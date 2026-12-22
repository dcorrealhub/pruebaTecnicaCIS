package co.com.proteccion.cis.retiros.domain.model;

/**
 * Interruptores de paridad (ADR 0001). Por defecto se corrige el legado.
 *
 * @param netoAbsolutoLegado true replica el %abs de RETCES01 (aprueba aunque los embargos superen el saldo, C-01).
 */
public record PoliticaSimulacion(boolean netoAbsolutoLegado) {

    public static PoliticaSimulacion corregida() {
        return new PoliticaSimulacion(false);
    }

    public static PoliticaSimulacion legado() {
        return new PoliticaSimulacion(true);
    }
}
