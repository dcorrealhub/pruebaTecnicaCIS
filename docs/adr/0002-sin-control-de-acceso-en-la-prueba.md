# ADR 0002: sin control de acceso en la prueba

- **Estado:** aceptado, solo para esta prueba técnica
- **Fecha:** 2026-12-22

## Contexto

La API permite crear y consultar simulaciones sin autenticación. El revisor de seguridad lo reportó con severidad alta (OWASP A01). El repositorio no define usuarios, roles ni un identificador del afiliado, y la spec deja la autenticación fuera del alcance.

## Decisión

Se acepta el riesgo mientras el servicio se use solo en la prueba, con datos sintéticos. No se inventa un modelo de usuarios.

## Consecuencias

- Quien tenga el `id` de una simulación puede ver su resultado. El `id` es un UUID aleatorio, no hay listado y la consulta no devuelve saldos ni embargos.
- Cualquiera con acceso de red puede crear simulaciones.
- El revisor de seguridad seguirá dando `RECHAZADO` por este hallazgo.

## Antes de producción

Este ADR no autoriza un despliegue. Se exige:

1. Autenticar todas las peticiones a la API.
2. Validar que el afiliado autenticado sea el dueño de la simulación. Requiere guardar a quién pertenece, dato que hoy no existe en la solicitud.
