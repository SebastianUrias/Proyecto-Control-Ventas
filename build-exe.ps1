param(
    [string]$WixBinPath
)

$ErrorActionPreference = 'Stop'

$projectRoot = $PSScriptRoot
$maven = Get-Command mvn -ErrorAction SilentlyContinue
$jpackage = Get-Command jpackage -ErrorAction SilentlyContinue

if ($null -eq $maven) {
    throw 'No se encontró Maven. Instala Maven y vuelve a ejecutar este script.'
}
if ($null -eq $jpackage) {
    throw 'No se encontró jpackage. Instala un JDK 25 y asegúrate de que jpackage esté en PATH.'
}

if ([string]::IsNullOrWhiteSpace($WixBinPath)) {
    $wixCandidates = @()
    if (-not [string]::IsNullOrWhiteSpace($env:WIX)) {
        $wixCandidates += (Join-Path $env:WIX 'bin')
        $wixCandidates += $env:WIX
    }
    $wixCandidates += @(
        'C:\Program Files (x86)\WiX Toolset v3.11\bin',
        'C:\Program Files\WiX Toolset v3.11\bin'
    )
    $WixBinPath = $wixCandidates |
        Where-Object { (Test-Path (Join-Path $_ 'candle.exe')) -and (Test-Path (Join-Path $_ 'light.exe')) } |
        Select-Object -First 1
}

if ([string]::IsNullOrWhiteSpace($WixBinPath) -or
    -not (Test-Path (Join-Path $WixBinPath 'candle.exe')) -or
    -not (Test-Path (Join-Path $WixBinPath 'light.exe'))) {
    throw 'No se encontró WiX Toolset 3.11.2. Descarga wix311-binaries.zip desde https://github.com/wixtoolset/wix3/releases/tag/wix3112rtm, descomprímelo y vuelve a ejecutar con -WixBinPath <carpeta bin>.'
}

$stagingRoot = Join-Path $env:TEMP ('controlventas-build-' + [Guid]::NewGuid().ToString('N'))
$inputDirectory = Join-Path $stagingRoot 'input'
$outputDirectory = Join-Path $projectRoot 'dist'

try {
    New-Item -ItemType Directory -Path $stagingRoot -Force | Out-Null
    New-Item -ItemType Directory -Path $inputDirectory -Force | Out-Null
    New-Item -ItemType Directory -Path $outputDirectory -Force | Out-Null

    Copy-Item -LiteralPath (Join-Path $projectRoot 'pom.xml') -Destination $stagingRoot
    Copy-Item -LiteralPath (Join-Path $projectRoot 'src') -Destination $stagingRoot -Recurse

    $stagedPom = Join-Path $stagingRoot 'pom.xml'
    & $maven.Source -B -f $stagedPom package dependency:copy-dependencies `
        "-DoutputDirectory=$inputDirectory" '-DincludeScope=runtime'
    if ($LASTEXITCODE -ne 0) {
        throw "Maven terminó con código $LASTEXITCODE."
    }

    $appJar = Get-ChildItem -LiteralPath (Join-Path $stagingRoot 'target') -Filter 'controlventas-*.jar' |
        Where-Object { $_.Name -notmatch '-(sources|javadoc)\.jar$' } |
        Select-Object -First 1
    if ($null -eq $appJar) {
        throw 'Maven no generó el JAR principal de la aplicación.'
    }
    Copy-Item -LiteralPath $appJar.FullName -Destination $inputDirectory

    $env:PATH = "$WixBinPath;$env:PATH"
    & $jpackage.Source `
        --type exe `
        --dest $outputDirectory `
        --input $inputDirectory `
        --name ControlVentas `
        --main-jar $appJar.Name `
        --main-class com.controlventas.Main `
        --app-version 1.0.0 `
        --vendor 'Control de Ventas' `
        --description 'Aplicación de escritorio para registrar ventas y generar reportes' `
        --win-per-user-install `
        --win-shortcut `
        --win-menu `
        --win-menu-group 'Control de Ventas'
    if ($LASTEXITCODE -ne 0) {
        throw "jpackage terminó con código $LASTEXITCODE."
    }

    $installer = Join-Path $outputDirectory 'ControlVentas-1.0.0.exe'
    if (-not (Test-Path -LiteralPath $installer)) {
        throw "jpackage finalizó sin generar el instalador esperado en $outputDirectory."
    }

    Write-Output "Instalador listo: $installer"
}
finally {
    if (Test-Path -LiteralPath $stagingRoot) {
        Remove-Item -LiteralPath $stagingRoot -Recurse -Force
    }
}
