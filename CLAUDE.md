# CLAUDE.md

Guía para continuar este repositorio con Claude Code. Máximo 150 líneas.

## Contexto

Prueba técnica CIS: modernizar `legacy/RETCES01.rpgle` (RPG IV) a un microservicio Spring Boot en `service/`, con **paridad funcional demostrada**. Datos y reglas son ficticios. `README.md` define los retos y entregables.

El código de producción y de pruebas lo escribe la IA; toda corrección manual se registra en `AI_LOG.md` con su motivo.

| Fuente | Papel |
| --- | --- |
| `spec/spec.md` | **Fuente de verdad** del comportamiento. Si cambia una regla, se cambia aquí primero |
| `spec/diferencias-paridad.csv` | Diferencias aceptadas frente al dorado, por caso |
| `docs/adr/` | Decisiones y alternativas descartadas |
| `golden/casos.csv` | 200 salidas del legado, incluidos sus defectos. No se edita |
| `legacy/`, `docs/reglas-negocio.md` | Origen de las reglas. No se editan |

## Dominio

Un afiliado simula cuánto puede retirar de sus cesantías. Las reglas se evalúan en este orden y gana la primera que rechaza:

1. Monto solicitado ≤ 0 → **R04**
2. Motivo distinto de `VI` (vivienda) o `ED` (educación) → **R01**. Calamidad (`CA`) está sin activar: también es R01
3. Saldo − embargos ≤ 0 → **R03**
4. En `VI`, menos de 12 meses por diferencia de año y mes, sin contar el día → **R02**
5. Máximo = neto × 0,90 **truncado** a pesos. En `ED`, el tope es el menor entre el máximo y la matrícula
6. Aprobado = menor entre solicitado y tope: **A00** si es todo lo solicitado, **A01** si es menos
7. Fecha de valoración: si el día es mayor que 25, el siguiente día hábil; si no, la misma fecha aunque no sea hábil

En un rechazo el monto es 0 y no hay fecha. **R99** es una simulación inexistente.

El servicio se aparta del legado a propósito en dos puntos:

- **D1:** embargo mayor que el saldo es R03; el RPG aprobaba sobre `%ABS`.
- **D2:** usa los festivos de `docs/festivos-colombia-2025-2027.csv`; la tabla del RPG venció en 2024. Un año sin calendario es un error explícito, nunca "sin festivos".

Paridad esperada: **191/200, con 9 diferencias documentadas**. No resolver nuevas contradicciones en silencio: medir el impacto y preguntar.

## Arquitectura

Clean Architecture con enfoque hexagonal, bajo `co.com.proteccion.cis.retiros`. El dominio es la prioridad: se diseña y prueba primero, y las dependencias siempre apuntan hacia él.

| Paquete | Contenido | Puede depender de |
| --- | --- | --- |
| `domain/model` | Entidades, value objects y reglas | Solo JDK |
| `domain/port` | Interfaces que el dominio necesita: repositorio, festivos | `domain/model` |
| `domain/service` | Reglas que combinan modelo y puertos: simulador, fecha de valoración | `domain` |
| `application/command` | Handlers que modifican estado | `domain` |
| `application/query` | Handlers de solo lectura, modelo de lectura y su puerto | `domain` |
| `infrastructure/web` | Controladores, DTOs, manejo de errores | `application`, `domain` |
| `infrastructure/persistence`, `calendario` | Adaptadores de los puertos: JDBC y CSV de festivos | `application`, `domain` |
| `infrastructure/config` | Beans que conectan todo | Todas |

- **Dominio puro:** sin Spring, Jackson, Jakarta ni JDBC. Los beans se declaran en `infrastructure/config`. `ArquitecturaTest` lo verifica.
- **CQRS:** un comando cambia estado y no sirve para consultar; una consulta nunca escribe. Handlers, modelos y controladores separados. `POST /api/v1/retiros-parciales/simulaciones` es el comando y `GET .../simulaciones/{id}` la consulta.
- **SOLID:** una razón de cambio por clase; un motivo o regla nueva se agrega sin modificar las demás; puertos pequeños; dependencias por constructor hacia abstracciones.
- No agregar abstracciones sin un uso actual.
- Los DTO no llegan al dominio ni las entidades salen en la respuesta.
- Persistencia con `spring-boot-starter-jdbc`, no JPA. No modificar `V1`; las migraciones deben servir en H2 y PostgreSQL 16. La tabla está en `V1_1` porque la rama `feature/auditoria-simulaciones` ocupa `V2`.

## Pruebas

- Primero la prueba, luego el código. El dominio se prueba sin Spring.
- Cada regla cubre partición, frontera y precedencia. Se comprueban código, monto **y** fecha.
- R03, R99 y los casos borde sin dorado necesitan pruebas propias.
- La prueba de paridad ejecuta los 200 casos contra el código de producción.
- No debilitar, borrar ni desactivar una prueba para lograr un verde.

## Comandos

Requiere Java 21 y Maven 3.9+. Si `java -version` muestra otra versión, exportar `JAVA_HOME` (en macOS, `export JAVA_HOME=$(/usr/libexec/java_home -v 21)`).

```bash
git config core.hooksPath .githooks            # una vez por clon: activa el pre-commit

cp .env.example .env && docker compose up -d   # base de datos local, desde la raíz

# Desde service/
mvn -B verify                                  # build, pruebas y cobertura, igual que CI
mvn test -Dtest=MiClaseTest#miMetodo           # una clase o un método
set -a; source ../.env; set +a; mvn spring-boot:run   # Spring no lee .env por sí solo

python3 .claude/hooks/test_bloquear_secretos.py       # pruebas del hook, desde la raíz
```

Las pruebas usan H2 (`@ActiveProfiles("test")`) y no necesitan Docker.

## Arnés

| Pieza | Uso |
| --- | --- |
| Skill `paridad-rpg-java` | Diseñar pruebas y comparar contra casos dorados |
| Agente `revisor-seguridad` | Revisión OWASP de un diff o PR, con criterios de rechazo |
| Comando `/migrar-regla <regla>` | Encadena especificación, pruebas, código, paridad y revisión |
| Hook `bloquear_secretos.py` | Bloquea commits con secretos, en Claude Code y en git |
| Hook `exportar_transcripcion.py` | Exporta cada sesión a `sessions/`, censurada |

El arnés es propio: no copiar configuraciones de terceros.

## Seguridad

Ante una duda entre rapidez y seguridad, gana la seguridad. Está prohibido:

- Escribir credenciales en código, configuración, pruebas, documentación o prompts. Solo variables de entorno (`DB_URL`, `DB_USER`, `DB_PASSWORD`). `.env` no se versiona.
- Evadir los hooks (`--no-verify`, desactivarlos o partir un secreto). Un falso positivo se corrige en el patrón, con su prueba.
- Construir SQL concatenando datos. Siempre parámetros.
- Registrar en logs o errores datos del afiliado, montos o saldos. En los logs, solo el id de la simulación y el código.
- Exponer trazas, SQL o nombres de clases en las respuestas. Los errores usan `application/problem+json`.
- Calcular o guardar dinero en `double` o `float`. Siempre `BigDecimal` y `NUMERIC`.
- Ignorar excepciones o aprobar ante un fallo. Ante un error no se guarda ni se aprueba nada.
- Agregar dependencias sin justificarlas, o usar datos que no sean los sintéticos del repositorio.

Toda entrada HTTP se valida en la frontera: obligatoriedad, precisión, escala, longitud y signo.

## Convenciones

- Commits pequeños con prefijo de reto: `R1:`, `R2:`, `R3:`, `R4:`. Sin crédito a la IA. Commit y push solo con aprobación de la persona.
- Documentación, Javadoc y nombres de pruebas en español.
- Revisar `sessions/` antes de commitear: la censura funciona por patrones y puede dejar pasar algo.
- Decisiones y salidas rechazadas de la IA se registran en `AI_LOG.md` cuando ocurren.
