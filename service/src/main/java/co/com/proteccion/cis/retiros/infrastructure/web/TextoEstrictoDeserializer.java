package co.com.proteccion.cis.retiros.infrastructure.web;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdScalarDeserializer;
import java.io.IOException;

/** Acepta solo texto. El deserializador estándar convierte números y booleanos. */
class TextoEstrictoDeserializer extends StdScalarDeserializer<String> {

    TextoEstrictoDeserializer() {
        super(String.class);
    }

    @Override
    public String deserialize(JsonParser json, DeserializationContext contexto) throws IOException {
        return json.hasToken(JsonToken.VALUE_STRING)
                ? json.getText()
                : contexto.reportInputMismatch(this, "Se esperaba texto");
    }
}
