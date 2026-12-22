# Verificación contra PostgreSQL: caso C003 del golden

El candidato corrió la prueba en su terminal el 22/12/2026, contra el servicio conectado al PostgreSQL local de
`docker compose`. El agente no la ejecutó; transcribe la salida que recibió. Datos sintéticos.

## POST

`POST /api/v1/retiros-parciales/simulaciones`

```json
{"fechaRadicacion":"2025-02-08","motivo":"VI","fechaAfiliacion":"2006-11-12","saldoDisponible":22212395.12,"valorEmbargos":8591500.05,"valorMatricula":0,"montoSolicitado":1300000}
```

Respuesta:

```json
{"id":"3c1898f5-bea7-46af-9722-ce19c6ce3f54","codigoResultado":"A00","montoAprobado":1300000,"fechaValoracion":"2025-02-08"}
```

## GET

`GET /api/v1/retiros-parciales/simulaciones/3c1898f5-bea7-46af-9722-ce19c6ce3f54`

```json
{"id":"3c1898f5-bea7-46af-9722-ce19c6ce3f54","fechaRadicacion":"2025-02-08","motivo":"VI","codigoResultado":"A00","montoAprobado":1300000,"fechaValoracion":"2025-02-08"}
```

## Resultado

Coincide con lo esperado para C003 (`A00`, `1300000`, `2025-02-08`). El `GET` no devuelve saldo, embargos,
matrícula ni monto solicitado.
