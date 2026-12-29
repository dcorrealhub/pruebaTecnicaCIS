package co.com.proteccion.cis.retiros.infrastructure.web;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Validaciones de entrada que dependen de dos campos. Cada error se asigna al campo que hay que corregir. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = SolicitudCoherente.Validador.class)
public @interface SolicitudCoherente {

    String message() default "la solicitud no es coherente";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /** Comprueba el orden de las fechas y que educación traiga la matrícula. */
    class Validador implements ConstraintValidator<SolicitudCoherente, SimulacionRequest> {

        @Override
        public boolean isValid(SimulacionRequest solicitud, ConstraintValidatorContext contexto) {
            contexto.disableDefaultConstraintViolation();
            boolean valida = true;
            if (solicitud.afiliacionPosteriorARadicacion()) {
                valida = error(contexto, "fechaAfiliacion", "no puede ser posterior a la fecha de radicación");
            }
            if (solicitud.faltaMatricula()) {
                valida = error(contexto, "valorMatricula", "es obligatorio si el motivo es ED");
            }
            return valida;
        }

        private static boolean error(ConstraintValidatorContext contexto, String campo, String mensaje) {
            contexto.buildConstraintViolationWithTemplate(mensaje).addPropertyNode(campo).addConstraintViolation();
            return false;
        }
    }
}
