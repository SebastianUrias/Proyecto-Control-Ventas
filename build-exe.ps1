param(
    [string]$WixBinPath,
    [string]$AppVersion,
    [switch]$SkipTests
)

$ErrorActionPreference = 'Stop'

# Debe coincidir con el UpgradeCode que jpackage generó para ControlVentas 1.0.0
# (UUIDv3 de "UpgradeCode/Control de Ventas/ControlVentas"), así el instalador
# actualiza en sitio cualquier instalación previa sin tocar %APPDATA%\ControlVentas.
$upgradeUuid = '1f5eaa47-b97f-314f-be97-65e67b1a9189'
$requiredModules = @(
    'java.base',
    'java.desktop',
    'java.logging',
    'java.sql',
    'jdk.charsets',
    'jdk.localedata'
)

$projectRoot = $PSScriptRoot
$outputDirectory = Join-Path $projectRoot 'dist'
$maven = Get-Command mvn -ErrorAction SilentlyContinue
$jpackage = Get-Command jpackage -ErrorAction SilentlyContinue

if ($null -eq $maven) {
    throw 'No se encontró Maven. Instala Maven y vuelve a ejecutar este script.'
}
if ($null -eq $jpackage) {
    throw 'No se encontró jpackage. Instala un JDK 25 y asegúrate de que jpackage esté en PATH.'
}

if ([string]::IsNullOrWhiteSpace($AppVersion)) {
    $nowUtc = [DateTime]::UtcNow
    $major = $nowUtc.Year - 2000
    $minor = $nowUtc.Month
    $build = (($nowUtc.Day - 1) * 1440) + ($nowUtc.Hour * 60) + $nowUtc.Minute
    if (Test-Path -LiteralPath $outputDirectory) {
        foreach ($existing in (Get-ChildItem -LiteralPath $outputDirectory -Filter 'ControlVentas-*.exe' -ErrorAction SilentlyContinue)) {
            if ($existing.BaseName -match '^ControlVentas-(\d{1,3})\.(\d{1,3})\.(\d{1,5})$') {
                if ([int]$Matches[1] -eq $major -and [int]$Matches[2] -eq $minor) {
                    $existingBuild = [int]$Matches[3]
                    if ($existingBuild -ge $build -and $existingBuild -lt 65535) {
                        $build = $existingBuild + 1
                    }
                }
            }
        }
    }
    $AppVersion = "$major.$minor.$build"
}

if ($AppVersion -notmatch '^(\d{1,3})\.(\d{1,3})(?:\.(\d{1,5}))?$') {
    throw "Versión inválida '$AppVersion'. Usa el formato mayor.menor o mayor.menor.compilacion (por ejemplo 1.0.1)."
}
$vMajor = [int]$Matches[1]
$vMinor = [int]$Matches[2]
$vBuild = if ($Matches[3]) { [int]$Matches[3] } else { 0 }
if ($vMajor -gt 255 -or $vMinor -gt 255 -or $vBuild -gt 65535 -or ($vMajor -eq 0 -and $vMinor -eq 0 -and $vBuild -eq 0)) {
    throw "Versión '$AppVersion' fuera de rango para Windows MSI (entre 0.0.1 y 255.255.65535)."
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

function Resolve-RuntimeModules {
    param(
        [string]$JdkBinDir,
        [string]$JarDirectory,
        [string[]]$BaseModules
    )

    $jdepsExe = Join-Path $JdkBinDir 'jdeps.exe'
    if (-not (Test-Path -LiteralPath $jdepsExe)) {
        $jdepsCmd = Get-Command jdeps -ErrorAction SilentlyContinue
        if ($null -eq $jdepsCmd) {
            return $null
        }
        $jdepsExe = $jdepsCmd.Source
    }

    $jarFiles = @(Get-ChildItem -LiteralPath $JarDirectory -Filter '*.jar' | Select-Object -ExpandProperty FullName)
    if ($jarFiles.Count -eq 0) {
        return $null
    }

    $prevErrorAction = $ErrorActionPreference
    try {
        $ErrorActionPreference = 'Continue'
        $versionOut = (& $jdepsExe --version 2>$null | Out-String).Trim()
        $jdkMajor = if ($versionOut -match '^(\d+)') { $Matches[1] } else { '25' }

        $jdepsArgs = @(
            '--ignore-missing-deps',
            '--multi-release', $jdkMajor,
            '--print-module-deps',
            '--class-path', (Join-Path $JarDirectory '*')
        ) + $jarFiles
        $raw = & $jdepsExe @jdepsArgs 2>$null
        if ($LASTEXITCODE -ne 0) {
            return $null
        }
    }
    finally {
        $ErrorActionPreference = $prevErrorAction
    }

    $modules = New-Object 'System.Collections.Generic.HashSet[string]' ([System.StringComparer]::Ordinal)
    $found = $false
    foreach ($line in @($raw)) {
        $trimmed = $line.Trim()
        if ($trimmed -match '^(?:java|jdk)\.[a-z0-9._]+(?:,(?:java|jdk)\.[a-z0-9._]+)*$') {
            $found = $true
            foreach ($token in ($trimmed -split ',')) {
                [void]$modules.Add($token)
            }
        }
    }
    if (-not $found) {
        return $null
    }

    foreach ($m in $BaseModules) {
        [void]$modules.Add($m)
    }

    return (($modules | Sort-Object) -join ',')
}

$stagingRoot = Join-Path $env:TEMP ('controlventas-build-' + [Guid]::NewGuid().ToString('N'))
$inputDirectory = Join-Path $stagingRoot 'input'
$stagedOutputDirectory = Join-Path $stagingRoot 'dist'
$originalPath = $env:PATH

try {
    New-Item -ItemType Directory -Path $stagingRoot -Force | Out-Null
    New-Item -ItemType Directory -Path $inputDirectory -Force | Out-Null
    New-Item -ItemType Directory -Path $stagedOutputDirectory -Force | Out-Null
    New-Item -ItemType Directory -Path $outputDirectory -Force | Out-Null

    Copy-Item -LiteralPath (Join-Path $projectRoot 'pom.xml') -Destination $stagingRoot
    Copy-Item -LiteralPath (Join-Path $projectRoot 'src') -Destination $stagingRoot -Recurse

    $stagedPom = Join-Path $stagingRoot 'pom.xml'
    $mavenArgs = @('-B', '-f', $stagedPom, 'package', 'dependency:copy-dependencies',
        "-DoutputDirectory=$inputDirectory", '-DincludeScope=runtime')
    if ($SkipTests) {
        $mavenArgs += '-DskipTests'
    }
    & $maven.Source @mavenArgs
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

    $jdkBinDir = Split-Path -Path $jpackage.Source -Parent
    $runtimeModules = Resolve-RuntimeModules -JdkBinDir $jdkBinDir -JarDirectory $inputDirectory -BaseModules $requiredModules

    $jpackageArgs = @(
        '--type', 'exe',
        '--dest', $stagedOutputDirectory,
        '--input', $inputDirectory,
        '--name', 'ControlVentas',
        '--main-jar', $appJar.Name,
        '--main-class', 'com.controlventas.Main',
        '--app-version', $AppVersion,
        '--vendor', 'Control de Ventas',
        '--description', 'Aplicación de escritorio para registrar ventas y generar reportes',
        '--win-upgrade-uuid', $upgradeUuid,
        '--win-per-user-install',
        '--win-shortcut',
        '--win-menu',
        '--win-menu-group', 'Control de Ventas',
        '--jlink-options', '--strip-native-commands --strip-debug --no-man-pages --no-header-files --compress=zip-6'
    )
    if (-not [string]::IsNullOrWhiteSpace($runtimeModules)) {
        Write-Output "Módulos Java incluidos: $runtimeModules"
        $jpackageArgs += @('--add-modules', $runtimeModules)
    }

    $env:PATH = "$WixBinPath;$originalPath"
    & $jpackage.Source @jpackageArgs
    if ($LASTEXITCODE -ne 0) {
        throw "jpackage terminó con código $LASTEXITCODE."
    }

    $installerName = "ControlVentas-$AppVersion.exe"
    $stagedInstaller = Join-Path $stagedOutputDirectory $installerName
    if (-not (Test-Path -LiteralPath $stagedInstaller)) {
        throw "jpackage finalizó sin generar el instalador esperado ($installerName)."
    }

    Get-ChildItem -LiteralPath $outputDirectory -Filter 'ControlVentas-*.exe' -ErrorAction SilentlyContinue |
        Remove-Item -Force
    $installer = Join-Path $outputDirectory $installerName
    Move-Item -LiteralPath $stagedInstaller -Destination $installer -Force

    Write-Output "Instalador listo (versión $AppVersion): $installer"
}
finally {
    $env:PATH = $originalPath
    if (Test-Path -LiteralPath $stagingRoot) {
        Remove-Item -LiteralPath $stagingRoot -Recurse -Force
    }
}
