# R4 · Revisión de auditoría de simulaciones

## 1. Objetivo y alcance

Evaluar el registro de accesos de soporte y el total diario del [PR #1](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1) según README L67–73. Siete archivos añadidos, 194 líneas y un commit. La entrega independiente R3 queda fuera de la comparación.

## 2. Identificación del PR

Agrega auditoría de simulaciones, de dcorrealhub, feature/auditoria-simulaciones hacia main. El PR seguía abierto y sin fusionar después de la revisión. Cuenta revisora JavierArango08 con permiso WRITE y autoría ajena.

## 3. Referencias

- Base main `4fb9ec6b0b83a938352fd8bd1e820332100776eb`.
- [HEAD revisado](https://github.com/dcorrealhub/pruebaTecnicaCIS/commit/f821967e4ecbea513cb1d9487f781285ad89a5e9) `f821967e4ecbea513cb1d9487f781285ad89a5e9`.
- Integración calculada por GitHub `9ef8d55a6fc5b1e8d9d0baaeb79284f6a821a592`. Es el commit de integración observado, distinto de la revisión publicada sobre HEAD.
- [Diff oficial](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1/files). Las líneas de la matriz corresponden al lado derecho.

## 4. Método

Codex contrastó el diff con la base real, la descripción, spec/spec.md (RN-009, resultados y escala), CLAUDE.md y docs/arnes-r2.md. Separó cambios propios del PR y efectos de integración. PROMPT-011.1 presentó una guía. PROMPT-011.2 rectificó la afirmación infundada de cambio de referencias y verificó las líneas. PROMPT-012 reutilizó ese análisis y verificó los anclajes antes de publicar. Se usan datos sintéticos.

## 5. Delegación independiente

Codex invocó revisor-paridad mediante spawn_agent con contexto independiente, solo lectura, tarea /root/r4_independiente. Rollout 22-03-23, líneas 59 y 62, y respuesta del rollout 22-05-19, línea 49. El revisor recibió el diff por objetos Git, evidencia saneada del perfil, base y HEAD de §3 y criterios de rechazo. Entregó RECHAZADO. Véase el [índice](../sessions/R4-indice.md).

## 6. Hallazgos originales del subagente

A01–A12 en la matriz provienen del revisor. A01 fue crítico, A02–A09 altos y A10–A12 medios. Se conservaron la advertencia sobre acceso externo y la pregunta sobre si el GET también debe quedar auditado.

## 7. Aportes del orquestador

O01–O03 proceden de Codex como orquestador. O04 contrasta el build histórico con el árbol integrado vigente y amplía A02. La matriz cuenta esa colisión una vez.

## 8. Matriz de 15 hallazgos de IA

Dos críticos, seis altos y siete medios. «Estático» describe lo observado en el código. «Condicionado» señala la circunstancia que haría efectivo el riesgo. Cada fila incluye su límite o validación propuesta.

| ID | Severidad | Evidencia y clasificación | Impacto y acción |
| --- | --- | --- | --- |
| A01 | Crítica | application-dev.yml 4–6, literales de conexión versionados, estático | Exposición histórica. Externalizar, comprobar vigencia por canal seguro y rotar si corresponde. |
| A03 | Crítica | AuditoriaJdbcRepository 32–37 y Controller 29, concatenación de motivo y orden, estático | Riesgo de alteración del SQL. Enlazar el valor y restringir el orden a opciones fijas. |
| A02 + O04 | Alta | V2__auditoria_simulacion.sql 1 y V2__simulacion.sql 2 de main, dos V2 en la integración, estático | Conflicto esperado al migrar. Reservar versión libre y preservar el historial aplicado. |
| A04 | Alta | ConsultarAuditoriaHandler 24–26,35 y JDBC 20,33, solo se insertan accesos por cero en este flujo | Aprobaciones omitidas salvo alimentación externa por acreditar. Usar la fuente de simulaciones aprobadas. |
| A05 | Alta | JDBC 33 y handler 35, solo filtro de motivo, estático | Datos de varios días se mezclarían. Acordar fecha y zona y aplicar intervalo diario. |
| A06 | Alta | AuditoriaSimulacion 14,26, JDBC 42 y V2 7, double en toda la suma | Riesgo condicionado al acumulado. Mantener exactitud decimal o límites enteros probados. |
| A07 | Alta | Controller 23–29 y handler 26, usuario del cuerpo en numero_documento, estático | Atribución manipulable si faltan controles externos. Separar operador autenticado de afiliado. |
| A08 | Alta | Controller 23–28, solicitud completa en INFO, estático | Si el nivel está habilitado se registran identificadores. Usar correlación y comprobar logs. |
| A09 | Media | Handler 1,24–27, query con INSERT observable, estático | El acceso modifica la lectura posterior. Orquestar el registro mediante comando. |
| A10 | Media | Handler 4,14–17, aplicación importa JDBC concreto, estático | Acoplamiento de capas. Introducir puertos internos y dobles de prueba. |
| A11 | Media | ConsultarAuditoriaHandlerTest 14–24, suma deshabilitada y lista vacía activa, estático y CI previa | Cobertura limitada. Reactivar suma exacta y cubrir el caso de uso. |
| A12 | Media | Controller 26–34, controles de soporte sin acreditar en el diff | Riesgo condicionado a controles externos. Acreditar roles y limitar campos de respuesta. |
| O01 | Media | Controller 29, JDBC 20–24,33 y V2 5, texto null frente a SQL NULL | Riesgo condicionado al contrato. Definir ausencia y validar o tratarla consistentemente. |
| O02 | Media | Handler 24–27 y JDBC 33–37, lectura completa más inserción | Crecimiento condicionado al volumen. Paginar y separar tipos de evento. |
| O03 | Media | V2 9 y JDBC 44, timestamp nullable desreferenciado | Una fila sin fecha podría impedir el listado. Alinear restricciones y mapeo. |

## 9. Contraste y reclasificaciones de IA

El orquestador elevó A03 de alta a crítica por control externo de filtro y orden. Bajó A09 de alta a media por existir intención explícita de registrar accesos. En PROMPT-011.2 reclasificó O01 como riesgo condicionado. Descartó inferir acceso público de A12, atribuir el historial del escáner al PR o exigir una fecha de negocio específica sin contrato. El alcance de A04 es la fuente del reporte. La obligación de registrar cada simulación o el GET queda por aclarar.

## 10. Validación humana

El candidato revisó el informe de Codex. La evidencia comunicada se limita al informe. Queda sin acreditar una inspección independiente directa del código por el candidato. Aceptó A03, A02 con O04, A04, A05 y A06. Su decisión inicial APPROVE, sin justificación aportada, fue sustituida por REQUEST_CHANGES. Autorizó C01–C04, incluido C04 condicionado. Los demás puntos salvo A11 quedan sin decisión humana individual comunicada.

## 11. Descarte humano de A11

El candidato descartó A11 sin justificación aportada. La anotación @Disabled y la prueba activa de lista vacía siguen documentadas como evidencia de IA. A11 queda fuera del fundamento adoptado.

## 12. Hallazgos propios

El candidato comunicó que no identificó hallazgos propios adicionales. Todos los descubrimientos de la matriz proceden de IA.

## 13. Comentarios publicados

Una revisión con cuatro comentarios RIGHT sobre el HEAD de §3. GitHub confirmó rutas, líneas, SHA y textos después de corregir la codificación sobre los mismos IDs.

- [C01 · 5094045062](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#discussion_r5094045062) · V2__auditoria_simulacion.sql L1 RIGHT
- [C02 · 5094045073](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#discussion_r5094045073) · ConsultarAuditoriaHandler.java L35 RIGHT
- [C03 · 5094045078](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#discussion_r5094045078) · AuditoriaSimulacion.java L26 RIGHT
- [C04 · 5094045081](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#discussion_r5094045081) · AuditoriaController.java L29 RIGHT

## 14. Control de duplicaciones

Antes del envío, Codex paginó y contrastó cuerpos de 129 comentarios de línea, 29 revisiones y un comentario general. Cero revisiones propias previas. Había hilos sobre [V2](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#discussion_r5019560170), [total](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#discussion_r5080642782), [precisión](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#discussion_r5061450403) y [validación](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#discussion_r5061450417). Los aportes específicos fueron la integración real frente al checkout histórico, la fuente de main con corte diario, el ejemplo entero y las dos semánticas de ausencia. Cero omisiones por duplicidad sustancial.

## 15. Decisión formal

[Revisión 6555053795](https://github.com/dcorrealhub/pruebaTecnicaCIS/pull/1#pullrequestreview-6555053795) publicada por JavierArango08 el 2026-12-30T03:47:37Z mediante REQUEST_CHANGES. Estado individual CHANGES_REQUESTED. El estado agregado del PR refleja varias revisiones y se consulta por separado.

## 16. Fundamento técnico

Los cinco hallazgos únicos adoptados por el candidato afectan aislamiento de consultas, actualización del esquema, procedencia de aprobaciones, período y exactitud del total. El criterio de rechazo del arnés también considera crítica la exposición de secretos. A01 conserva su origen y valoración técnica de IA.

## 17. CI del PR

[Actions 52637010324](https://github.com/dcorrealhub/pruebaTecnicaCIS/actions/runs/52637010324) falló. El build con H2 contabilizó tres pruebas, dos ejecutadas y una omitida. El checkout 35e26cf integraba d52eb24 y aplicó V1 y V2 de auditoría. La base actual contiene también V2 de simulaciones. Gitleaks informó 124 detecciones en 151 commits, de procedencia sin determinar. La constatación de A01 viene del archivo saneado.

## 18. Correcciones y pruebas solicitadas

Comprobar aislamiento de motivos y orden permitido. Verificar V3 disponible en este árbol tras revisar el historial de entornos y ensayar instalación limpia y actualización desde V2. Contrastar A00, A01, rechazos, motivos, días distintos y accesos repetidos. El cálculo derivado 1024 × 8800000000000 + 1 = 9011200000000001 ilustra el límite de double. Comprobar ese importe exacto desde SQL hasta la respuesta. Para C04 probar omisión, nulo, vacío y motivo válido según el contrato acordado.

## 19. Riesgos residuales

Quedan por aclarar fecha de negocio, zona horaria, autorización externa, identidad efectiva, retención de logs, volumen, nulabilidad y política de fallo del registro. Solicitar evidencia de los controles antes de integrar.

## 20. Limitaciones

Revisión estática y CI histórica. Inyección, arranque Flyway, pérdidas monetarias y fallos de mapeo son escenarios sin ejecución en esta revisión. R3 queda fuera del alcance. La compatibilidad de nuestra entrega independiente con main sigue sin demostrar.

## 21. Dictamen de R4

Se solicitaron cambios en el PR abierto. El candidato adoptó cinco hallazgos de IA y descartó A11. El cierre de la entrega documental depende de los commits, la publicación de la rama y la CI del SHA publicado, cuya evidencia se comunica al finalizar PROMPT-012.
