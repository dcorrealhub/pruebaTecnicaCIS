package co.com.proteccion.cis.retiros.infrastructure.web;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDate;

/** Solo acepta texto AAAA-MM-DD, de 0001 a 9999. Jackson admite además horas, números y arreglos. */
class FechaIsoEstricta extends StdDeserializer<LocalDate> {

    FechaIsoEstricta() {
        super(LocalDate.class);
    }

    @Override
    public LocalDate deserialize(JsonParser json, DeserializationContext contexto) throws IOException {
        if (json.currentToken() == JsonToken.VALUE_STRING && json.getText().matches("\\d{4}-\\d{2}-\\d{2}")) {
            try {
                LocalDate fecha = LocalDate.parse(json.getText());
                if (fecha.getYear() >= 1) {
                    return fecha;
                }
            } catch (DateTimeException e) {
                // Fecha inexistente, como 2025-02-30: se informa abajo igual que un formato no válido
            }
        }
        return contexto.reportInputMismatch(this, "Se esperaba una fecha AAAA-MM-DD");
    }
}
