@echo off
setlocal
cd /d "%~dp0"
if not exist build mkdir build
(for %%d in (src/parking src/parking/commun src/parking/client src/parking/serveur src/parking/agent tests/parking tests/parking/client) do (
    for %%f in (%%d/*.java) do echo %%d/%%~nxf
)) > build\sources.txt
javac --release 17 -encoding UTF-8 -d build @build\sources.txt || exit /b 1
if "%~1"=="" goto demo
if "%~1"=="demo" goto demo
if "%~1"=="serveur" goto serveur
if "%~1"=="client" goto client
if "%~1"=="agent" goto agent
if "%~1"=="test" goto test
if "%~1"=="test-reseau" goto reseau
if "%~1"=="compiler" exit /b 0
echo Usage : parking.cmd demo [pause] / serveur / agent ID / client / test / test-reseau
exit /b 1
:demo
java -cp build parking.Demo %2
exit /b %errorlevel%
:serveur
java -cp build parking.serveur.Serveur
exit /b %errorlevel%
:client
java -cp build parking.client.Client
exit /b %errorlevel%
:agent
java -cp build parking.agent.Agent %2 %3 %4
exit /b %errorlevel%
:test
java -Djava.awt.headless=true -cp build parking.Tests %2
exit /b %errorlevel%
:reseau
java -cp build parking.TestReseau
exit /b %errorlevel%
