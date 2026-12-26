package co.com.proteccion.cis.retiros.infrastructure.web;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.math.BigDecimal;

/**
 * Monto que cabe en el tipo legado: hasta 13 enteros y los decimales indicados. Juzga el valor y no la
 * escritura (100.0 es entero), y mide la magnitud sin expandir números como 1E+2147483647.
 */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = Monto.Validador.class)
@interface Monto {

    int decimales() default 0;

    boolean admiteNegativos() default false;

    String message();

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<Monto, BigDecimal> {

        private static final int MAXIMO_ENTEROS = 13;

        private int decimales;
        private boolean admiteNegativos;

        @Override
        public void initialize(Monto monto) {
            decimales = monto.decimales();
            admiteNegativos = monto.admiteNegativos();
        }

        @Override
        public boolean isValid(BigDecimal valor, ConstraintValidatorContext contexto) {
            if (valor == null || valor.signum() == 0) {
                return true;
            }
            // Primero la magnitud: quitar ceros a 100E+2147483647 desborda la escala y falla
            long enteros = (long) valor.precision() - valor.scale();
            return enteros <= MAXIMO_ENTEROS
                    && valor.stripTrailingZeros().scale() <= decimales
                    && (admiteNegativos || valor.signum() > 0);
        }
    }
}
