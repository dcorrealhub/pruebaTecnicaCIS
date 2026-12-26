# Reporte de paridad: RETCES01 y el servicio nuevo

**El servicio coincide con el legado en 191 de los 200 casos dorados (95,5%). Los otros 9 difieren a propósito, porque corrigen dos defectos del legado. No hay diferencias sin explicar.**

Resultados de la ejecución del 26 de diciembre de 2026.

| Medida | Resultado |
| --- | --- |
| Casos ejecutados | 200 |
| Coinciden con el legado en código, monto y fecha | 191 |
| Diferencias declaradas y confirmadas | 9 |
| Diferencias sin explicar | 0 |

Se midió dos veces, con el mismo resultado:

- **Contra el dominio:** `ParidadTest`, que corre en cada `mvn test`, en el `pre-commit` y en el CI.
- **Contra el servicio completo:** los 200 casos enviados por HTTP al servicio con PostgreSQL 16. Los 200 respondieron `201`, y cada `GET` devolvió el mismo cuerpo que su `POST`.

## Diferencias

### X1. Embargo mayor que el saldo: 4 casos

El legado calcula el saldo neto con `%abs(SOSALDO - SOEMBARG)` (línea 116). Si el embargo supera el saldo, el neto negativo se vuelve positivo y el retiro se aprueba. El `%abs` se agregó en 2016 para evitar la caída MCH1210, no como regla de negocio. El documento funcional (§3.4) pide rechazar con R03, y eso hace el servicio.

| Caso | Saldo neto real | Legado | Servicio nuevo |
| --- | --- | --- | --- |
| C034 | -84.696.978,89 | A00 / 2612000 / 2025-08-08 | R03 / 0 / sin fecha |
| C061 | -37.473.266,08 | A00 / 6877000 / 2026-06-19 | R03 / 0 / sin fecha |
| C170 | -47.302.161,90 | A00 / 1420000 / 2026-02-17 | R03 / 0 / sin fecha |
| C188 | -35.272.242,02 | A00 / 4311000 / 2026-09-01 | R03 / 0 / sin fecha |

En estos 4 casos el legado aprueba $15.220.000 a afiliados sin saldo neto.

### X2. Festivos de 2025 en adelante: 5 casos

Las solicitudes radicadas después del día 25 se valoran el siguiente día hábil: ni sábado, ni domingo, ni festivo (líneas 161-162). La tabla de festivos compilada en el programa termina en 2024, así que desde 2025 el legado valora en festivos. El servicio aplica la misma regla con el calendario de 2023 a 2027. El código y el monto no cambian, solo la fecha.

| Caso | Radicada | Legado valora | Por qué no es hábil | Servicio nuevo |
| --- | --- | --- | --- | --- |
| C024 | 2026-04-30 | 2026-05-01 | Día del Trabajo | 2026-05-04 |
| C030 | 2026-06-26 | 2026-06-29 | San Pedro y San Pablo | 2026-06-30 |
| C080 | 2026-10-30 | 2026-11-02 | Todos los Santos | 2026-11-03 |
| C109 | 2025-06-27 | 2025-06-30 | Sagrado Corazón / San Pedro y San Pablo | 2025-07-01 |
| C115 | 2026-06-26 | 2026-06-29 | San Pedro y San Pablo | 2026-06-30 |

La decisión y sus alternativas están en el [ADR-0001](../docs/adr/0001-desviaciones-del-legado.md). El negocio aún no la ha confirmado: se planteará al panel en la defensa.

## Donde se conserva el legado aunque el documento diga otra cosa

No hay evidencia de que sean defectos, así que el servicio hace lo mismo que el RPG. Son supuestos del candidato (preguntas P1 y P2 de la [spec](../spec/spec.md), que se plantearán en la defensa).

| Regla | Servicio y legado | Documento | Si se siguiera el documento |
| --- | --- | --- | --- |
| RN-05: 90% del neto | Trunca al peso | Redondea al más cercano | 170/200 |
| RN-06: antigüedad para vivienda | 12 meses calendario | "Mínimo un año" | 186/200, contando hasta el aniversario |

Estas dos cifras salen de un simulador externo al repositorio, no del servicio.

## Qué no demuestra la paridad

Los casos dorados no cubren todas las reglas. Por ejemplo, los 24 órdenes de validación posibles dan 200/200 en la simulación del legado. Por eso hay pruebas propias para:

- Los 10 casos borde marcados «No» en la sección 6 de la spec.
- Los 38 ejemplos de reglas de la sección 8, que se leen del propio `spec/spec.md`.

Para comprobar que las pruebas detectan errores se sembraron 6 fallos: antigüedad de 11 meses, redondeo al más cercano, aprobar con neto cero, corte el día 26, calendario sin exigir en fin de semana y una anotación de Spring en el dominio. Las pruebas detectaron los 6. De los 5 que alteran reglas, la paridad por sí sola solo detectó 2: el redondeo y el corte.

## Cómo repetirlo

Desde la raíz del repositorio:

```bash
cd service && mvn -B test && cd ..
java .claude/skills/paridad-rpg/CompararParidad.java golden/casos.csv service/target/paridad/obtenidos.csv spec/diferencias-aceptadas.csv
```

La prueba y el comparador fallan si aparece una diferencia no declarada en `spec/diferencias-aceptadas.csv`, o si una declarada desaparece o cambia. Llegar a 200/200 también sería un fallo: significaría que los dos defectos volvieron.
