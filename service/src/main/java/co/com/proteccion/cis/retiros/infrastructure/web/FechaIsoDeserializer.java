package co.com.proteccion.cis.retiros.infrastructure.web;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/** Lee fechas solo como texto ISO. El lector de Jackson también acepta arreglos como [2026,3,10]. */
class FechaIsoDeserializer extends StdDeserializer<LocalDate> {

    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    FechaIsoDeserializer() {
        super(LocalDate.class);
    }

    @Override
    public LocalDate deserialize(JsonParser parser, DeserializationContext contexto) throws IOException {
        if (!parser.hasToken(JsonToken.VALUE_STRING)) {
            return (LocalDate) contexto.handleUnexpectedToken(LocalDate.class, parser);
        }
        String texto = parser.getText();
        try {
            return LocalDate.parse(texto, FORMATO);
        } catch (DateTimeParseException e) {
            return (LocalDate) contexto.handleWeirdStringValue(LocalDate.class, texto, "no es una fecha ISO");
        }
    }
}
