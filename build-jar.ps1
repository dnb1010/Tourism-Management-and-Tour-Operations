$ErrorActionPreference = 'Stop'

$projectRoot = $PSScriptRoot
$originalLocation = Get-Location
Set-Location -LiteralPath $projectRoot

try {
    $buildDir = Join-Path $projectRoot 'bin'
    $gsonJar = Join-Path $projectRoot 'lib/gson-2.10.1.jar'
    $manifestPath = Join-Path $projectRoot 'MANIFEST.MF'
    $outputJar = Join-Path $projectRoot 'TourSystem.jar'

    if (-not (Test-Path -LiteralPath $gsonJar)) {
        throw "Required dependency was not found: $gsonJar"
    }

    New-Item -ItemType Directory -Path $buildDir -Force | Out-Null
    $sourceFiles = Get-ChildItem -Path (Join-Path $projectRoot 'src') -Recurse -Filter '*.java' |
        ForEach-Object { $_.FullName }

    & javac --add-modules jdk.httpserver -encoding UTF-8 -cp $gsonJar -d $buildDir @sourceFiles
    if ($LASTEXITCODE -ne 0) {
        throw 'Java compilation failed.'
    }

    @(
        'Manifest-Version: 1.0'
        'Main-Class: App'
        'Class-Path: lib/gson-2.10.1.jar'
    ) | Set-Content -LiteralPath $manifestPath -Encoding ascii

    & java -m jdk.jartool/sun.tools.jar.Main --create --file $outputJar --manifest $manifestPath -C $buildDir .
    if ($LASTEXITCODE -ne 0) {
        throw 'JAR packaging failed.'
    }

    Write-Host "Created executable JAR: $outputJar"
}
finally {
    Set-Location -LiteralPath $originalLocation
}
