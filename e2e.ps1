param(
    [string]$DbHost = $(if ($env:TEAMMATCH_DB_HOST) { $env:TEAMMATCH_DB_HOST } else { "localhost:5432" }),
    [string]$DbUser = $(if ($env:TEAMMATCH_DB_USER) { $env:TEAMMATCH_DB_USER } else { "teammatch" }),
    [string]$DbPassword = $(if ($env:TEAMMATCH_DB_PASSWORD) { $env:TEAMMATCH_DB_PASSWORD } else { "" }),
    [ValidateSet("all", "backend", "live")]
    [string]$Mode = "all"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Push-Location $root

try {
    if (-not $env:JAVA_HOME -or -not (Test-Path "$env:JAVA_HOME\bin\java.exe")) {
        $jdk25 = Get-ChildItem "C:\Program Files\Java" -Directory -Filter "jdk-25*" -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($jdk25) {
            $env:JAVA_HOME = $jdk25.FullName
        }
    }

    $env:TEAMMATCH_DB_USER = $DbUser
    $env:TEAMMATCH_DB_PASSWORD = $DbPassword

    if ($Mode -in @("all", "backend")) {
        Write-Host "=== [1/3] Backend unit + Postgres E2E tests (teammatch_test) ===" -ForegroundColor Cyan
        $env:TEAMMATCH_IT = "true"
        $env:TEAMMATCH_DB_URL = "jdbc:postgresql://$DbHost/teammatch_test"
        & .\mvnw.cmd test
        if ($LASTEXITCODE -ne 0) { throw "Backend E2E tests failed (exit code $LASTEXITCODE)." }
    }

    if ($Mode -in @("all", "live")) {
        Write-Host "=== [2/3] Frontend logic tests ===" -ForegroundColor Cyan
        & npm --prefix frontend test
        if ($LASTEXITCODE -ne 0) { throw "Frontend unit tests failed (exit code $LASTEXITCODE)." }

        Write-Host "=== [3/3] Building & starting backend (local-ui on :4183) for live E2E ===" -ForegroundColor Cyan
        & .\mvnw.cmd -DskipTests package
        if ($LASTEXITCODE -ne 0) { throw "Maven package failed (exit code $LASTEXITCODE)." }

        $jar = Get-ChildItem "target\IT3180-project-*.jar" | Where-Object { $_.Name -notlike "*.original" } | Select-Object -First 1
        if (-not $jar) { throw "Built jar not found in target/." }

        $env:TEAMMATCH_DB_URL = "jdbc:postgresql://$DbHost/teammatch_ui"
        $javaExe = if ($env:JAVA_HOME) { "$env:JAVA_HOME\bin\java.exe" } else { "java" }
        $logOut = Join-Path $root "target\e2e-server.out.log"
        $logErr = Join-Path $root "target\e2e-server.err.log"

        $server = Start-Process -FilePath $javaExe `
            -ArgumentList @("-jar", $jar.FullName, "--spring.profiles.active=local-ui", "--server.port=4183") `
            -PassThru -NoNewWindow -RedirectStandardOutput $logOut -RedirectStandardError $logErr

        try {
            $ready = $false
            for ($i = 0; $i -lt 45; $i++) {
                if ($server.HasExited) {
                    Write-Host "--- Server stdout ---" -ForegroundColor Yellow
                    if (Test-Path $logOut) { Get-Content $logOut -Tail 40 }
                    Write-Host "--- Server stderr ---" -ForegroundColor Red
                    if (Test-Path $logErr) { Get-Content $logErr -Tail 40 }
                    throw "Backend server exited prematurely with code $($server.ExitCode)."
                }
                try {
                    $res = Invoke-WebRequest -Uri "http://127.0.0.1:4183/api/local/accounts" -UseBasicParsing -TimeoutSec 2
                    if ($res.StatusCode -eq 200) { $ready = $true; break }
                } catch {
                    Start-Sleep -Seconds 1
                }
            }
            if (-not $ready) {
                throw "Timed out waiting for backend on http://127.0.0.1:4183 (check $logOut / $logErr)."
            }

            Write-Host "Running frontend/tests/live.mjs (UC01-UC07 live API E2E)..." -ForegroundColor Green
            & node frontend\tests\live.mjs
            if ($LASTEXITCODE -ne 0) { throw "live.mjs failed (exit code $LASTEXITCODE)." }

            Write-Host "Running frontend/tests/live.mjs --check..." -ForegroundColor Green
            & node frontend\tests\live.mjs --check
            if ($LASTEXITCODE -ne 0) { throw "live.mjs --check failed (exit code $LASTEXITCODE)." }
        } finally {
            if ($server -and -not $server.HasExited) {
                Stop-Process -Id $server.Id -Force -ErrorAction SilentlyContinue
            }
        }
    }

    Write-Host "`nALL E2E TESTS PASSED!" -ForegroundColor Green
} finally {
    Pop-Location
}
