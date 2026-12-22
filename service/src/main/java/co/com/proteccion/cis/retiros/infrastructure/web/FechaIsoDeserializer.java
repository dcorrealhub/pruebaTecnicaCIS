package co.com.proteccion.cis.retiros.infrastructure.web;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdScalarDeserializer;
import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.regex.Pattern;

/** Acepta solo texto {@code AAAA-MM-DD}. El deserializador estándar también admite números, listas y horas. */
class FechaIsoDeserializer extends StdScalarDeserializer<LocalDate> {

    private static final Pattern FORMATO = Pattern.compile("(?!0000)[0-9]{4}-[0-9]{2}-[0-9]{2}");

    FechaIsoDeserializer() {
        super(LocalDate.class);
    }

    @Override
    public LocalDate deserialize(JsonParser json, DeserializationContext contexto) throws IOException {
        if (json.hasToken(JsonToken.VALUE_STRING) && FORMATO.matcher(json.getText()).matches()) {
            try {
                return LocalDate.parse(json.getText());
            } catch (DateTimeException fechaInexistente) {
                // Por ejemplo 2025-02-30: se informa abajo igual que un formato inválido.
            }
        }
        return contexto.reportInputMismatch(this, "Fecha no válida");
    }
}
