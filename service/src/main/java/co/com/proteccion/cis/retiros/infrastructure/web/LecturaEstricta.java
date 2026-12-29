package co.com.proteccion.cis.retiros.infrastructure.web;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.regex.Pattern;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

/** Lectura de JSON sin las conversiones de Jackson, que descarta la hora de una fecha y convierte números en texto. */
final class LecturaEstricta {

    private LecturaEstricta() {
    }

    static final class Texto extends JsonDeserializer<String> {

        @Override
        public String deserialize(JsonParser json, DeserializationContext contexto) throws IOException {
            if (!json.hasToken(JsonToken.VALUE_STRING)) {
                return (String) contexto.handleUnexpectedToken(String.class, json);
            }
            return json.getText();
        }
    }

    /** Solo AAAA-MM-DD: descartar una hora podría cambiar el día y, con él, la fecha de valoración. */
    static final class Fecha extends JsonDeserializer<LocalDate> {

        private static final Pattern FORMATO = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");

        @Override
        public LocalDate deserialize(JsonParser json, DeserializationContext contexto) throws IOException {
            if (!json.hasToken(JsonToken.VALUE_STRING)) {
                return (LocalDate) contexto.handleUnexpectedToken(LocalDate.class, json);
            }
            String texto = json.getText();
            if (FORMATO.matcher(texto).matches()) {
                try {
                    return LocalDate.parse(texto);
                } catch (DateTimeException e) {
                    // Fecha inexistente, como 2026-02-30: se rechaza abajo.
                }
            }
            return (LocalDate) contexto.handleWeirdStringValue(LocalDate.class, texto, "fecha no válida");
        }
    }
}
