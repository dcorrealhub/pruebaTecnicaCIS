# Microservicio de simulaciones

## Arquitectura

- `domain`: modelos y `SimuladorRetiro`, sin dependencias de Spring.
- `application.command` y `application.query`: manejadores separados para escritura y lectura.
- `domain.port`: contratos de persistencia.
- `infrastructure.web`: adaptadores REST, validación estructural y respuestas HTTP.
- `infrastructure.persistence`: adaptador JDBC; Flyway crea el esquema en PostgreSQL.

El identificador de recurso de simulación es un UUID. `idSolicitud` conserva el identificador de 10 caracteres del registro DDS.

## Ejecutar localmente

Requiere Java 21, Maven 3.9+ y Docker. Desde la raíz del repositorio:

```powershell
docker compose up -d
```

Configura en el entorno local `DB_URL`, `DB_USER` y `DB_PASSWORD` (no los publiques) y luego inicia el servicio:

```powershell
mvn -B -f service/pom.xml spring-boot:run
```

La URL predeterminada de base de datos es `jdbc:postgresql://localhost:5432/retiros`; usuario y contraseña no tienen valores por defecto en la aplicación.

## Contrato REST

### Crear una simulación

`POST http://localhost:8080/api/v1/retiros-parciales/simulaciones`

```json
{
  "idSolicitud": "DEMO000001",
  "fechaRadicacion": "2025-11-26",
  "motivo": "ED",
  "fechaAfiliacion": "2020-01-01",
  "saldoDisponible": 10000000.00,
  "valorEmbargos": 0.00,
  "valorMatricula": 2500000,
  "montoSolicitado": 3000000
}
```

El servicio responde `201 Created`, incluye `Location` y devuelve el UUID, código, monto y fecha de valoración. Los errores estructurales del JSON o de las longitudes/precisiones DDS responden `400 ENTRADA_INVALIDA`. Las solicitudes estructuralmente válidas con errores funcionales devuelven un código RPG (`R01`–`R04`) dentro del resultado de la simulación.

**Decisión técnica provisional (no es aprobación de negocio):** si el RPG produce un resultado de aprobación (`A00`/`A01`) con monto aprobado cero o negativo, el adaptador REST responde `422 RESULTADO_CONTRATO_PENDIENTE` antes de persistir la simulación. El dominio conserva el resultado caracterizado. Los rechazos RPG como `R04` siguen su flujo funcional normal. El tratamiento de estos montos sigue pendiente de negocio.

Ejemplo PowerShell para crear y luego consultar:

```powershell
$body = @{
  idSolicitud = "DEMO000001"
  fechaRadicacion = "2025-11-26"
  motivo = "ED"
  fechaAfiliacion = "2020-01-01"
  saldoDisponible = 10000000.00
  valorEmbargos = 0.00
  valorMatricula = 2500000
  montoSolicitado = 3000000
} | ConvertTo-Json

$simulacion = Invoke-RestMethod `
  -Method Post `
  -Uri "http://localhost:8080/api/v1/retiros-parciales/simulaciones" `
  -ContentType "application/json" `
  -Body $body

Invoke-RestMethod `
  -Uri "http://localhost:8080/api/v1/retiros-parciales/simulaciones/$($simulacion.id)"
```

### Consultar una simulación

`GET http://localhost:8080/api/v1/retiros-parciales/simulaciones/{uuid}`

Devuelve `200 OK` con el resultado persistido o `404 SIMULACION_NO_ENCONTRADA`.

Los rechazos exponen `fechaValoracion: null`, conforme a la representación vacía de los casos dorados. La API recibe los datos de solicitud completos, por lo que `R99` (registro de entrada inexistente en el archivo RPG) está en el catálogo, pero no es un resultado alcanzable por este contrato. No se convierte la ausencia de una simulación consultada en `R99`.

## Pruebas

Desde la raíz, ejecuta `mvn -B -f service/pom.xml verify`. La prueba `GoldenParityTest` lee las 200 filas directamente desde `golden/casos.csv`.
