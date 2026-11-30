# Compile PhoneHamRadioLink : .\build.ps1  (APK signé dans dist\PhoneHamRadioLink-<version>.apk)
# La chaîne d'outils (JDK, Gradle, SDK Android) est celle de PhoneSDRLink.
$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
# Chaîne d'outils : dossier contenant jdk\, gradle\ et sdk\ (variable PHR_TOOLCHAIN, sinon celui de l'auteur) ; sdk.dir est lu dans local.properties
$tc = if ($env:PHR_TOOLCHAIN) { $env:PHR_TOOLCHAIN } else { 'J:\claude\SDRLINK Smartphone\toolchain' }
$env:JAVA_HOME = "$tc\jdk"
Set-Location $root
if (-not (Test-Path "$root\phonehamradiolink.jks")) {
    & "$tc\jdk\bin\keytool.exe" -genkeypair -keystore "$root\phonehamradiolink.jks" -storepass phonehamradiolink -keypass phonehamradiolink -alias phonehamradiolink -keyalg RSA -keysize 2048 -validity 36500 -dname 'CN=PhoneHamRadioLink'
}
& "$tc\gradle\bin\gradle.bat" --no-daemon -q assembleRelease
if ($LASTEXITCODE -ne 0) { throw 'Echec de la compilation' }
$ver = ([regex]::Match((Get-Content "$root\app\build.gradle" -Raw), "versionName '([^']+)'")).Groups[1].Value
New-Item -ItemType Directory -Force "$root\dist" | Out-Null
Copy-Item "$root\app\build\outputs\apk\release\app-release.apk" "$root\dist\PhoneHamRadioLink-$ver.apk" -Force
"OK : dist\PhoneHamRadioLink-$ver.apk"
