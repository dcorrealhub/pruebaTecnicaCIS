#requires -Version 7
# Comprueba el POST y el GET contra el servicio en ejecución. Todos los datos son sintéticos.
param([string]$Servidor = 'http://localhost:8080')
[Console]::OutputEncoding = [Text.Encoding]::UTF8
$url = "$Servidor/api/v1/retiros-parciales/simulaciones"

function Invoke-Api($titulo, $parametros) {
    $r = Invoke-WebRequest @parametros -SkipHttpErrorCheck
    # Los errores llegan como application/problem+json, que PowerShell entrega en bytes.
    $texto = $r.Content -is [byte[]] ? [Text.Encoding]::UTF8.GetString($r.Content) : $r.Content
    Write-Host "`n# $titulo`n$($r.StatusCode) $texto"
    if ($r.StatusCode -eq 201) { ($texto | ConvertFrom-Json).id }
}

function Send-Simulacion($titulo, $cambios = @{}) {
    $datos = @{ fechaRadicacion = '2025-02-08'; motivo = 'VI'; fechaAfiliacion = '2006-11-12'; saldoDisponible = 22212395.12
        valorEmbargos = 8591500.05; valorMatricula = 0; montoSolicitado = 1300000 }
    foreach ($campo in $cambios.Keys) { $datos[$campo] = $cambios[$campo] }
    Invoke-Api "POST $titulo" @{ Uri = $url; Method = 'Post'; ContentType = 'application/json'; Body = ($datos | ConvertTo-Json) }
}

function Get-Simulacion($titulo, $id) { Invoke-Api "GET $titulo" @{ Uri = "$url/$id" } }

$id = Send-Simulacion 'aprobación total (AC-01)'
Get-Simulacion 'de la simulación anterior (AC-11)' $id
$null = Send-Simulacion 'aprobación parcial, 90 % truncado (AC-02)' @{ fechaRadicacion = '2025-10-09'; fechaAfiliacion = '2018-02-09'; saldoDisponible = 8805359.41; valorEmbargos = 3094261.94; montoSolicitado = 6852586 }
$null = Send-Simulacion 'embargo mayor que el saldo (AC-06)' @{ fechaRadicacion = '2025-08-08'; fechaAfiliacion = '2022-09-02'; saldoDisponible = 129823063.35; valorEmbargos = 214520042.24; montoSolicitado = 2612000 }
$null = Send-Simulacion 'radicada antes del festivo del 01/05/2026 (AC-08)' @{ fechaRadicacion = '2026-04-30' }
$null = Send-Simulacion 'antigüedad de 335 días en meses distintos (RN-07)' @{ fechaAfiliacion = '2025-01-31'; fechaRadicacion = '2026-01-01' }
$null = Send-Simulacion 'antigüedad de 364 días en el mismo año (RN-07)' @{ fechaAfiliacion = '2025-01-01'; fechaRadicacion = '2025-12-31' }
$null = Send-Simulacion 'motivo con caracteres de SQL (RN-03)' @{ motivo = "';" }
$null = Send-Simulacion 'saldo negativo (AC-14)' @{ saldoDisponible = -1 }
Get-Simulacion 'de una simulación inexistente (AC-12)' '00000000-0000-0000-0000-000000000000'
Get-Simulacion 'con un id mal formado (AC-13)' 'abc'
