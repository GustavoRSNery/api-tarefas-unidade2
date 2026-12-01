<#
.SYNOPSIS
  Esteira de testes local (Windows PowerShell). Roda com ou sem Postman.

.DESCRIPTION
  .\scripts\testes.ps1                JUnit + colecao Postman (Postman CLI se houver, senao newman)
  .\scripts\testes.ps1 -SoJUnit       apenas os testes JUnit
  .\scripts\testes.ps1 -SoPostman     apenas a colecao (sobe a API sozinho)
  .\scripts\testes.ps1 -Newman        forca o newman mesmo com o Postman CLI instalado

  Login no Postman: quando o Postman CLI esta instalado e ainda nao ha sessao, o script
  chama `postman login` e VOCE digita a credencial no proprio CLI. O script nao le,
  nao recebe por parametro e nao grava nenhuma credencial.
#>
param(
    [switch]$SoJUnit,
    [switch]$SoPostman,
    [switch]$Newman,
    [int]$Porta = 18080
)

$ErrorActionPreference = 'Stop'
$raiz = Split-Path -Parent $PSScriptRoot
Set-Location $raiz

$colecao = 'docs\api-tarefas.postman_collection.json'
$relatorios = 'target\postman'
$newmanVersao = '6.2.1'

function Tem($cmd) { [bool](Get-Command $cmd -ErrorAction SilentlyContinue) }
function Executar([string]$exe, [string[]]$argumentos) {
    & $exe @argumentos
    if ($LASTEXITCODE -ne 0) { throw "Falhou: $exe $($argumentos -join ' ') (codigo $LASTEXITCODE)" }
}

# ---------- 1) JUnit ----------
if (-not $SoPostman) {
    Write-Host '==> Testes JUnit (mvnw verify)' -ForegroundColor Cyan
    Executar '.\mvnw.cmd' @('-B', 'verify')
}
if ($SoJUnit) { Write-Host '==> Concluido (somente JUnit)' -ForegroundColor Green; exit 0 }

# ---------- 2) Deteccao do ferramental ----------
$appCaminhos = @("$env:LOCALAPPDATA\Postman\Postman.exe", "$env:ProgramFiles\Postman\Postman.exe")
$app = $appCaminhos | Where-Object { Test-Path $_ } | Select-Object -First 1
Write-Host ("==> Postman app: " + $(if ($app) { $app } else { 'nao encontrado' }))

$executor = $null
if (-not $Newman -and (Tem 'postman')) {
    $executor = 'postman-cli'
    Write-Host "==> Postman CLI: $(postman --version)"
} elseif (Tem 'npx') {
    $executor = 'newman'
    Write-Host "==> Postman CLI ausente (ou -Newman): usando newman@$newmanVersao via npx"
} else {
    Write-Host '==> Nem Postman CLI nem Node/npx encontrados: colecao Postman PULADA (JUnit ja cobre a API).' -ForegroundColor Yellow
    exit 0
}

# ---------- 3) Sobe a API ----------
$jar = Get-ChildItem 'target\api-tarefas-*.jar' -ErrorAction SilentlyContinue | Select-Object -First 1
if (-not $jar) {
    Write-Host '==> Empacotando a API' -ForegroundColor Cyan
    Executar '.\mvnw.cmd' @('-B', '-q', '-DskipTests', 'package')
    $jar = Get-ChildItem 'target\api-tarefas-*.jar' | Select-Object -First 1
}
New-Item -ItemType Directory -Force $relatorios | Out-Null
Write-Host "==> Subindo a API na porta $Porta" -ForegroundColor Cyan
$api = Start-Process java -ArgumentList @('-jar', $jar.FullName, "--server.port=$Porta") -PassThru -WindowStyle Hidden `
    -RedirectStandardOutput "$relatorios\api.log" -RedirectStandardError "$relatorios\api-erro.log"

$base = "http://127.0.0.1:$Porta"
try {
    $pronta = $false
    for ($i = 0; $i -lt 60 -and -not $pronta; $i++) {
        if ($api.HasExited) { Get-Content "$relatorios\api.log"; throw 'A API nao subiu.' }
        try { Invoke-WebRequest "$base/api/tarefas" -UseBasicParsing -TimeoutSec 2 | Out-Null; $pronta = $true }
        catch { Start-Sleep -Seconds 1 }
    }
    if (-not $pronta) { throw 'Timeout esperando a API' }

    # ---------- 4) Executa a colecao ----------
    $comum = @($colecao, '--env-var', "baseUrl=$base", '--reporters', 'cli,junit',
               '--reporter-junit-export', "$relatorios\junit.xml")
    if ($executor -eq 'postman-cli') {
        & postman collection run @comum
        if ($LASTEXITCODE -ne 0) {
            Write-Host '==> Falhou com o Postman CLI. Se for falta de login, faca agora (credencial digitada por voce):' -ForegroundColor Yellow
            & postman login
            Executar 'postman' (@('collection', 'run') + $comum)
        }
    } else {
        Executar 'npx' (@('--yes', "newman@$newmanVersao", 'run') + $comum)
    }
    Write-Host "==> Esteira concluida com sucesso. Relatorios em $relatorios\" -ForegroundColor Green
}
finally {
    if (-not $api.HasExited) { Stop-Process -Id $api.Id -Force }
}
