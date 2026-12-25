param(
    [string]$WebHost = '127.0.0.1',
    [int]$WebPort = 8080,
    [switch]$SecureCookies,
    [string]$ServerUrl = $env:TOURFLOW_SERVER_URL
)

$ErrorActionPreference = 'Stop'

# A client opens the central site. It must never start its own file store on connection failure.
if ($ServerUrl) {
    $address = [uri]$ServerUrl
    if (-not $address.IsAbsoluteUri -or $address.Scheme -ne 'https' -or $address.UserInfo) {
        throw 'ServerUrl must be an absolute HTTPS URL without embedded credentials.'
    }
    Start-Process -FilePath $address.AbsoluteUri
    return
}

# Only reuse the JVM launched for this project. A successful /health response
# alone could belong to another checkout or application.
function Find-TourFlowServer {
    param([string]$Classpath)

    $javaProcesses = Get-CimInstance Win32_Process -Filter "Name='java.exe' OR Name='javaw.exe'" -ErrorAction SilentlyContinue
    foreach ($process in $javaProcesses) {
        $cmd = ([string]$process.CommandLine).Replace('/', '\')
        if ($cmd.IndexOf($Classpath, [StringComparison]::OrdinalIgnoreCase) -lt 0 -or
            $cmd -notmatch '\sApp\s+--web(?:\s|$)' -or
            $cmd -notmatch '-Dtour\.web\.host=(127\.0\.0\.1|localhost)(?:["\s]|$)' -or
            $cmd -notmatch '-Dtour\.web\.port=(\d+)(?:["\s]|$)') {
            continue
        }
        $port = [int]$Matches[1]
        # On Windows the java.exe shim and its child may have the same command line.
        $listener = Get-NetTCPConnection -LocalPort $port -State Listen -OwningProcess $process.ProcessId -ErrorAction SilentlyContinue |
            Where-Object { $_.LocalAddress -in '127.0.0.1','::1' } | Select-Object -First 1
        if (!$listener) { continue }

        $url = if ($listener.LocalAddress -eq '::1') { "http://[::1]:$port" } else { "http://127.0.0.1:$port" }
        try {
            $health = Invoke-RestMethod -Uri "$url/api/health" -TimeoutSec 3 -MaximumRedirection 0
            if ($health.status -ne 'ok') { throw 'health' }
        } catch {
            throw "TourFlow đang giữ cổng $port (PID $($process.ProcessId)) nhưng chưa phản hồi bình thường. Hãy kiểm tra máy chủ đang chạy."
        }
        return [pscustomobject]@{ Url = $url; Port = $port; ProcessId = $process.ProcessId }
    }
}

$projectRoot = $PSScriptRoot
$originalLocation = Get-Location
Set-Location -LiteralPath $projectRoot
try {
    $buildDir = Join-Path $projectRoot 'target/web-server'
    $gsonJar = Join-Path $projectRoot 'lib/gson-2.10.1.jar'
    $classpath = "$buildDir;$gsonJar"
    $running = Find-TourFlowServer -Classpath $classpath
    if ($running) {
        Write-Host "TourFlow đang chạy tại $($running.Url) (PID $($running.ProcessId))."
        if ($running.Port -ne $WebPort) {
            Write-Host "Không mở thêm cổng $WebPort. Muốn đổi cổng, hãy dừng máy chủ hiện tại trước."
        }
        return
    }

    $listeners = [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners()
    if ($listeners | Where-Object { $_.Port -eq $WebPort -and $_.Address.ToString() -in @($WebHost, '0.0.0.0', '::') }) {
        throw "Cổng $WebPort đang bận. Không xác minh được đây là TourFlow của thư mục này."
    }

    $sourceFiles = Get-ChildItem -Path (Join-Path $projectRoot 'src') -Recurse -Filter '*.java' |
        ForEach-Object { $_.FullName }

    if (-not (Test-Path -LiteralPath $gsonJar)) {
        throw "Required dependency was not found: $gsonJar"
    }

    New-Item -ItemType Directory -Path $buildDir -Force | Out-Null
    & javac --add-modules jdk.httpserver -encoding UTF-8 -cp $gsonJar -d $buildDir @sourceFiles
    if ($LASTEXITCODE -ne 0) {
        throw 'Java compilation failed.'
    }

    $javaArgs = @(
        '--add-modules', 'jdk.httpserver',
        '-Dfile.encoding=UTF-8',
        '-Dstdout.encoding=UTF-8',
        '-Dstderr.encoding=UTF-8',
        "-Dtour.web.host=$WebHost",
        "-Dtour.web.port=$WebPort"
    )
    if ($SecureCookies) { $javaArgs += '-Dtour.web.secureCookies=true' }
    $previousEncoding = [Console]::OutputEncoding
    try {
        [Console]::OutputEncoding = [Text.UTF8Encoding]::new($false)
        & java @javaArgs -cp $classpath App --web
    } finally {
        [Console]::OutputEncoding = $previousEncoding
    }
    if ($LASTEXITCODE -ne 0) {
        throw "TourFlow server stopped with exit code $LASTEXITCODE."
    }
}
finally {
    Set-Location -LiteralPath $originalLocation
}
