# Reporte de paridad: RETCES01

Fecha: 22/12/2026. Reglas: `spec/spec.md`. Decisiones: ADR 0001 y ADR 0002, en `docs/adr/`.

## Resultado

**191 de 200 casos dorados coinciden** en código, monto aprobado y fecha de valoración. **Las 9 diferencias son deliberadas y están explicadas**; no hay ninguna sin explicar.

Antes de aplicar las dos correcciones, el servicio reproducía los 200 casos. Las diferencias vienen de esas decisiones, no de errores de la migración.

| Comprobación | Resultado |
| --- | --- |
| `ParidadTest`: dominio y calendario reales, sin Spring | 191 iguales, 9 explicadas, 0 sin explicar |
| Comparador independiente `CompararCsv.java` | Los mismos 191 y los mismos 9 casos |
| Servicio completo por HTTP con PostgreSQL 16 (`probar-paridad.ps1`) | Los mismos 191 y los mismos 9 casos |
| `GET` de cada simulación frente a la respuesta de su `POST` | 200 de 200 |

## Diferencias

### Embargo mayor que el saldo: 4 casos

| Caso | Saldo | Embargos | Legado | Servicio |
| --- | --- | --- | --- | --- |
| C034 | 129.823.063,35 | 214.520.042,24 | A00 por 2.612.000 | R03 |
| C061 | 116.672.394,99 | 154.145.661,07 | A00 por 6.877.000 | R03 |
| C170 | 143.174.167,33 | 190.476.329,23 | A00 por 1.420.000 | R03 |
| C188 | 152.605.572,93 | 187.877.814,95 | A00 por 4.311.000 | R03 |

**Por qué ocurre.** El programa calcula `%abs(SOSALDO - SOEMBARG)` (línea 116). Si el embargo supera el saldo, la resta es negativa y el valor absoluto la vuelve positiva. El control de "sin saldo" solo mira si es 0, así que nunca se activa. A mayor embargo, mayor monto permitido, incluso por encima del propio saldo.

**Qué hace el servicio.** No usa el valor absoluto: un saldo neto menor o igual a 0 responde R03, como pide el documento funcional. Los 4 casos sumaban 15.220.000 aprobados sin saldo disponible.

### Festivos de 2025 y 2026: 5 casos

El código y el monto coinciden; solo cambia la fecha de valoración.

| Caso | Radicación | Legado | Festivo que ignora | Servicio |
| --- | --- | --- | --- | --- |
| C024 | 30/04/2026 | 01/05/2026 | Día del Trabajo | 04/05/2026 |
| C030 | 26/06/2026 | 29/06/2026 | San Pedro y San Pablo | 30/06/2026 |
| C080 | 30/10/2026 | 02/11/2026 | Todos los Santos | 03/11/2026 |
| C109 | 27/06/2025 | 30/06/2025 | Sagrado Corazón / San Pedro y San Pablo | 01/07/2025 |
| C115 | 26/06/2026 | 29/06/2026 | San Pedro y San Pablo | 30/06/2026 |

**Por qué ocurre.** La tabla de festivos está escrita dentro del programa y se actualizó por última vez en enero de 2023: solo tiene 2023 y 2024. Los casos dorados son de 2025 y 2026, así que el programa toma esos festivos como días hábiles. Los casos dorados muestran fielmente lo que hace el programa; lo desactualizado es su tabla.

**Qué hace el servicio.** Usa los festivos de 2023 y 2024 del programa y los de 2025 a 2027 de `docs/festivos-colombia-2025-2027.csv`.

## Comportamientos del legado que se conservan

| Comportamiento | Casos que cambiarían al corregirlo |
| --- | --- |
| La antigüedad cuenta año y mes, sin mirar el día | 5: C014, C018, C078, C132, C134 |
| El máximo se trunca, no se redondea | 21, con 1 peso de diferencia |

Sobre la antigüedad: quien se afilia el 31/01/2025 cumple el 01/01/2026 con 335 días, y quien se afilia el 01/01/2025 no cumple el 31/12/2025 con 364. Se mantiene por decisión (`docs/deuda.md`, DL-2).

## Otras diferencias sin casos dorados

| Situación | Legado | Servicio |
| --- | --- | --- |
| Saldo, embargos o matrícula negativos | Los procesaría | Responde 400 (S-2) |
| Fechas de valoración anteriores al 02/01/2000 | No reconoce los sábados | Los salta (S-4) |

## Cómo repetirlo

```bash
mvn -B -f service/pom.xml verify

java .claude/skills/verificar-paridad/CompararCsv.java \
  golden/casos.csv service/target/paridad/obtenidos.csv \
  caso_id esperado_codigo=codigo esperado_monto_aprobado=monto_aprobado esperado_fecha_valoracion=fecha_valoracion
```

Para repetirlo por HTTP, con el servicio encendido como se indica en "Comprobación de la API":

```powershell
pwsh -File reports/probar-paridad.ps1
```

Después se usa el mismo comparador con `service/target/paridad/obtenidos-http.csv`.

El comparador lista los 9 casos y termina con código 1, porque no conoce las decisiones. `ParidadTest` sí: acepta una diferencia solo si el embargo supera el saldo y la respuesta es R03, o si el legado valoró en un festivo y el código y el monto no cambian. Exige exactamente 4 y 5. No nombra ni excluye casos. Otra prueba fija las fechas corregidas exactas.

## Comprobación de la API

Requiere Docker, Java 21, PowerShell 7 y un `.env` local creado a partir de `.env.example`.

```powershell
# Terminal 1: base de datos y servicio
docker compose up -d
Get-Content .env | Where-Object { $_ -match '^\w+=' } | ForEach-Object { $k, $v = $_ -split '=', 2; Set-Item "env:$k" $v }
java -jar service/target/retiros-parciales-0.1.0-SNAPSHOT.jar

# Terminal 2: peticiones
pwsh -File reports/probar-api.ps1
```

Salida del 22/12/2026 con PostgreSQL 16. El candidato y la IA obtuvieron los mismos códigos, montos y fechas en ejecuciones separadas; el `id` cambia en cada una.

| Petición | HTTP | Código | Monto | Valoración | Criterio |
| --- | --- | --- | --- | --- | --- |
| `POST` aprobación total | 201 | A00 | 1300000 | 2025-02-08 | AC-01 |
| `GET` de esa simulación | 200 | A00 | 1300000 | 2025-02-08 | AC-11 |
| `POST` aprobación parcial | 201 | A01 | 5139987 | 2025-10-09 | AC-02 |
| `POST` embargo mayor que el saldo | 201 | R03 | 0 | Nula | AC-06 |
| `POST` radicada el 30/04/2026 | 201 | A00 | 1300000 | 2026-05-04 | AC-08 |
| `POST` con 335 días de antigüedad | 201 | A00 | 1300000 | 2026-01-01 | RN-07 |
| `POST` con 364 días de antigüedad | 201 | R02 | 0 | Nula | RN-07 |
| `POST` con motivo `';` | 201 | R01 | 0 | Nula | RN-03 |
| `POST` con saldo negativo | 400 | | | | AC-14 |
| `GET` de un id inexistente | 404 | R99 | | | AC-12 |
| `GET` con id `abc` | 400 | | | | AC-13 |

Las imágenes siguientes se generaron a partir de la salida completa del script, sin modificarla.

**Crear y consultar:** el `GET` devuelve lo mismo que el `POST`.

![POST con 201 y GET con 200, misma simulación A00 por 1300000](evidencia/api-crear-y-consultar.png)

**Truncamiento, embargo y festivo:** 5139987 sin redondear, R03 sin saldo y valoración el 04/05/2026.

![A01 por 5139987, R03 con monto 0 y A00 valorada el 2026-05-04](evidencia/api-reglas-corregidas.png)

**Antigüedad y motivo:** 335 días cumplen, 364 no, y un motivo con caracteres de SQL se trata como dato.

![A00 con 335 días, R02 con 364 días y R01 por motivo no válido](evidencia/api-antiguedad-y-motivo.png)

**Errores:** 400 con el campo inválido, 404 con R99 y 400 por id mal formado, sin trazas ni SQL.

![400 por saldo negativo, 404 con R99 y 400 por id mal formado](evidencia/api-errores.png)

Log del arranque, recortado:

```text
Database: jdbc:postgresql://localhost:5432/retiros (PostgreSQL 16.16)
Successfully validated 2 migrations
Successfully applied 2 migrations to schema "public", now at version v2
Started RetirosParcialesApplication in 6.384 seconds
```

Tras las peticiones no hubo errores en el log, ni aparecieron los saldos y montos enviados que se buscaron en él.

## Reglas sin casos dorados, comprobadas aparte

Los casos dorados no las incluyen. Lo esperado sale de leer el programa y los ADR. Todas se comprobaron con pruebas automáticas y con una petición al servicio con PostgreSQL 16.

| Regla o caso borde | Resultado por HTTP | Prueba automática |
| --- | --- | --- |
| CB-06: 11 meses de antigüedad | R02 | `antiguedadPorMesCalendario` |
| CB-07: embargo igual al saldo | R03 | `rechazaSinSaldo` |
| CB-09: monto igual al tope | A00 por 900000 | `comparaContraElTope` |
| CB-10: monto y motivo inválidos a la vez | R04 | `montoAntesQueMotivo` |
| CB-11: sin saldo y sin antigüedad | R03 | `saldoAntesQueAntiguedad` |
| CB-12: educación con matrícula 0 | A01 por 0 | `educacionLimitadaPorMatricula` |
| CB-13: educación con menos de 12 meses | A00 por 100000 | `educacionSinAntiguedad` |
| CB-14: afiliación posterior a la radicación | R02 | `antiguedadPorMesCalendario` |
| CB-15: motivo en minúsculas | R01 | `rechazaMotivoNoValido` |
| CB-17: embargo mucho mayor que el saldo | R03 | `embargoIgualOMayorQueElSaldo` |
| CB-18: máximo truncado a 0 pesos | A01 por 0 | `truncaElMaximo` |
| RN-01: la simulación no existe | 404 con R99 | `inexistente` |

Se introdujeron ocho errores, uno a la vez, en una copia del código. Todos hicieron fallar alguna prueba:

| Error introducido | `ParidadTest` | Unitarias |
| --- | --- | --- |
| Volver al valor absoluto | Falla | Fallan |
| Redondear en lugar de truncar | Falla | Fallan |
| Excluir el día 25 del corte | Falla | Fallan |
| Exigir más de 12 meses | Falla | Fallan |
| Aceptar monto 0 | Falla | Fallan |
| Ignorar los festivos | Falla | Fallan |
| Tratar como parcial un monto igual al tope | **Pasa** | Fallan |
| Aceptar un saldo neto de 0 | **Pasa** | Fallan |

## Límites de esta evidencia

- **El programa RPG no se ejecutó**, porque no hay un AS400 disponible. La referencia es `golden/casos.csv`, que contiene su salida.
- **El trabajo `paridad-postgresql` del pipeline** compara los 200 casos por HTTP con PostgreSQL. Terminó en verde en [GitHub Actions](https://github.com/dcorrealhub/pruebaTecnicaCIS/actions/runs/51111117221). Las 11 peticiones de `probar-api.ps1` se ejecutan a mano.
