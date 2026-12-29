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
 * Limita los dígitos de un importe a los del campo del legado.
 *
 * <p>Reemplaza a {@code @Digits}, que calcula los enteros con {@code int}: un exponente extremo, como
 * {@code 1E+2147483647}, lo desborda y pasa la validación.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = Importe.Validador.class)
public @interface Importe {

    int enteros() default 13;

    int decimales();

    String message();

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /** Un valor ausente se acepta: de eso se encarga {@code @NotNull}. */
    class Validador implements ConstraintValidator<Importe, BigDecimal> {

        private int enteros;
        private int decimales;

        @Override
        public void initialize(Importe limite) {
            enteros = limite.enteros();
            decimales = limite.decimales();
        }

        @Override
        public boolean isValid(BigDecimal valor, ConstraintValidatorContext contexto) {
            return valor == null
                    || (valor.scale() <= decimales && (long) valor.precision() - valor.scale() <= enteros);
        }
    }
}
