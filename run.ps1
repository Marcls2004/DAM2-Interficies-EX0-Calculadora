param(
  [string]$MainClass = "com.project.Main"
)

# --- Setup (Windows) ---
$ErrorActionPreference = "Stop"

# --- Ensure deps (download to ~/.m2) ---
mvn -q -DskipTests dependency:resolve | Out-Null

# --- Try to build module-path via dependency plugin ---
$mpFile = "target\javafx.modulepath.txt"
mvn -q org.apache.maven.plugins:maven-dependency-plugin:3.6.1:build-classpath `
  -DincludeScope=runtime `
  -Dmdep.includeGroupIds=org.openjfx `
  -Dmdep.outputFile="$mpFile" `
  -Dmdep.pathSeparator=";" | Out-Null

$modulePath = ""
if (Test-Path $mpFile) {
  $modulePath = (Get-Content $mpFile -Raw).Trim()
}

# --- Fallback: scan ~/.m2 for OpenJFX jars (Windows classifiers) ---
if ([string]::IsNullOrWhiteSpace($modulePath)) {
  $fxRoot = Join-Path $env:USERPROFILE ".m2\repository\org\openjfx"
  if (Test-Path $fxRoot) {
    $jars = Get-ChildItem -Path $fxRoot -Recurse -Include `
      "javafx-base-22*-win*.jar","javafx-graphics-22*-win*.jar","javafx-controls-22*-win*.jar","javafx-fxml-22*-win*.jar" `
      | Sort-Object FullName -Unique
    if ($jars.Count -gt 0) {
      $modulePath = ($jars | ForEach-Object { $_.FullName }) -join ";"
    }
  }
}

if ([string]::IsNullOrWhiteSpace($modulePath)) {
  Write-Error "No s'ha pogut construir el module-path de JavaFX. Assegura dependències 'org.openjfx' al pom i torna-ho a provar."
  exit 1
}

# --- Compile (classes ready) ---
mvn -q -DskipTests compile | Out-Null

# --- Run with JVM module flags (NOT program args) ---
# Note: exec-maven-plugin accepts -Dexec.jvmArgs for JVM flags.

$env:MAVEN_OPTS = "--module-path `"$modulePath`" --add-modules javafx.controls,javafx.fxml"

Write-Host "Main Class: $MainClass"
Write-Host "Module Path (JavaFX): $modulePath"
Write-Host "Running..."

mvn exec:java -PrunMain "-Dexec.mainClass=$MainClass"

