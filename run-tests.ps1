$ErrorActionPreference = 'Stop'

$projectRoot = $PSScriptRoot
$buildDir = Join-Path ([IO.Path]::GetTempPath()) ('tour-system-tests-' + [guid]::NewGuid().ToString('N'))

try {
    New-Item -ItemType Directory -Path $buildDir | Out-Null
    $sourceFiles = @(
        Get-ChildItem -Path (Join-Path $projectRoot 'src') -Recurse -Filter '*.java' |
            ForEach-Object { $_.FullName }
        Get-ChildItem -Path (Join-Path $projectRoot 'tests') -Recurse -Filter '*.java' |
            ForEach-Object { $_.FullName }
    )

    & javac -encoding UTF-8 -d $buildDir @sourceFiles
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }

    & java -ea -cp $buildDir TourSystemTests
    exit $LASTEXITCODE
}
finally {
    if (Test-Path -LiteralPath $buildDir) {
        Remove-Item -LiteralPath $buildDir -Recurse -Force
    }
}
