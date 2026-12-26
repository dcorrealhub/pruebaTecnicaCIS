# CLAUDE.md

Guía para trabajar en este repositorio con Claude Code. Responde y documenta en español claro.

## Dominio

`RETCES01` es un programa RPG IV que simula el retiro parcial de cesantías. Lo migramos a un microservicio Spring Boot con **paridad funcional demostrada**: primero se reproduce lo que hace hoy, incluso lo que parece un defecto.

Lee la fuente antes de tocar código. Este archivo no repite las reglas:

| Necesitas | Está en |
|---|---|
| Reglas `RN-xx`, códigos de resultado y casos borde | [spec/spec.md](spec/spec.md), secciones 2 a 5 |
| Contradicciones `CT-x` y preguntas `P1` a `P3` | [spec/spec.md](spec/spec.md), secciones 7 y 9 |
| Contrato REST y sus decisiones `C-x` | [spec/spec.md](spec/spec.md), sección 10 |
| Qué fuente manda y por qué | [docs/adr/0001-fuente-de-verdad.md](docs/adr/0001-fuente-de-verdad.md) |

**Bloqueo de producción:** el servicio no sale a producción mientras P1 siga sin respuesta.

## Prohibiciones

1. **No modificar `golden/` ni `legacy/`**, tampoco para que pase una prueba. Son la evidencia de cómo funciona hoy el legado.
2. **No hacer commit con secretos o con pruebas en rojo**, ni saltarse los hooks (`--no-verify`).
3. **No cambiar una regla de negocio sin una decisión registrada del responsable del repositorio.**
   - La decisión es un ADR en `docs/adr/` con estado "aceptada" que indique quién la aprobó en el negocio.
   - Sin ese ADR: detente, explica qué regla y qué casos cambiarían, y pregunta. No implementes el cambio "mientras tanto".
   - Si la spec y el RPG no coinciden, o falta un caso, pregunta también. No rellenes vacíos con suposiciones.

## Arquitectura

Paquete base: `co.com.proteccion.cis.retiros`, en `service/`.

| Paquete | Contiene | Puede depender de |
|---|---|---|
| `domain.model` | Entidades, objetos de valor y reglas | Solo Java |
| `domain.port` | Interfaces que el dominio necesita | `domain.model` |
| `domain.service` | Cálculo de reglas que usa puertos | `domain.model`, `domain.port` |
| `application.command` | Casos de uso que escriben | `domain` |
| `application.query` | Casos de uso que leen | `domain` |
| `infrastructure.web` | Controladores, DTO y errores HTTP | `application`, `domain` |
| `infrastructure.persistence` | Implementación de los puertos | `domain` |
| `infrastructure.config` | Crea los objetos de `application` y conecta los puertos | Todos los anteriores |

**Clean Architecture**
- Las dependencias apuntan hacia `domain`. En `domain` no se importa Spring, JDBC, Jackson ni Jakarta.
- `application` tampoco usa clases de Spring; sus objetos se crean en `infrastructure.config`.
- Las reglas `RN-xx` de cálculo viven solo en `domain`, no en controladores, SQL ni DTO.
- El calendario de festivos entra por un puerto.

**CQRS**
- El comando simula y guarda. La consulta devuelve lo guardado: no recalcula ni escribe.
- Cada lado tiene su handler y su modelo. No comparten un servicio común.

**SOLID, aplicado aquí**
- Una razón de cambio por clase: validar el formato, calcular y guardar van separados.
- Puertos pequeños, uno por necesidad, definidos por quien los usa.
- Las dependencias se reciben por constructor.
- No crees abstracciones sin un segundo uso real o una frontera de arquitectura.

## Convenciones

- Java 21. Objetos inmutables (`record`) cuando sea posible.
- Dinero con `BigDecimal` y redondeo explícito. Nunca `double` ni `float`.
- Nombres de negocio en español, como en la spec; sufijos técnicos habituales (`Handler`, `Controller`, `Repository`).
- Cada prueba de una regla cita su identificador, por ejemplo `@DisplayName("RN-07: ...")`.
- Una prueba que falla se investiga. No se borra, desactiva ni debilita para dejarla en verde.
- Las diferencias de paridad se explican en `reports/paridad.md`; no se fuerza la coincidencia.
- La prueba de paridad compara los 200 casos y falla si alguno difiere sin estar documentado en `reports/paridad.md`. No basta con escribir el CSV.
- Cambios de esquema en una migración Flyway nueva. No se edita una ya aplicada.
- Una dependencia nueva en `pom.xml` se propone y justifica antes de añadirla.

## Seguridad

- Credenciales solo por variables de entorno. No leas ni muestres `.env`; usa `.env.example` como referencia.
- SQL siempre parametrizado, nunca concatenado.
- Valida la entrada en el borde web, según la sección 10.2 de la spec.
- No escribas en los logs los datos de la solicitud ni credenciales.
- Los errores HTTP no incluyen trazas, SQL ni nombres internos.
- Usa solo los datos sintéticos de este repositorio.

## Forma de trabajo

- Cambios pequeños y fáciles de revisar. Evita scripts largos que editen y comprueben a la vez.
- Modifica `.claude/` y `.githooks/` solo con la herramienta de edición, nunca con un script o un comando, para que se vea cada diferencia.
- Un comando que no se pueda leer completo en pantalla se guarda en un archivo temporal, y se da la ruta para revisarlo antes de ejecutarlo.
- Presenta la evidencia de lo que ejecutaste. Si algo no se probó, dilo.
- Espera el visto bueno antes de cada commit. No hagas push sin que te lo pidan.
- Commits con el prefijo del reto: `R2: descripción breve`.
- Registra en `AI_LOG.md` las decisiones, las salidas rechazadas y el código corregido a mano.
- No consultes ramas ni commits de otros participantes. Única excepción: `feature/auditoria-simulaciones`, el pull request que se revisa en el Reto 4.

## Comandos

```bash
git config core.hooksPath .githooks   # una vez por clon: activa los controles del commit
mvn -B -f service/pom.xml verify      # compila y prueba; usa H2, no necesita Docker
```

El commit ejecuta las pruebas si cambia `service/`; dale hasta 10 minutos de tiempo límite.

- `/migrar <PROGRAMA>`: especificación, generación y revisión, con una parada para aprobar cada etapa.
- Skill `paridad-rpg`: compara la salida de Java con los casos dorados.
- Subagente `revisor-paridad`: revisión de paridad y reglas, de solo lectura.
