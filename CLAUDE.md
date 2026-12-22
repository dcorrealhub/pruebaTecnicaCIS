# Migración de RETCES01 a Spring Boot

Microservicio que reemplaza a `RETCES01`, un programa RPG IV del AS400 que simula retiros parciales de cesantías. Todo el contenido es sintético.

## Fuentes de verdad

Lee la spec antes de tocar reglas de negocio. Este archivo no las repite.

| Fuente | Uso |
| --- | --- |
| `spec/spec.md` | Reglas RN-01 a RN-09, contrato REST, modelo de datos y Gherkin. Manda sobre todo lo demás |
| `docs/adr/` | Decisiones y sus razones |
| `golden/casos.csv` | 200 casos con la salida del legado. Solo lectura |
| `legacy/` | Código RPG original. Solo lectura |
| `docs/reglas-negocio.md` | Documento de 2016, incompleto. Solo contexto |
| `docs/festivos-colombia-2025-2027.csv` | Calendario de festivos |

Si la spec no responde una duda de negocio, pregunta. No inventes la regla.

## Dominio

- Una **solicitud** pide un monto por un **motivo**: `VI` (vivienda) o `ED` (educación).
- El resultado es un **código** (`A00`, `A01`, `R01` a `R04`), un **monto aprobado** y una **fecha de valoración**.
- `R99` solo aparece al consultar una simulación que no existe.
- El **orden de evaluación** de las reglas es parte del contrato.
- La paridad esperada es **191/200**. Las 9 diferencias corrigen dos defectos del legado, D1 y D2 (ADR 0001). No las «arregles» para llegar a 200.
- D1, D3 y D4 esperan respuesta del panel. Cada una debe poder cambiarse en un solo punto del código.

## Arquitectura

Paquete base: `co.com.proteccion.cis.retiros`, en `service/`.

| Capa | Contiene | Puede depender de |
| --- | --- | --- |
| `domain/model` | Entidades, value objects y reglas | Solo Java |
| `domain/port` | Interfaces: repositorio, calendario | `domain/model` |
| `application/command` | Casos de uso que escriben | `domain` |
| `application/query` | Casos de uso que leen | `domain` |
| `infrastructure/web` | Controladores, DTO y manejo de errores | `application`, `domain` |
| `infrastructure/persistence` | Adaptadores JDBC de los puertos | `domain` |
| `infrastructure/calendario` | Calendario de festivos desde CSV | `domain` |
| `infrastructure/configuracion` | Declaración de los beans | Todas |

**Clean Architecture**
- Las dependencias apuntan hacia adentro.
- `domain` y `application` no importan Spring, JDBC ni Jackson. Los beans se declaran en `infrastructure`.
- Los DTO no salen de `infrastructure/web`. El dominio no conoce JSON ni tablas.

**CQRS**
- `command` y `query` no se importan entre sí.
- Un handler por caso de uso. Una consulta nunca escribe.

**SOLID**
- Cada regla `RN-xx` vive en un solo punto del dominio.
- Un motivo nuevo se agrega sin modificar los existentes.
- Los puertos son pequeños: quien lee no depende de métodos de escritura.
- Los handlers reciben puertos por constructor, nunca implementaciones.

## Convenciones

- Java 21. Nombres de dominio en español, los mismos de la spec: `montoSolicitado`, `fechaValoracion`.
- Dinero siempre en `BigDecimal`, con escala y redondeo explícitos. Nunca `double` ni `float`.
- Fechas de negocio en `LocalDate`. El dominio no lee el reloj del sistema.
- Objetos de dominio inmutables; `record` cuando sea posible.
- Los rechazos de negocio son resultados, no excepciones.
- Migraciones Flyway nuevas: `V<n>__descripcion.sql`. No edites una ya integrada.
- Las pruebas citan la regla o el caso que cubren: `RN-05`, `C014`, `P03`.
- El código de producción y de pruebas lo escribe la IA. Una corrección manual se registra en `AI_LOG.md`.

## Comandos

```bash
cp .env.example .env                       # valores locales; no se versiona
docker compose up -d                       # PostgreSQL local
cd service && mvn -B verify                # compila y ejecuta todas las pruebas
cd service && mvn -B test -Dtest=MiPrueba  # una sola clase
```

Las pruebas usan H2 y no necesitan Docker. Se requiere Java 21 y Maven 3.9+. Si no están en el PATH, define `JAVA_HOME` y `MAVEN_HOME` en `.claude/settings.local.json`, que no se versiona:

```json
{ "env": { "JAVA_HOME": "C:/ruta/jdk-21", "MAVEN_HOME": "C:/ruta/maven" } }
```

## Prohibiciones de seguridad

- **Secretos:** nunca en código, configuración, pruebas ni documentación. Usa variables de entorno sin valor por defecto.
- **Datos reales:** solo los datos sintéticos de este repositorio.
- **Logs:** nunca montos, saldos, embargos ni el cuerpo de la petición, a ningún nivel. Registra solo el `id` de la simulación y el código de resultado.
- **`golden/` y `legacy/`:** no se editan. Si una prueba de paridad falla, se corrige el servicio o se documenta la causa.
- **SQL:** siempre con parámetros, nunca concatenado.
- **Errores:** la respuesta no incluye stack trace, SQL ni nombres de clases.
- **Commits:** no evites el hook ni uses `--no-verify`.

## Arnés

| Pieza | Uso |
| --- | --- |
| `/migrar <programa>` | Especifica, se detiene para aprobación, genera y revisa |
| Skill `verificar-paridad` | Compara contra los casos dorados y exige causa en cada diferencia |
| Subagente `revisor-seguridad` | Revisión OWASP de solo lectura |
| Hook `.claude/hooks/pre-commit.sh` | Bloquea `git commit` con secretos o pruebas en rojo |

Límites del hook:
- Solo cubre commits hechos por Claude Code. Los de una terminal los revisa CI con gitleaks.
- Prueba los archivos en disco, no el stage. Antes de un commit parcial, revisa `git status`.
- Corre en todo commit, también en los de documentación.

## Git

- Trabaja en la rama actual. Nunca hagas commit ni push a `main`.
- Commits pequeños, en inglés, con el prefijo del reto: `R2: add parity verification skill`.
- Commit y push solo con visto bueno explícito.
- Al cerrar un reto, actualiza `AI_LOG.md`: decisiones, salidas rechazadas y cómo se verificaron.
