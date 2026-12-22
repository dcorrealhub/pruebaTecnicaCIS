package co.com.proteccion.cis.retiros.infrastructure.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class ManejadorErroresTest {

    @Test
    @DisplayName("Un error inesperado no expone su mensaje en la respuesta ni en el log")
    void errorInesperado(CapturedOutput salida) {
        var causa = new IllegalStateException("Failing row contains (150847591.79)");

        var problema = new ManejadorErrores().errorInesperado(new RuntimeException("INSERT INTO tabla", causa));

        assertThat(problema.getStatus()).isEqualTo(500);
        assertThat(problema.getDetail()).isEqualTo("Error interno");
        assertThat(salida).contains("java.lang.IllegalStateException").doesNotContain("150847591", "INSERT INTO");
    }
}
