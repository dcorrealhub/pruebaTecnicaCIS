# CLAUDE.md

Migración del programa RPG IV `RETCES01` (simulación de retiro parcial de cesantías) a un microservicio Spring Boot 3 con Java 21. Los datos y las reglas son ficticios.

**Objetivo: paridad del 100 % con el legado.** El servicio reproduce lo que el programa hace hoy, incluidos sus defectos conocidos.

## Fuentes y autoridad

1. `spec/spec.md`: la especificación vigente. Léela antes de tocar el dominio.
2. `legacy/RETCES01.rpgle` y `golden/casos.csv`: el comportamiento real. Ante una duda, mandan ellos.
3. `docs/reglas-negocio.md`: la intención del negocio. **No** autoriza a cambiar el comportamiento.

Si el documento funcional contradice al legado, implementa el legado y registra la diferencia como mejora propuesta en la sección 6 de la especificación (M1 a M6). No implementes una mejora sin una decisión explícita de negocio.

## Dominio

- Motivos activos: `VI` (vivienda) y `ED` (educación). `CA` (calamidad) devuelve R01.
- Códigos: A00 aprobado total, A01 aprobado parcial, R01 motivo, R02 antigüedad, R03 sin saldo, R04 monto inválido, R99 no existe.
- Las reglas RN-01 a RN-11 se evalúan en el orden de la especificación, y la primera que falla termina el proceso.

El legado no cumple todas las reglas de negocio. Las diferencias ya están identificadas en `.claude/skills/paridad-rpg/referencias/mejoras-RETCES01.md`: consúltalo en lugar de analizarlas otra vez. Comportamientos que parecen errores y **no** debes corregir:

- El neto usa valor absoluto: con embargos mayores que el saldo, se aprueba (M1).
- La tabla de festivos solo cubre 2023 y 2024 (M2). `docs/festivos-colombia-2025-2027.csv` no se usa.
- El 90 % se trunca a pesos enteros, no se redondea (M3).
- La antigüedad cuenta cambios de mes, sin mirar el día (M4).
- Los importes negativos se calculan (M5) y puede haber A01 por 0 pesos (M6).

## Arquitectura

Paquete base: `co.com.proteccion.cis.retiros`. Las dependencias apuntan hacia el dominio.

| Paquete | Contiene | Puede depender de |
| --- | --- | --- |
| `domain.model` | Entidades y value objects | Solo del JDK |
| `domain.port` | Interfaces que necesita el dominio | `domain.model` |
| `domain.service` | Reglas RN y políticas por motivo | `domain.model`, `domain.port` |
| `application.command` | Escritura: comandos y handlers | `domain`, `application.seguridad` |
| `application.query` | Lectura: consultas y handlers | `domain`, `application.seguridad` |
| `application.seguridad` | Usuario, perfiles y sus permisos | Solo del JDK |
| `infrastructure.web` | Controladores, DTO y errores | `application`, `domain`, `infrastructure.seguridad` |
| `infrastructure.seguridad` | Autenticación y permisos HTTP | `application` |
| `infrastructure.config` | Ensamblado de componentes | Todas |
| `infrastructure.persistence` | Adaptadores JDBC | `domain` |
| `infrastructure.calendario` | Festivos del legado | `domain` |

- **Clean Architecture:** nada de Spring, Jakarta, JDBC ni JSON en `domain`. Los handlers tampoco dependen de `infrastructure`; se registran como beans desde la infraestructura.
- **CQRS:** `command` y `query` no se importan entre sí. Un handler de consulta nunca escribe. Los puertos de lectura y escritura son interfaces distintas.
- `ArquitecturaTest` comprueba estas dependencias.
- **SOLID:** una clase por regla o política con una razón de cambio; dependencias por constructor y hacia interfaces.
- Los controladores solo traducen HTTP. Ninguna regla de negocio en controladores, SQL ni DTO.

## Convenciones

- Código, pruebas y documentación en español; términos técnicos y sufijos habituales en inglés (`Handler`, `Repository`, `Controller`).
- Objetos inmutables: `record` cuando aplique. Constructor que valida sus invariantes.
- Dinero con `BigDecimal`, escala y `RoundingMode` explícitos. Nunca `double` ni `float`. Compara con `compareTo`, no con `equals`.
- Fechas con `LocalDate`. El dominio no llama a `LocalDate.now()`: la fecha llega como dato.
- Migraciones Flyway nuevas (`V2__...`, `V3__...`); no edites una ya aplicada.
- Donde el código reproduce una de esas diferencias, márcala con `// MEJORA M1: ...` y fíjala con una prueba `@Tag("mejora-M1")`.
- Cada regla cita su identificador (`RN-05`) en la prueba que la cubre.
- Agregar una dependencia al `pom.xml` exige justificarla en `AI_LOG.md`.

## Pruebas

- Pruebas unitarias del dominio sin Spring ni base de datos, con los casos borde de la sección 7 de la especificación.
- Prueba de paridad con los 200 casos de `golden/casos.csv`: compara código, monto y fecha. **Exige 200 de 200.**
- Si una prueba falla, corrige la causa. No la desactives, no relajes la aserción y no codifiques casos por su identificador.

## Seguridad: prohibiciones

- No escribas secretos, contraseñas ni tokens en código, configuración, pruebas o documentación. Usa variables de entorno (`.env.example`).
- No leas ni muestres el contenido de `.env`.
- No construyas SQL concatenando texto: solo parámetros enlazados.
- No devuelvas trazas, SQL ni nombres de clases en las respuestas de error.
- No registres en logs saldos, montos ni identificadores de afiliados.
- No expongas más endpoints de Actuator que `health` e `info`.
- No uses datos reales de personas.

### Perfiles

`AFILIADO`, `ASESOR` y `AUDITOR`. Permisos y reglas SEG-01 a SEG-07 en la sección 11 de `spec/spec.md`.

- Todo endpoint nuevo se deniega por defecto y declara qué perfiles lo usan. Sin fila en la tabla de permisos, no se publica.
- El usuario y el perfil salen de la autenticación, nunca del cuerpo, la URL ni un encabezado propio.
- La tabla de permisos está en `Perfil`; `SeguridadConfig` la usa para los endpoints. No la dupliques.
- La propiedad y los datos visibles se deciden en `application`, sin Spring. El dominio no conoce los perfiles: un perfil nunca cambia el cálculo.
- Cada permiso se prueba en ambos sentidos: el perfil que puede y los que no.

## Archivos y ramas protegidos

- No modifiques `legacy/`, `golden/`, `docs/reglas-negocio.md` ni `docs/festivos-colombia-2025-2027.csv`.
- No hagas commits en `main` ni toques `feature/auditoria-simulaciones`.
- No abras ni copies las ramas de otros candidatos.

## Comandos

```bash
cp .env.example .env                       # valores locales; no se versiona
docker compose up -d                       # PostgreSQL 16
cd service && mvn spring-boot:run          # levanta la API en el puerto 8080; lee ../.env
cd service && mvn -B verify                # compila y ejecuta todas las pruebas (usa H2)
cd service && mvn -B test -Dtest=Clase     # una sola clase
bash .claude/hooks/probar-guardia.sh       # prueba el hook de commits
```

## Forma de trabajo

1. Las reglas se migran con `/migrar-regla RN-xx`: especificación, generación, paridad y revisión.
2. La skill `paridad-rpg` explica cómo traducir RPG y demostrar paridad.
3. Antes de un commit, usa los subagentes `revisor-paridad` (reglas y cálculos) y `revisor-seguridad` (OWASP y arquitectura).
4. Commits pequeños con prefijo `R1:` a `R4:`. Un hook bloquea los commits con secretos, archivos protegidos o pruebas fallidas.
5. No hagas push ni abras pull requests sin autorización.
6. Registra en `AI_LOG.md` las decisiones, las propuestas rechazadas y toda corrección manual al código, con su motivo.
