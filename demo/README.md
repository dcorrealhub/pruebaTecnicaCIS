# Demostración

Requisitos: Java 21, Maven 3.9+, Docker y Windows PowerShell. Ejecuta los comandos desde la raíz del repositorio.

## 1. Configurar

Crea `.env` a partir de `.env.example` y define `DB_PASSWORD` y las cuatro contraseñas `DEMO_..._PASSWORD`, de 12 a 72 caracteres. Este archivo no se versiona.

## 2. Levantar

```powershell
docker compose up -d
```

En otra terminal, que queda ocupada mientras el servicio está en ejecución:

```powershell
cd service; mvn spring-boot:run
```

El servicio está listo cuando `http://localhost:8080/actuator/health` responde `UP`.

## 3. Recorrer la API

```powershell
powershell -ExecutionPolicy Bypass -File demo/demo.ps1
```

Son 14 pasos: reglas del legado con casos dorados, perfiles de acceso y validación. Cada uno muestra la petición, la respuesta y si coincide con lo esperado.

## 4. Mostrar la paridad

```powershell
cd service; mvn -B verify; cd ..
```

```powershell
java .claude/skills/paridad-rpg/scripts/CompararParidad.java golden/casos.csv service/target/paridad/obtenido.csv caso_id
```

## 5. Detener

`Ctrl + C` en la terminal del servicio, y después:

```powershell
docker compose down
```

La base de datos no conserva las simulaciones después de este comando.
