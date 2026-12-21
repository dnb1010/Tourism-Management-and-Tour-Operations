param(
    [string]$WebHost = '127.0.0.1',
    [int]$WebPort = 8080,
    [switch]$SecureCookies
)

$ErrorActionPreference = 'Stop'

$projectRoot = $PSScriptRoot
$originalLocation = Get-Location
Set-Location -LiteralPath $projectRoot
try {
    $buildDir = Join-Path $projectRoot 'bin'
    $sourceFiles = Get-ChildItem -Path (Join-Path $projectRoot 'src') -Recurse -Filter '*.java' |
        ForEach-Object { $_.FullName }
    $gsonJar = Join-Path $projectRoot 'lib/gson-2.10.1.jar'

    if (-not (Test-Path -LiteralPath $gsonJar)) {
        throw "Required dependency was not found: $gsonJar"
    }

    New-Item -ItemType Directory -Path $buildDir -Force | Out-Null
    & javac --add-modules jdk.httpserver -encoding UTF-8 -cp $gsonJar -d $buildDir @sourceFiles
    if ($LASTEXITCODE -ne 0) {
        throw 'Java compilation failed.'
    }

    $classpath = "$buildDir;$gsonJar"
    $javaArgs = @(
        '--add-modules', 'jdk.httpserver',
        '-Dfile.encoding=UTF-8',
        "-Dtour.web.host=$WebHost",
        "-Dtour.web.port=$WebPort"
    )
    if ($SecureCookies) { $javaArgs += '-Dtour.web.secureCookies=true' }
    & java @javaArgs -cp $classpath App --web
}
finally {
    Set-Location -LiteralPath $originalLocation
}
