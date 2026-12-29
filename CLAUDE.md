# Simulación de retiro parcial de cesantías

Microservicio Spring Boot 3 y Java 21 que reemplaza el programa RPG `RETCES01`. Recibe una solicitud y devuelve código de resultado, monto aprobado, fecha de valoración y las reglas que explican el resultado.

## Fuentes

| Archivo | Uso |
| --- | --- |
| `spec/spec.md` | **Fuente de verdad.** Si el código y la spec difieren, el código está mal |
| `docs/adr/` | Decisiones y su porqué |
| `legacy/`, `golden/casos.csv` | Comportamiento original. **Nunca se editan** |
| `docs/reglas-negocio.md` | Documento funcional de 2016, incompleto. No se edita |
| `docs/festivos-colombia-2025-2027.csv` | Calendario vigente |
| `reports/paridad.md` | Resultado de la paridad y explicación de cada divergencia |

## Reglas de negocio

Se validan en este orden; la primera que falla termina el proceso. Detalle en la sección 3 de la spec.

| Regla | Resumen | Si falla |
| --- | --- | --- |
| RN-01 | El monto solicitado es mayor que 0 | R04 |
| RN-02 | El motivo es `VI` o `ED`. `CA` no está activo | R01 |
| RN-03 | Saldo menos embargos es mayor que 0 | R03 |
| RN-05 | Solo `VI`: antigüedad mínima de 12 meses | R02 |

| Regla | Resumen |
| --- | --- |
| RN-04 | Máximo = neto × 0,90, truncado a pesos |
| RN-06 | En `ED`, el tope es el menor entre el máximo y la matrícula. No exige antigüedad |
| RN-07 | Aprobado = menor entre lo solicitado y el tope. A00 si es todo, A01 si es menos |
| RN-08 | Después del día 25 se valora el siguiente día hábil. Hasta el 25, el mismo día aunque no sea hábil |
| RN-09 | Día hábil: ni sábado, ni domingo, ni festivo del calendario |
| RN-10 | Un rechazo lleva monto 0 y no tiene fecha de valoración |
| RN-11 | Si faltan los festivos de un año necesario, se falla con error. Nunca se asume que no hay |

## Políticas configurables

Cuatro reglas del legado contradicen el documento. Cada una tiene su política en `retiros.reglas.*`.

| Propiedad | Regla | Por defecto | Alternativa |
| --- | --- | --- | --- |
| `embargos` | RN-03 | `RECHAZAR` | `LEGADO` |
| `festivos` | RN-09 | `VIGENTE` | `LEGADO` |
| `redondeo` | RN-04 | `TRUNCAR` | `PESO_CERCANO` |
| `antiguedad` | RN-05 | `MES_CALENDARIO` | `FECHA_EXACTA` |

- Se cambian por variable de entorno (`RETIROS_REGLAS_REDONDEO=PESO_CERCANO`) y reinicio.
- Nunca se eligen desde la petición.
- Cambiar un valor por defecto es una decisión de negocio: exige actualizar la spec y el ADR.

## Arquitectura

Paquete base: `co.com.proteccion.cis.retiros`. Las dependencias apuntan siempre hacia el dominio.

```
infrastructure  →  application  →  domain
```

| Capa | Contiene | Prohibido |
| --- | --- | --- |
| `domain.model` | Reglas, políticas y value objects | Importar Spring, Jakarta, Jackson, JDBC u otras capas |
| `domain.port` | Interfaces: calendario, guardar y consultar simulaciones | Tipos de framework |
| `application.command` | Caso de uso que simula y guarda | Usar puertos de lectura |
| `application.query` | Caso de uso que consulta por id | Escribir o recalcular |
| `infrastructure.persistence` | JDBC y migraciones Flyway | Reglas de negocio |
| `infrastructure.calendario` | Festivos leídos de `resources/calendario/*.csv` | Reglas de negocio |
| `infrastructure.config` | Ensamblaje de los casos de uso y políticas `retiros.reglas.*` | Reglas de negocio |
| `infrastructure.web` | Controladores, DTO y errores | Reglas de negocio; exponer clases del dominio como JSON |

- **CQRS:** `POST` pasa solo por `command` y `GET` solo por `query`, con handlers y puertos separados.
- **SOLID:** una clase por regla o política. Una variante nueva se agrega como implementación, no como `if` disperso.
- **Dinero:** `BigDecimal` con escala y `RoundingMode` explícitos. Nunca `double` ni `float`. Comparar con `compareTo`, no con `equals`.
- **Fechas:** `LocalDate`. El dominio no consulta el reloj del sistema.
- **Explicación:** `reglasAplicadas` la produce el dominio al decidir y se guarda. La consulta devuelve la original, sin recalcular.
- Las políticas se validan y se registran en el log al arrancar. Un valor desconocido impide el arranque.
- Un dato ausente o mal formado responde 400. Un rechazo de negocio (R01 a R04) responde 201 y se guarda.

## Convenciones

- Nombres del dominio en español, sin tildes en los identificadores.
- El código que implementa una regla cita su ID (`RN-03`) en el Javadoc.
- Cada RN tiene al menos una prueba con `@Tag("RN-XX")`. La prueba se escribe antes que el código.
- Las migraciones Flyway ya aplicadas no se modifican; se agrega otra versión.
- Commits pequeños, con prefijo de reto (`R3: ...`) y un solo propósito.
- Decisiones, rechazos y correcciones manuales se registran en `AI_LOG.md`.

## Paridad

- Con las políticas por defecto hay 200 pruebas en verde: **191 de paridad y 9 divergencias intencionales**. No se reporta como 200 de paridad.
- Con todo en modo legado, los 200 casos deben ser idénticos.
- Una diferencia no declarada en la sección 8 de la spec es un defecto. Se corrige el código; **nunca se ajusta el valor esperado para que la prueba pase**.

## Comandos

```bash
cp .env.example .env                 # una vez; ajustar valores locales
docker compose up -d                 # PostgreSQL
cd service && mvn -B test            # pruebas (H2, no necesita Docker)
cd service && mvn -B verify          # lo mismo que ejecuta el CI, con cobertura
set -a; . ../.env; set +a; mvn spring-boot:run   # servicio en :8080, desde service/
```

## Arnés

| Pieza | Uso |
| --- | --- |
| `/migrar-regla RN-XX` | Cambia o crea una regla: spec, prueba, código, paridad y revisión |
| Skill `paridad-rpg` | Método para migrar cualquier programa RPG con paridad medida |
| Subagente `revisor-paridad-arquitectura` | Revisión de solo lectura con veredicto. Si rechaza, no se cierra |
| Hook `puerta-commit.sh` | Bloquea commits con secretos o términos vetados, o con pruebas rotas en `service/` |

- Haz `git add` y `git commit` en llamadas separadas: el hook revisa lo que ya está en stage.
- El hook usa `mvn` del PATH o la ruta de `MAVEN_CMD`, que se define en `.claude/settings.local.json`. En Bash, siempre entre comillas: `"$MAVEN_CMD" -B verify`.
- Los términos vetados propios de cada persona van en `.claude/hooks/terminos-privados.local`, una expresión por línea. No se versiona.

## Seguridad

- Ninguna credencial en código, pruebas, logs ni commits. Solo variables de entorno; `.env` no se versiona ni se muestra; solo se carga para arrancar el servicio.
- Solo los datos sintéticos de este repositorio. Nada de otros proyectos, empresas o personas.
- SQL siempre con parámetros; nunca concatenado.
- Los errores HTTP no muestran trazas, SQL ni rutas internas.
- Los logs no incluyen saldos, embargos ni la solicitud completa.
- No desactivar el hook, usar `--no-verify` ni debilitar una prueba para poder avanzar.
