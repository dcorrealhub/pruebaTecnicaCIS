package co.com.proteccion.cis.retiros.infrastructure.web;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdScalarDeserializer;
import java.io.IOException;
import java.math.BigDecimal;

/** Acepta solo números JSON. El deserializador estándar convierte textos, y uno vacío en nulo. */
class DecimalEstrictoDeserializer extends StdScalarDeserializer<BigDecimal> {

    DecimalEstrictoDeserializer() {
        super(BigDecimal.class);
    }

    @Override
    public BigDecimal deserialize(JsonParser json, DeserializationContext contexto) throws IOException {
        return json.currentToken().isNumeric()
                ? json.getDecimalValue()
                : contexto.reportInputMismatch(this, "Se esperaba un número");
    }
}
