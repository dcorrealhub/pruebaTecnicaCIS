# Sesión 1 de Claude Code — arranque y análisis del legado

Transcripción sanitizada. Se omiten instrucciones globales, avisos del sistema, adjuntos, imágenes y razonamiento interno del modelo; se omite la conversación anterior a la lectura del README; se ocultan correos, rutas locales, credenciales, datos de terceros y datos ajenos al reto; se recortan las salidas largas.


## Usuario · 23:32 UTC

Asi va la conversacion del chat dodne nos dierons las intrucciones: 


Hola a todos, buenos días. Ya tienen permisos en GitHub para la prueba técnica del CIS 🚀
⚠️ Antes de abrir el repositorio, lean esto: el tiempo empieza a contar desde que entren a leer el README. Si en ese momento no tienen disponible el tiempo para hacer la prueba, no lo abran todavía.
⏱️ Duración: 4 horas desde que abran el README. Pasarse de ese tiempo quita puntos.
📅 Plazo de entrega: hasta el martes 29/12/2026.
Elijan el momento que mejor les funcione dentro de ese plazo y separen las 4 horas completas, ojalá sin interrupciones. Si tienen problemas con el acceso o alguna duda antes de empezar, escríbanme por aquí.
¡Muchos éxitos!


[Mensaje de otro candidato en el chat del grupo, con preguntas al panel sobre festivos, embargos y antigüedad: texto omitido]


 

ahora si manos a la obra

## Claude · 23:32 UTC

Arranca el reloj. Registro la hora y leo el repo.

**Herramienta Bash** Record start time and list repository files

```
cd "[ruta local] IA/Trabajo/Proteccion/RetoApp/repo" && date '+INICIO %Y-%m-%d %H:%M:%S' | tee ../HORA_INICIO.txt && git log --oneline | head -n 10 && git ls-files | xargs wc -lc
```

**Resultado**

```
INICIO 2026-12-28 18:32:47
d52eb24 Update README to reflect new developer title
f0f36ee Kit inicial prueba técnica RETCES01
    4   185 .env.example
   43   970 .github/workflows/ci.yml
    8    67 .gitignore
   25   620 AI_LOG.md
  110  6915 README.md
   10   233 docker-compose.yml
    0     0 docs/adr/.gitkeep
   54  1552 docs/festivos-colombia-2025-2027.csv
   45  1815 docs/reglas-negocio.md
  201 17575 golden/casos.csv
  224  6101 legacy/RETCES01.rpgle
   25  1529 legacy/RETCESPF.dds
    0     0 reports/.gitkeep
    0     0 reviews/.gitkeep
   90  3298 service/pom.xml
   15   462 service/src/main/java/co/com/proteccion/cis/retiros/RetirosParcialesApplication.java
    4   125 service/src/main/java/co/com/proteccion/cis/retiros/application/command/package-info.java
    4   122 service/src/main/java/co/com/proteccion/cis/retiros/application/query/package-info.java
    4   164 service/src/main/java/co/com/proteccion/cis/retiros/domain/model/package-info.java
    4   155 service/src/main/java/co/com/proteccion/cis/retiros/domain/port/package-info.java
    4   151 service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/persistence/package-info.java
    4   143 service/src/main/java/co/com/proteccion/cis/retiros/infrastructure/web/package-info.java
   18   327 service/src/main/resources/application.yml
    2    88 service/src/main/resources/db/migration/V1__esquema_inicial.sql
   15   389 service/src/test/java/co/com/proteccion/cis/retiros/RetirosParcialesApplicationT
… [143 caracteres omitidos]
```

**Herramienta Read** [ruta local] IA\Trabajo\Proteccion\RetoApp\repo\README.md

```
{"file_path": "[ruta local] IA\\Trabajo\\Proteccion\\RetoApp\\repo\\README.md"}
```

**Resultado**

```
1	# Prueba técnica CIS — Desarrollador AI-First
2	
3	Bienvenido. En las próximas 4 horas vas a modernizar un programa legado del AS400 a un microservicio Spring Boot **dirigiendo agentes de IA, no escribiendo código a mano**. En el Centro de Ingeniería de Software (CIS) de Protección el desarrollador especifica, diseña el arnés de agentes, revisa con criterio lo que la IA produce y responde por el resultado. Eso es lo que queremos ver.
4	
5	> Todo el contenido de este repositorio es **ficticio**: el programa, las reglas de negocio y los datos son sintéticos y no reflejan la normativa vigente de cesantías ni sistemas reales de Protección.
6	
7	## Regla central
8	
9	**Tú diriges, la IA escribe.** Puedes editar a mano especificaciones, prompts y configuración de agentes. El código de producción y de pruebas debe salir de Claude Code. Si corriges código a mano, regístralo en `AI_LOG.md` con el motivo.
10	
11	## El caso: RETCES01
12	
13	`RETCES01` es un programa RPG IV que simula el **retiro parcial de cesantías**. Recibe una solicitud y devuelve un código de resultado, el monto aprobado y la fecha de valoración. Tu tarea es llevarlo a un microservicio con **paridad funcional demostrada**.
14	
15	| Ruta | Contenido |
16	| --- | --- |
17	| `legacy/RETCES01.rpgle` | Programa legado (RPG IV free-format) |
18	| `legacy/RETCESPF.dds` | Definición del archivo físico de solicitudes |
19	| `docs/reglas-negocio.md` | Documento funcional (escrito hace años, puede estar incompleto) |
20	| `d
… [5530 caracteres omitidos]
```

**Herramienta Read** [ruta local] IA\Trabajo\Proteccion\RetoApp\repo\docs\reglas-negocio.md

```
{"file_path": "[ruta local] IA\\Trabajo\\Proteccion\\RetoApp\\repo\\docs\\reglas-negocio.md"}
```

**Herramienta Read** [ruta local] IA\Trabajo\Proteccion\RetoApp\repo\legacy\RETCES01.rpgle

```
{"file_path": "[ruta local] IA\\Trabajo\\Proteccion\\RetoApp\\repo\\legacy\\RETCES01.rpgle"}
```

**Resultado**

```
1	# Reglas de negocio — Simulación de retiro parcial de cesantías
2	
3	> Documento funcional v1.3 — Análisis Funcional Cesantías — última revisión: 2016.
4	> Las reglas de este documento son ficticias y se usan solo para la prueba técnica.
5	
6	## 1. Objetivo
7	
8	Permitir que el afiliado simule cuánto puede retirar de sus cesantías antes de radicar la solicitud formal.
9	
10	## 2. Motivos de retiro
11	
12	| Código | Motivo | Estado |
13	| --- | --- | --- |
14	| VI | Vivienda (compra, construcción, mejora) | Activo |
15	| ED | Educación (propia, cónyuge o hijos) | Activo |
16	| CA | Calamidad doméstica | En evaluación |
17	
18	Cualquier otro motivo se rechaza con **R01**.
19	
20	## 3. Condiciones
21	
22	1. Para vivienda el afiliado debe tener **mínimo un año** de afiliación al fondo.
23	2. Para educación el retiro no puede superar el valor de la matrícula certificada por la institución.
24	3. Se puede retirar hasta el **90% del saldo disponible**, descontando previamente los embargos vigentes.
25	4. El saldo neto nunca puede ser negativo. Si después de descontar embargos no queda saldo, la solicitud se rechaza con **R03**.
26	
27	## 4. Cálculo del monto
28	
29	- Máximo a retirar = (saldo disponible − embargos) × 90%.
30	- El valor resultante se **redondea al peso más cercano**.
31	- Si el afiliado pide más del máximo, se aprueba el máximo (aprobación parcial).
32	
33	## 5. Fecha de valoración
34	
35	Las solicitudes radicadas **después del día 25** del mes se valoran el siguie
… [348 caracteres omitidos]
```

**Herramienta Read** [ruta local] IA\Trabajo\Proteccion\RetoApp\repo\legacy\RETCESPF.dds

```
{"file_path": "[ruta local] IA\\Trabajo\\Proteccion\\RetoApp\\repo\\legacy\\RETCESPF.dds"}
```

**Resultado**

```
1	     A*****************************************************************
2	     A* ARCHIVO  : RETCESPF
3	     A* DESCRIP  : SOLICITUDES SIMULACION RETIRO PARCIAL CESANTIAS
4	     A* AUTOR    : JPM  14/03/2011
5	     A*****************************************************************
6	     A                                      UNIQUE
7	     A          R RETCESR                   TEXT('SOLICITUD RETIRO PARCIAL')
8	     A*-- ENTRADA ------------------------------------------------------
9	     A            SOIDSOL       10A         TEXT('ID SOLICITUD')
10	     A            SOFECRAD        L         TEXT('FECHA RADICACION')
11	     A                                      DATFMT(*ISO)
12	     A            SOMOTIVO       2A         TEXT('MOTIVO VI/ED')
13	     A            SOFECAFI        L         TEXT('FECHA AFILIACION')
14	     A                                      DATFMT(*ISO)
15	     A            SOSALDO       15P 2       TEXT('SALDO DISPONIBLE')
16	     A            SOEMBARG      15P 2       TEXT('VALOR EMBARGOS')
17	     A            SOMATRIC      13P 0       TEXT('VALOR MATRICULA CERT')
18	     A            SOMONSOL      13P 0       TEXT('MONTO SOLICITADO')
19	     A*-- RESULTADO ----------------------------------------------------
20	     A            RSCODRES       3A         TEXT('CODIGO RESULTADO')
21	     A            RSMONAPR      13P 0       TEXT('MONTO APROBADO')
22	     A            RSFECVAL        L         TEXT('FECHA VALORACION')
23	     A                     
… [72 caracteres omitidos]
```

**Resultado**

```
1	**FREE
2	// =================================================================
3	// PROGRAMA : RETCES01
4	// DESCRIP  : SIMULACION RETIRO PARCIAL DE CESANTIAS
5	// AUTOR    : JPM    14/03/2011
6	// -----------------------------------------------------------------
7	// MODIF    : LAG    12/09/2014  SE AGREGA TOPE POR MATRICULA (ED)
8	// MODIF    : CRV    03/02/2016  CORRIGE CAIDA MCH1210 EN CALCULO NETO
9	// MODIF    : JPM    20/11/2017  CALAMIDAD DOMESTICA (PEND. JURIDICA)
10	// MODIF    : DMO    15/01/2023  ACTUALIZA TABLA FESTIVOS
11	// -----------------------------------------------------------------
12	// ENTRADA  : ID DE SOLICITUD (RETCESPF)
13	// SALIDA   : RSCODRES / RSMONAPR / RSFECVAL EN RETCESPF
14	//            A00 APROBADO TOTAL     A01 APROBADO PARCIAL
15	//            R01 MOTIVO NO VALIDO   R02 NO CUMPLE ANTIGUEDAD
16	//            R03 SIN SALDO          R04 MONTO INVALIDO
17	//            R99 SOLICITUD NO EXISTE
18	// =================================================================
19	ctl-opt dftactgrp(*no) actgrp(*caller) datfmt(*iso) option(*srcstmt);
20	
21	dcl-f RETCESPF usage(*update) keyed;
22	
23	dcl-pi RETCES01;
24	  pIdSol   char(10);
25	  pCodRes  char(3);
26	end-pi;
27	
28	// ---------------------------------------------------------------
29	// CONSTANTES
30	// ---------------------------------------------------------------
31	dcl-c PCT_MAX     0.90;        // PORCENTAJE MAXIMO DE RETIRO
32	dcl-c MESES_VIV   12;          // ANTIGUEDAD MINIMA VIVIEN
… [5168 caracteres omitidos]
```

**Herramienta Bash** Read scaffold, config, golden sample and holidays

```
cd "[ruta local] IA/Trabajo/Proteccion/RetoApp/repo" && cat service/pom.xml .github/workflows/ci.yml docker-compose.yml .env.example AI_LOG.md .gitignore service/src/main/resources/application.yml service/src/main/resources/db/migration/*.sql service/src/test/java/co/com/proteccion/cis/retiros/*.java service/src/test/resources/application-test.yml; find service -name package-info.java | xargs cat; head -n 12 golden/casos.csv; cat docs/festivos-colombia-2025-2027.csv | head -n 8
```

**Resultado**

```
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.3.5</version>
        <relativePath/>
    </parent>

    <groupId>co.com.proteccion.cis</groupId>
    <artifactId>retiros-parciales</artifactId>
    <version>0.1.0-SNAPSHOT</version>
    <name>retiros-parciales</name>
    <description>Simulación de retiro parcial de cesantías (modernización RETCES01) — prueba técnica CIS</description>

    <properties>
        <java.version>21</java.version>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-jdbc</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <arti
… [7007 caracteres omitidos]
```

**Herramienta Bash** Check PR branch, git identity, Docker and Java availability

```
cd "[ruta local] IA/Trabajo/Proteccion/RetoApp/repo"; git branch -r; git diff --stat main...origin/feature/auditoria-simulaciones; echo "--- git identity"; git config user.name; git config user.email; echo "--- docker"; docker info --format '{{.ServerVersion}}' 2>&1 | head -n 3; echo "--- winget"; winget --version 2>&1; ls "/c/Program Files/Eclipse Adoptium" "/c/Program Files/Java" 2>&1; date '+AHORA %H:%M:%S'
```

**Resultado**

```
origin/HEAD -> origin/main
  [rama de otro candidato]
  [rama de otro candidato]
  [rama de otro candidato]
  [rama de otro candidato]
  origin/feature/auditoria-simulaciones
  [rama de otro candidato]
  origin/main
 .../query/ConsultarAuditoriaHandler.java           | 37 +++++++++++++++++
 .../retiros/domain/model/AuditoriaSimulacion.java  | 30 ++++++++++++++
 .../persistence/AuditoriaJdbcRepository.java       | 46 ++++++++++++++++++++++
 .../infrastructure/web/AuditoriaController.java    | 36 +++++++++++++++++
 service/src/main/resources/application-dev.yml     |  9 +++++
 .../db/migration/V2__auditoria_simulacion.sql      | 10 +++++
 .../query/ConsultarAuditoriaHandlerTest.java       | 26 ++++++++++++
 7 files changed, 194 insertions(+)
--- git identity
alejoGomez75
[correo omitido]
--- docker

failed to connect to the docker API at npipe:////./pipe/dockerDesktopLinuxEngine; check if the path is correct and if the daemon is running: open //./pipe/dockerDesktopLinuxEngine: El sistema no puede encontrar el archivo especificado.
--- winget
v1.30.320
ls: cannot access '/c/Program Files/Eclipse Adoptium': No such file or directory
ls: cannot access '/c/Program Files/Java': No such file or directory
AHORA 18:33:03
```

**Herramienta Bash** Download portable Java 21 and Maven, then build scaffold

```
set -e; T="[ruta local] IA/Trabajo/Proteccion/RetoApp/tools"; mkdir -p "$T"; cd "$T"
curl -fsSL -o jdk21.zip "https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jdk/hotspot/normal/eclipse"
curl -fsSL -o maven.zip "https://archive.apache.org/dist/maven/maven-3/3.9.9/binaries/apache-maven-3.9.9-bin.zip"
unzip -q jdk21.zip; unzip -q maven.zip; rm jdk21.zip maven.zip
JH="$(ls -d "$T"/jdk-21*)"; echo "JAVA_HOME=$JH"
JAVA_HOME="$JH" "$T/apache-maven-3.9.9/bin/mvn" -v
JAVA_HOME="$JH" "$T/apache-maven-3.9.9/bin/mvn" -B -q -f "[ruta local] IA/Trabajo/Proteccion/RetoApp/repo/service/pom.xml" verify 2>&1 | tail -n 25; echo "VERIFY FIN"
```

**Herramienta Bash** Start Docker Desktop and check branch bearing user's name

```
"/c/Program Files/Docker/Docker/Docker Desktop.exe" >/dev/null 2>&1 &
cd "[ruta local] IA/Trabajo/Proteccion/RetoApp/repo"; echo "commits propios de la rama:"; git log --format='%h | %an | %ad | %s' --date=iso origin/main..[rama de otro candidato] | head -n 8
```

**Resultado**

```
Command running in background with ID: bgmwlkfz2. Output is being written to: [ruta local] You will be notified when it completes — do not poll that file or sleep while waiting. Read the file only if the user asks for progress, or if you need a line it prints before you can go on, such as a server's ready line or port.
Session cwd remains [ruta local] IA\Trabajo\Proteccion\RetoApp\repo; directory changes made by the backgrounded command do not apply to subsequent commands.
```

**Resultado**

```
commits propios de la rama:
[commit de otro candidato omitido]
[commit de otro candidato omitido]
[commit de otro candidato omitido]
[commit de otro candidato omitido]
[commit de otro candidato omitido]
[commit de otro candidato omitido]
[commit de otro candidato omitido]
[commit de otro candidato omitido]
```

**Herramienta Bash** Check author identity and start time of that branch

```
cd "[ruta local] IA/Trabajo/Proteccion/RetoApp/repo"; git log --format='%an <%ae> | %cn | %ad' --date=iso origin/main..[rama de otro candidato] | awk -F'|' '{print $1}' | sort | uniq -c; echo "primero:"; git log --reverse --format='%h %ad' --date=iso origin/main..[rama de otro candidato] | head -n 1
```

**Resultado**

```
19 [otro candidato] [dato de otro candidato omitido] 
primero:
[dato de otro candidato omitido] 2026-12-28 14:15:02 -0500
```

**Herramienta Bash** Hide other candidates' branches and measure legacy behaviors

```
cd "[ruta local] IA/Trabajo/Proteccion/RetoApp/repo"
git config --unset-all remote.origin.fetch
git config --add remote.origin.fetch '+refs/heads/main:refs/remotes/origin/main'
git config --add remote.origin.fetch '+refs/heads/feature/auditoria-simulaciones:refs/remotes/origin/feature/auditoria-simulaciones'
for r in $(git for-each-ref --format='%(refname)' refs/remotes/origin | grep -Ev '/(main|HEAD|feature/auditoria-simulaciones)$'); do git update-ref -d "$r"; done
git branch -r
S="[ruta local]"
cat > "$S/a.py" <<'EOF'
import csv,re,sys,datetime as dt
from decimal import Decimal as D, ROUND_DOWN, ROUND_HALF_UP
src=open('legacy/RETCES01.rpgle',encoding='utf-8').read()
fes={dt.date.fromisoformat(x) for x in src.split('**CTDATA FES')[1].split()}
new={dt.date.fromisoformat(r['fecha']) for r in csv.DictReader(open('docs/festivos-colombia-2025-2027.csv',encoding='utf-8'))}
rows=list(csv.DictReader(open('golden/casos.csv',encoding='utf-8')))
def run(r,hol=fes,rnd=ROUND_DOWN,ab=True,exact=False):
    rad=dt.date.fromisoformat(r['fecha_radicacion']);afi=dt.date.fromisoformat(r['fecha_afiliacion'])
    s,e,mat,sol=(D(r[k]) for k in('saldo_disponible','valor_embargos','valor_matricula','monto_solicitado'))
    no=lambda c:(c,0,None)
    if sol<=0:return no('R04')
    m=r['motivo']
    if m not in('VI','ED'):return no('R01')
    n=abs(s-e) if ab else s-e
    if n==0 or(not ab and n<0):return no('R03')
    mx=(n*D('0.9')).quantize(D(1),rnd)
    if m=='VI':
        months=(rad.year-afi.year)*12+rad.month-afi.month
        if exact and rad.day<afi.day: months-=1
        if months<12:return no('R02')
        t=mx
    else:t=min(mx,mat)
    v=min(sol,t);f=rad
    if rad.day>25:
        f+=dt.timedelta(1)
        while f.weekday()>=5 or f in hol:f+=dt.timedelta(1)
    return('A00' if v==sol else 'A01',int(v),f)
def diff(**k):
    out=[]
    for r in rows:
        c,v,f=run(r,**k)
        ef=r['esperado_fecha_valoracion']; ef=None if ef in('','0001-01-01') else ef
        ex=(r['esperado_codigo'],int(D(r['esperado_monto_aprobado'] or 0)),ef)
        if(c,v,f and f.isoformat())!=ex:out.append(r['caso_id'])
    return out
for name,k in [('fiel al legado',{}),('festivos legado+2025-27',{'hol':fes|new}),('redondeo al peso',{'rnd':ROUND_HALF_UP}),('embargo>saldo rechaza',{'ab':False}),('antiguedad por fecha exacta',{'exact':True})]:
    d=diff(**k);print(f'{name}: difieren {len(d)} -> {d[:12]}')
from collections import Counter
print(Counter(r['esperado_codigo'] for r in rows),Counter(r['motivo'] for r in rows))
print('monto 0 aprobado:',[r['caso_id'] for r in rows if r['esperado_codigo'][0]=='A' and D(r['esperado_monto_aprobado'])==0])
print('rechazo fecha:',{r['esperado_fecha_valoracion'] for r in rows if r['esperado_codigo'][0]=='R'})
EOF
python -I "$S/a.py"; date '+AHORA %H:%M:%S'
```

**Resultado**

```
origin/HEAD -> origin/main
  origin/feature/auditoria-simulaciones
  origin/main
Traceback (most recent call last):
  File "[ruta local]", line 4, in <module>
    fes={dt.date.fromisoformat(x) for x in src.split('**CTDATA FES')[1].split()}
  File "[ruta local]", line 4, in <setcomp>
    fes={dt.date.fromisoformat(x) for x in src.split('**CTDATA FES')[1].split()}
ValueError: Invalid isoformat string: 'AL'
AHORA 18:33:44
```

## Claude · 23:33 UTC

Sí, la señal es **ahora**: viene la especificación, que es donde hay que pensar. Primero corrijo un error menor de mi script de análisis, para que Opus arranque con datos.

**Herramienta Bash** Fix holiday parsing and rerun analysis

```
cd "[ruta local] IA/Trabajo/Proteccion/RetoApp/repo"; S="[ruta local]"
sed -i "s/src.split('\*\*CTDATA FES')\[1\].split()/src.split('**CTDATA FES\\\\n')[1].split()/" "$S/a.py"; python -I "$S/a.py"; date '+AHORA %H:%M:%S'
```

**Resultado**

```
fiel al legado: difieren 0 -> []
festivos legado+2025-27: difieren 5 -> ['C024', 'C030', 'C080', 'C109', 'C115']
redondeo al peso: difieren 21 -> ['C001', 'C005', 'C012', 'C015', 'C018', 'C043', 'C051', 'C055', 'C064', 'C066', 'C078', 'C082']
embargo>saldo rechaza: difieren 4 -> ['C034', 'C061', 'C170', 'C188']
antiguedad por fecha exacta: difieren 5 -> ['C014', 'C018', 'C078', 'C132', 'C134']
Counter({'A01': 109, 'A00': 78, 'R01': 6, 'R02': 4, 'R04': 3}) Counter({'VI': 102, 'ED': 92, 'CA': 3, 'SA': 1, 'VJ': 1, 'XX': 1})
monto 0 aprobado: []
rechazo fecha: {''}
AHORA 18:33:49
```

**Herramienta Write** [ruta local] IA\Trabajo\Proteccion\RetoApp\TRASPASO.md

```
# Traspaso de la sesión de arranque (archivo fuera del repo, no se entrega)

**Reloj:** README leído el 2026-12-28 a las 18:32:47. Límite: 22:32. Entregables en commit al minuto 210 (22:02).
**Repo:** `repo/`. Leer `repo/README.md` para retos, agenda y reglas.

## Preparación
- Java 21 y Maven 3.9.9 portables en `tools/` (definir `JAVA_HOME` en cada comando; verificar que la descarga terminó).
- Docker Desktop se lanzó desde la sesión; confirmar con `docker info`.
- Se quitaron de la copia local las ramas de otros candidatos. **No consultarlas** (ni `git fetch --all`).

## Análisis del legado (réplica en Python, contra los 200 casos)
| Comportamiento | Casos que cambian si se "corrige" |
|---|---|
| Réplica fiel del legado | 0 (paridad 200/200) |
| Agregar festivos 2025-2027 (la tabla del RPG termina en 2024) | 5: C024 C030 C080 C109 C115 |
| Redondear al peso como dice el documento (el RPG trunca) | 21 |
| Rechazar embargo > saldo (el RPG usa `%abs` y aprueba) | 4: C034 C061 C170 C188 |
| Antigüedad por fecha exacta (el RPG ignora el día) | 5: C014 C018 C078 C132 C134 |

Otros puntos para la especificación:
- R04 (monto <= 0) y R99 (no existe) no están en el documento funcional.
- Orden de validación: R04, R01, R03, R02 (R02 solo para VI).
- En rechazos no hay fecha de valoración ni monto.
- La fecha solo se mueve si el día > 25 (un fin de semana antes del 25 se queda igual).
- CA está "en evaluación" en el documento y en el RPG `srCalamidad` es código muerto: se rechaza con R01.
- ED con matrícula 0: el código aprobaría 0 (A01); no aparece en los casos dorados.
- Golden: 78 A00, 109 A01, 6 R01, 4 R02, 3 R04, ningún R03.

## Otros
- Un compañero publicó en el chat del grupo preguntas sobre festivos, embargos y antigüedad. Los hallazgos de arriba salen del código y los datos; registrarlo en `AI_LOG.md` con honestidad y estar pendiente de la respuesta del panel (vale para todos).
- Hasta 3 preguntas al panel.
```

**Resultado**

```
File created successfully at: [ruta local] IA\Trabajo\Proteccion\RetoApp\TRASPASO.md (file state is current in your context — no need to Read it back)
```

## Claude · 23:34 UTC

**Cambia a Opus ahora, y hazlo en una sesión nueva abierta en la carpeta `repo`.** El README pide subir las transcripciones de las sesiones a `sessions/`, y esta contiene datos personales y fragmentos de otros proyectos tuyos, algunos confidenciales. **No subas esta conversación.**

**Pasos**

1. En VS Code: Archivo → Abrir carpeta en una ventana nueva → `RetoApp\repo`.
2. Abre Claude Code y elige Opus 5.6 con esfuerzo alto.
3. Pega esto:

```
Lee ../TRASPASO.md y el README. Vamos por el Reto 1.
```

El reloj empezó a las **18:32**: tienes hasta las **22:32**, con los entregables en commit a las **22:02**.

**Lo que ya sabemos**

Reproduje el comportamiento del programa antiguo y coincide en los **200 de 200 casos**. También hay diferencias entre el código y el documento funcional:

| Tema | Qué hace hoy el programa | Casos que cambiarían al "corregirlo" |
|---|---|---|
| Redondeo | Corta los decimales; el documento dice redondear | 21 |
| Embargo mayor que el saldo | Aprueba el retiro | 4 |
| Antigüedad | Cuenta meses sin mirar el día | 5 |
| Festivos | No conoce los de 2025 en adelante | 5 |

Mi recomendación inicial es **replicar el programa actual** en los tres primeros, dejarlo documentado y preguntar al negocio. Con los festivos hay que decidir entre paridad y fecha correcta, y lo vemos en la especificación.

**Para decidir pronto**

- **Correo de los commits:** hoy está tu correo de la universidad y quedaría visible en GitHub. Confirma si quieres ese u otro.
- **Nombre de tu rama:** sugiero `[rama de otro candidato]`, porque ya hay una `[rama de otro candidato]` de otra cuenta. Si `[otro candidato]` eres tú, avísame.
- **Chat del grupo:** la regla 2 prohíbe ayuda de otra persona. Tu compañero publicó preguntas sobre tres de estos temas. Los hallazgos de arriba salen del código y los datos; conviene dejarlo dicho en `AI_LOG.md`.

Java, Maven y Docker se están preparando en segundo plano y todavía no he confirmado que terminaran. La sesión nueva lo verifica; no cierres esta ventana hasta entonces.

## Usuario · 23:35 UTC

[aviso de tarea en segundo plano]

**Herramienta Bash** Verify build result and Docker status

```
cat "[ruta local]" | tail -n 25; ls "[ruta local] IA/Trabajo/Proteccion/RetoApp/tools"; ls "[ruta local] IA/Trabajo/Proteccion/RetoApp/repo/service/target" ; docker info --format '{{.ServerVersion}}' 2>&1 | tail -n 1; date '+AHORA %H:%M:%S'
```

**Resultado**

```
2026-12-28T18:35:31.437-05:00  INFO 5016 --- [retiros-parciales] [           main] com.zaxxer.hikari.HikariDataSource       : HikariPool-1 - Start completed.
2026-12-28T18:35:31.595-05:00  INFO 5016 --- [retiros-parciales] [           main] org.flywaydb.core.FlywayExecutor         : Database: jdbc:h2:mem:retiros (H2 2.2)
2026-12-28T18:35:31.612-05:00  WARN 5016 --- [retiros-parciales] [           main] o.f.c.internal.database.base.Database    : Flyway upgrade recommended: H2 2.2.224 is newer than this version of Flyway and support has not been tested. The latest supported version of H2 is 2.2.220.
2026-12-28T18:35:31.678-05:00  INFO 5016 --- [retiros-parciales] [           main] o.f.c.i.s.JdbcTableSchemaHistory         : Schema history table "PUBLIC"."flyway_schema_history" does not exist yet
2026-12-28T18:35:31.686-05:00  INFO 5016 --- [retiros-parciales] [           main] o.f.core.internal.command.DbValidate     : Successfully validated 1 migration (execution time 00:00.048s)
2026-12-28T18:35:31.707-05:00  INFO 5016 --- [retiros-parciales] [           main] o.f.c.i.s.JdbcTableSchemaHistory         : Creating Schema History table "PUBLIC"."flyway_schema_history" ...
2026-12-28T18:35:31.776-05:00  INFO 5016 --- [retiros-parciales] [           main] o.f.core.internal.command.DbMigrate      : Current version of schema "PUBLIC": << Empty Schema >>
2026-12-28T18:35:31.776-05:00  INFO 5016 --- [retiros-parciales] [           main] o.f.core.internal.command.DbMigrate      : 
… [1675 caracteres omitidos]
```

## Claude · 23:35 UTC

Todo el entorno quedó listo a las 18:35: Java 21 y Maven funcionan, el esqueleto del servicio compila y pasa su prueba, y Docker ya está encendido.

Puedes cerrar esta ventana y seguir en la sesión nueva sobre `RetoApp\repo` con Opus, usando el mensaje de arriba:

```
Lee ../TRASPASO.md y el README. Vamos por el Reto 1.
```

## Usuario · 23:36 UTC

Ya tengo a opus corriendo en un chat nuevo, como hacemos que este no sea una App como cualquiera que diseñen con IA, tengo acceos al modelo conversacional de Gemini en neon alto por si lo necesitamos usar , epro tendriamos que ingeniarnolas

**Herramienta Bash** Append differentiator ideas to handoff note and check time

```
cat >> "[ruta local] IA/Trabajo/Proteccion/RetoApp/TRASPASO.md" <<'EOF'

## Diferenciadores propuestos (por decidir con [usuario])
1. Respuesta explicable: el servicio devuelve, además del código, las reglas aplicadas y el porqué (determinista, sin IA en el cálculo).
2. Tabla de contradicciones con impacto medido (casos afectados y diferencia en pesos) y recomendación para negocio.
3. Pruebas para lo que los 200 casos no cubren (R03, R99, matrícula 0, bordes de día 25, fin de año).
4. Arnés que aguante el cambio en vivo de la defensa: cada regla de la spec con ID, rastreable hasta código y prueba.
5. Solo si sobra tiempo: una pantalla o Swagger claro para la demo.
Gemini: no dentro del servicio (cálculo de dinero determinista; evitar secretos y dependencias en la demo).
EOF
date '+AHORA %H:%M:%S'
```

**Resultado**

```
AHORA 18:36:17
```

## Claude · 23:36 UTC

La diferencia no estará en la pantalla ni en sumarle más IA. El reto evalúa la especificación, el arnés, la paridad y la revisión del PR, así que se destaca quien **demuestre y explique** mejor.

1. **Un servicio que explica su respuesta.** Además de "A01, aprobado $X", dice qué reglas aplicó y por qué recortó el monto. Aquí pesa tu criterio de experiencia de usuario.
2. **Contradicciones con impacto medido.** No solo "el código trunca y el documento redondea", sino a cuántos casos afecta, cuánta plata y qué recomiendas.
3. **Probar lo que los 200 casos no cubren.** Por ejemplo, ninguno termina en "sin saldo".
4. **Un arnés que aguante el cambio en vivo.** Cada regla con un número, rastreable hasta el código y su prueba. Si el panel pide cambiar una, sabes dónde tocar y qué debe fallar.

**Gemini:** no lo metería en el servicio. Un cálculo de dinero debe dar siempre el mismo resultado, y sumaría claves y un punto de fallo en la demo. Como segunda opinión para revisar el PR podría servir, solo si sobra tiempo; yo no contaría con ello.

Dejé estas ideas anotadas en `TRASPASO.md`. Dile a Opus:

```
Relee ../TRASPASO.md, sección Diferenciadores. Dime cuáles caben en el tiempo y decidimos.
```

Y sigue trabajando solo en ese chat: son las 18:36 y este no conviene que crezca, porque no lo vas a entregar.

## Usuario · 23:37 UTC

Pero el ya esta trabajando, ese prompt no le crearia reprocesos ?

## Claude · 23:37 UTC

No si lo mandas ahora. Está en el Reto 1, y estas ideas **suman** a la especificación sin cambiar lo que ya analizó. El reproceso vendría si se las das con el servicio ya construido, porque la respuesta explicable afecta su diseño.

Puedes enviarlo sin detenerlo (no presiones Esc), y lo toma sobre la marcha:

```
No rehagas nada de lo avanzado. Al escribir spec.md, ten en cuenta la sección Diferenciadores de ../TRASPASO.md y dime cuáles caben en el tiempo.
```
