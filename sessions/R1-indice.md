# R1 · Índice de especificación

- Sesión nativa Codex `01a2c41d-156d-7c01-8040-87245f1b6af1`, inicio 2026-12-29T23:22:52.112Z.
- Corte inclusivo 2026-12-29T23:57:36.836Z, entrada de PROMPT-003 (registro fuente 219). Queda fuera la respuesta de cierre.
- [Captura filtrada](R1-especificacion.jsonl) de 12 registros UTF-8, todos válidos al decodificar individualmente como JSON. SHA-256 de los bytes exportados `77f38ab5365ce9896652561193c18124e3fc2a41e3f355083557f8a48174eb7c`.
- Se conservan cuatro mensajes de usuario (referencias a PROMPT-001, orden de implementación, PROMPT-002 y PROMPT-003) y ocho mensajes del agente. Los eventos de usuario remiten a adjuntos y solo contienen sus títulos abreviados. El cuerpo de los adjuntos y el plan completo quedan fuera de esta selección.
- Se seleccionaron eventos de mensaje con marca de tiempo, tipo y texto. Se omitieron rutas locales y el resto de eventos, incluidos contexto interno, herramientas y duplicados. El original se conservó intacto.
- Revisión previa de la selección sin coincidencias de rutas personales, correos, claves privadas, tokens o contraseñas literales en los patrones aplicados. La huella identifica únicamente la exportación filtrada.
