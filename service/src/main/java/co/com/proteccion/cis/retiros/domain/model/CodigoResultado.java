package co.com.proteccion.cis.retiros.domain.model;

/**
 * Códigos de resultado del legado (sección "Códigos de resultado" de spec/spec.md).
 * R99 (solicitud no existe) no aparece aquí: en el microservicio es un 404 de la consulta
 * por id, no un resultado calculado por el simulador — ver spec/spec.md, "Modelo de datos".
 */
public enum CodigoResultado {
    A00,
    A01,
    R01,
    R02,
    R03,
    R04
}
