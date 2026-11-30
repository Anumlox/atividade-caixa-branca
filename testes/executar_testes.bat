@echo off
REM Compila e executa os testes do ORIGINAL e do REVISADO no Windows (JDK 17+ no PATH). Uso (na raiz): testes\executar_testes.bat
cd /d "%~dp0.."
if not exist build\original mkdir build\original
if not exist build\revisado mkdir build\revisado
if not exist evidencias mkdir evidencias

echo == Compilando ORIGINAL ==
javac --release 17 -encoding UTF-8 -d build\original original\ProcessadorPedidos.java testes\comum\MiniTeste.java testes\original\ProcessadorPedidosRastreado.java testes\original\TestesOriginal.java
echo == Testes do ORIGINAL (falhas esperadas = defeitos demonstrados) ==
java -cp build\original TestesOriginal > evidencias\02_saida_testes_original.txt 2>&1
type evidencias\02_saida_testes_original.txt

echo == Compilando REVISADO ==
javac --release 17 -Xlint:all -encoding UTF-8 -d build\revisado revisado\*.java testes\comum\MiniTeste.java testes\revisado\TestesRevisado.java
echo == Testes do REVISADO (todos devem passar) ==
java -cp build\revisado TestesRevisado > evidencias\04_saida_testes_revisado.txt 2>&1
set STATUS=%ERRORLEVEL%
type evidencias\04_saida_testes_revisado.txt
exit /b %STATUS%
