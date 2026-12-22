# Registro de deuda

Lo que se conservó, se dejó fuera o no es convencional, con lo que haría falta para resolverlo. El detalle de cada regla está en `spec/spec.md`; aquí solo se sigue su estado.

Estados: **resuelta**, **negocio** (espera una respuesta), **técnica** (la decide el equipo).

## Heredada del legado

| ID | Qué ocurre | Riesgo | Corrección posible | Estado |
| --- | --- | --- | --- | --- |
| DL-1 | Un embargo mayor que el saldo aprobaba dinero (CT-01) | Alto | Aplicada: responde R03; cambiaron 4 casos | Resuelta, ADR 0002 |
| DL-2 | La antigüedad cuenta año y mes, sin mirar el día: 335 días cumplen y 364 no (CT-03) | Medio: aprueba antes del año | Comparar con la fecha de afiliación más un año; cambiarían 5 casos | Técnica: se mantiene por decisión (ADR 0002); cambiarla requiere aprobación de negocio |
| DL-3 | La tabla de festivos terminaba en 2024 y se valoraba en festivos (CT-04) | Medio | Aplicada: calendario de 2023 a 2027; cambiaron 5 casos | Resuelta, ADR 0002 |
| DL-4 | El calendario termina en 2027 y nadie se entera si falta un año (S-6) | Medio. Vence en 2028 | Avisar o rechazar cuando el año no tenga festivos, y asignar quién lo actualiza | Técnica: cargar 2028 antes de que empiece. Falta asignar responsable |
| DL-5 | El 90 % se trunca aunque el documento pide redondear (CT-02) | Bajo, 1 peso | `RoundingMode.HALF_UP`; cambian 21 casos | Negocio; se conserva por decisión (ADR 0001, D-4) |
| DL-6 | Se responde "aprobado parcial" por 0 pesos (CB-12, CB-18) | Bajo | Rechazar cuando el máximo sea 0 | Negocio: programa y documento coinciden (S-5); cambiarlo sería una regla nueva |
| DL-7 | Hasta el día 25 se valora el mismo día, aunque sea fin de semana o festivo (RN-13) | Por confirmar | Ninguna sin una regla nueva: programa y documento coinciden | Negocio |

## Del servicio

| ID | Qué ocurre | Riesgo | Corrección posible | Estado |
| --- | --- | --- | --- | --- |
| DS-1 | No hay autenticación ni control de acceso por simulación | Alto. Bloquea producción | Autenticación corporativa y validar a quién pertenece cada simulación | Técnica |
| DS-2 | Repetir un `POST` crea otra simulación | Bajo: simular no mueve dinero | Clave de idempotencia | Técnica |
| DS-3 | `mvn verify` usa H2. PostgreSQL solo se prueba en el trabajo `paridad-postgresql` del pipeline, con los 200 casos | Bajo | Testcontainers para todas las pruebas; requiere aprobar la dependencia | Técnica |
| DS-4 | La prueba de carga se hizo con un script temporal y no mide capacidad real | Bajo | Definir la carga esperada y automatizar la prueba | Técnica |
| DS-5 | Esta rama y el PR `feature/auditoria-simulaciones` crean una migración `V2`; con ambas, el servicio no arranca | Alto si se integran las dos | Conservar `V2` aquí y pedir `V3` en ese PR (Reto 4) | Técnica |
| DS-6 | Cada `POST` guarda una fila, sin límite de peticiones ni plazo de retención | Medio | Límite de tasa en el gateway y política de retención | Técnica |
| DS-7 | Spring Boot 3.3.5 viene fijado por el esqueleto y no se han analizado las dependencias | Por confirmar | Análisis de dependencias en el pipeline y actualizar la versión | Técnica |
| DS-8 | El gitleaks del pipeline no detecta la contraseña del PR de auditoría: revisó ese commit y no encontró fugas | Alto: da una confianza falsa | Agregar una regla propia para contraseñas en archivos de configuración, después de rotar esa clave | Técnica |

## Del arnés

| ID | Qué ocurre | Riesgo | Corrección posible | Estado |
| --- | --- | --- | --- | --- |
| DA-1 | Las skills y `/migrar` asumían Spring Boot, Maven y Flyway | Medio: limitaba su uso en otras migraciones | Aplicada: el método es general y lo propio del stack está en `CLAUDE.md`. `pre-commit` sigue siendo de este repositorio | Resuelta |
| DA-2 | El hook de Claude evita descuidos, pero se puede rodear con un script | Bajo: `pre-commit` y el pipeline lo respaldan | Protección de ramas en GitHub | Técnica |
