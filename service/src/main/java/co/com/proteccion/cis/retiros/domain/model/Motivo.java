package co.com.proteccion.cis.retiros.domain.model;

import java.util.Optional;

/**
 * Motivos de retiro actualmente soportados por el legado (regla 1 de spec/spec.md).
 * Calamidad doméstica (CA) existe en el dominio de negocio pero nunca se activó en el RPG
 * (ver docs/adr/0001-precedencia-fuentes-y-paridad-con-el-legado.md) y por eso no tiene
 * constante aquí: cualquier código fuera de VI/ED debe resolverse como motivo inválido.
 */
public enum Motivo {

    VIVIENDA("VI"),
    EDUCACION("ED");

    private final String codigo;

    Motivo(String codigo) {
        this.codigo = codigo;
    }

    public String codigo() {
        return codigo;
    }

    public static Optional<Motivo> paraCodigo(String codigo) {
        for (Motivo motivo : values()) {
            if (motivo.codigo.equals(codigo)) {
                return Optional.of(motivo);
            }
        }
        return Optional.empty();
    }
}
