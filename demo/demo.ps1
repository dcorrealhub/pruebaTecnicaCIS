<#
Demostración de la API de simulaciones. Requiere el servicio en ejecución (ver demo/README.md).
Toma las contraseñas de .env y nunca las muestra.
#>
param([string]$Url = 'http://localhost:8080')

$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
Add-Type -AssemblyName System.Net.Http

$archivo = Join-Path $PSScriptRoot '..\.env'
if (-not (Test-Path $archivo)) { throw 'Falta .env: cópialo de .env.example y define las contraseñas.' }
$claves = @{}
foreach ($linea in Get-Content $archivo -Encoding UTF8) {
    if ($linea -match '^DEMO_(\w+)_PASSWORD=(.+)$') { $claves[$Matches[1].ToLower()] = $Matches[2].Trim() }
}

$ruta = "$Url/api/v1/retiros-parciales/simulaciones"
$cliente = New-Object System.Net.Http.HttpClient
$script:fallos = 0

function Invoke-Paso([string]$Titulo, [string]$Usuario, [string]$Cuerpo, [string]$Id, [int]$Estado, [string]$Contiene, [string]$NoContiene) {
    if ($Cuerpo) {
        $peticion = New-Object System.Net.Http.HttpRequestMessage([System.Net.Http.HttpMethod]::Post, $ruta)
        $peticion.Content = New-Object System.Net.Http.StringContent($Cuerpo, [Text.Encoding]::UTF8, 'application/json')
    } else {
        $peticion = New-Object System.Net.Http.HttpRequestMessage([System.Net.Http.HttpMethod]::Get, "$ruta/$Id")
    }
    if ($Usuario) {
        $par = [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("${Usuario}:$($claves[$Usuario])"))
        $peticion.Headers.Authorization = New-Object System.Net.Http.Headers.AuthenticationHeaderValue('Basic', $par)
    }
    $respuesta = $cliente.SendAsync($peticion).GetAwaiter().GetResult()
    $texto = $respuesta.Content.ReadAsStringAsync().GetAwaiter().GetResult()
    $codigo = [int]$respuesta.StatusCode
    $bien = ($codigo -eq $Estado) -and $texto.Contains($Contiene) -and (-not $NoContiene -or -not $texto.Contains($NoContiene))
    if (-not $bien) { $script:fallos++ }

    $quien = if ($Usuario) { $Usuario } else { 'sin credenciales' }
    Write-Host ''
    Write-Host $Titulo -ForegroundColor Cyan
    if ($Cuerpo) { Write-Host "  $quien envía: $Cuerpo" } else { Write-Host "  $quien consulta la simulación" }
    Write-Host "  HTTP $codigo $texto"
    if ($bien) { Write-Host '  OK' -ForegroundColor Green } else { Write-Host "  FALLA: se esperaba HTTP $Estado con $Contiene" -ForegroundColor Red }
    if ($codigo -eq 201) { return ($texto | ConvertFrom-Json).id }
}

function New-Solicitud([string]$Fecha, [string]$Motivo, [string]$Afiliacion, [string]$Saldo, [string]$Embargos, [string]$Matricula, [string]$Monto) {
    return "{`"fechaRadicacion`":`"$Fecha`",`"motivo`":`"$Motivo`",`"fechaAfiliacion`":`"$Afiliacion`",`"saldoDisponible`":$Saldo,`"valorEmbargos`":$Embargos,`"valorMatricula`":$Matricula,`"montoSolicitado`":$Monto}"
}

$total = New-Solicitud '2025-02-08' 'VI' '2006-11-12' '22212395.12' '8591500.05' '0' '1300000'

Write-Host '== Reglas del legado ==' -ForegroundColor Yellow
$id = Invoke-Paso '1. Vivienda, aprobación total (C003)' 'afiliado' $total '' 201 '"A00"'
$null = Invoke-Paso '2. Educación, limitada por la matrícula (C008)' 'afiliado' (New-Solicitud '2026-11-03' 'ED' '2022-03-30' '59843397.63' '8510159.37' '6630000' '24450000') '' 201 '"montoAprobado":6630000'
$null = Invoke-Paso '3. El máximo se trunca, no se redondea: mejora M3 (C001)' 'afiliado' (New-Solicitud '2025-09-24' 'VI' '2009-03-28' '150847591.79' '41071678.71' '0' '107668404') '' 201 '"montoAprobado":98798321'
$null = Invoke-Paso '4. Embargos mayores que el saldo, se aprueba como en el legado: mejora M1 (C034)' 'afiliado' (New-Solicitud '2025-08-08' 'VI' '2022-09-02' '129823063.35' '214520042.24' '0' '2612000') '' 201 '"A00"'
$null = Invoke-Paso '5. Valoración en un festivo que el legado no conoce: mejora M2 (C024)' 'afiliado' (New-Solicitud '2026-04-30' 'ED' '2020-11-07' '123024534.00' '0' '7755000' '121672641') '' 201 '"fechaValoracion":"2026-05-01"'
$null = Invoke-Paso '6. Calamidad no está activa' 'afiliado' ($total.Replace('"VI"', '"CA"')) '' 201 '"R01"'

Write-Host ''
Write-Host '== Perfiles de acceso ==' -ForegroundColor Yellow
$null = Invoke-Paso '7. El afiliado ve su simulación' 'afiliado' '' $id 200 '"saldoDisponible"'
$null = Invoke-Paso '8. Otro afiliado no puede saber que existe' 'afiliado2' '' $id 404 '"R99"'
$null = Invoke-Paso '9. El asesor ve simulaciones ajenas' 'asesor' '' $id 200 '"saldoDisponible"'
$null = Invoke-Paso '10. El auditor ve el motivo, pero ningún importe' 'auditor' '' $id 200 '"motivo":"VI"' 'saldoDisponible'
$null = Invoke-Paso '11. El auditor no puede simular' 'auditor' $total '' 403 'perfil'
$null = Invoke-Paso '12. Sin credenciales' '' $total '' 401 'credenciales'

Write-Host ''
Write-Host '== Validación ==' -ForegroundColor Yellow
$null = Invoke-Paso '13. Una fecha con hora se rechaza' 'afiliado' ($total.Replace('2025-02-08', '2025-02-08T23:59:59Z')) '' 400 'AAAA-MM-DD'
$null = Invoke-Paso '14. Un importe con más decimales de los permitidos' 'afiliado' ($total.Replace('1300000', '1.5')) '' 400 '"montoSolicitado"'

Write-Host ''
if ($script:fallos -eq 0) { Write-Host 'Demostración completa: 14 de 14 pasos correctos.' -ForegroundColor Green; exit 0 }
Write-Host "Demostración con $($script:fallos) pasos fallidos." -ForegroundColor Red
exit 1
