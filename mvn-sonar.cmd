@echo off
setlocal

rem Analisi SonarCloud da locale, come in CI: build completa con i test, copertura JaCoCo, analisi.
rem Organizzazione, progetto e URL sono nel pom.xml di root.
rem Il token si legge dalla variabile d'ambiente SONAR_TOKEN (non va passato sulla riga di comando).
if not defined SONAR_TOKEN (
  echo SONAR_TOKEN non impostata. Genera un token su sonarcloud.io ^(My account ^> Access tokens^).
  exit /b 1
)

rem JAVA_HOME from the environment wins. Otherwise use the most recently
rem installed JDK 25 under %USERPROFILE%\.jdks (IntelliJ ".intellij" folders skipped).
if defined JAVA_HOME goto javaReady
for /f "delims=" %%D in ('dir /b /ad /o:d "%USERPROFILE%\.jdks\*-25.*" 2^>nul') do (
  if /I not "%%~xD"==".intellij" if exist "%USERPROFILE%\.jdks\%%D\bin\java.exe" set "JAVA_HOME=%USERPROFILE%\.jdks\%%D"
)
if not defined JAVA_HOME (
  echo No JDK 25 found under %USERPROFILE%\.jdks. Set JAVA_HOME to a JDK 25 installation.
  exit /b 1
)

:javaReady
echo Using JAVA_HOME=%JAVA_HOME%
set "PATH=%JAVA_HOME%\bin;%PATH%"

call "%~dp0mvnw.cmd" -B clean verify org.sonarsource.scanner.maven:sonar-maven-plugin:sonar
exit /b %ERRORLEVEL%
