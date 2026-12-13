# Downloads the android-all runtime that Robolectric needs for the JVM screen/database
# tests. The jar is large (~150 MB) so it stays outside the repository.
# app/build.gradle already configures robolectric.offline=true with this folder.
$ErrorActionPreference = "Stop"

$version = "14-robolectric-10818077-i6"
$dir = Join-Path $env:USERPROFILE ".robolectric-deps"
$jar = Join-Path $dir "android-all-instrumented-$version.jar"

New-Item -ItemType Directory -Force -Path $dir | Out-Null

if (Test-Path $jar) {
    Write-Host "Already present: $jar"
    exit 0
}

$url = "https://repo1.maven.org/maven2/org/robolectric/android-all-instrumented/$version/android-all-instrumented-$version.jar"
Write-Host "Downloading $url"
curl.exe -L --show-error --fail -o $jar $url
Write-Host "Saved to $jar"
