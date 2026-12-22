#requires -Version 7
# Envía los 200 casos dorados por HTTP, consulta cada simulación y deja lo obtenido en un CSV para CompararCsv.java.
param([string]$Servidor = 'http://localhost:8080')
$raiz = Split-Path $PSScriptRoot
$salida = Join-Path $raiz 'service/target/paridad/obtenidos-http.csv'
$url = "$Servidor/api/v1/retiros-parciales/simulaciones"
$casos = Import-Csv (Join-Path $raiz 'golden/casos.csv')
$consultasIguales = 0

$obtenidos = foreach ($caso in $casos) {
    # Los montos van como texto del CSV, sin convertirlos, para no perder decimales.
    $cuerpo = '{{"fechaRadicacion":"{0}","motivo":"{1}","fechaAfiliacion":"{2}","saldoDisponible":{3},"valorEmbargos":{4},"valorMatricula":{5},"montoSolicitado":{6}}}' -f `
        $caso.fecha_radicacion, $caso.motivo, $caso.fecha_afiliacion, $caso.saldo_disponible, $caso.valor_embargos, $caso.valor_matricula, $caso.monto_solicitado
    $creada = Invoke-WebRequest $url -Method Post -ContentType 'application/json' -Body $cuerpo
    $r = $creada.Content | ConvertFrom-Json -DateKind String
    if ((Invoke-WebRequest "$url/$($r.id)").Content -ceq $creada.Content) { $consultasIguales++ }
    '{0},{1},{2},{3}' -f $caso.caso_id, $r.codigoResultado, $r.montoAprobado, $r.fechaValoracion
}

New-Item -ItemType Directory -Force (Split-Path $salida) | Out-Null
@('caso_id,codigo,monto_aprobado,fecha_valoracion') + $obtenidos | Set-Content $salida
"Casos enviados: $($casos.Count). El GET devuelve lo mismo que el POST en $consultasIguales."
