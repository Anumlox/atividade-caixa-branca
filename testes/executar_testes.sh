#!/usr/bin/env bash
# Compila e executa os testes do ORIGINAL e do REVISADO, gravando as evidencias.
# Requisitos: JDK 17+ (javac/java no PATH). Uso (na raiz): testes/executar_testes.sh
set -u
cd "$(dirname "$0")/.."   # roda a partir da raiz do repositorio
mkdir -p build/original build/revisado evidencias

{
  echo "Data/hora: $(date '+%Y-%m-%d %H:%M:%S %z')"
  echo "Sistema:   $(uname -srm)"
  java -version 2>&1 | grep -v "Picked up"
  javac -version 2>&1 | grep -v "Picked up"
  echo "SHA-256 do original (prova de que nao foi alterado):"
  (sha256sum original/ProcessadorPedidos.java 2>/dev/null || shasum -a 256 original/ProcessadorPedidos.java)
} > evidencias/00_ambiente.txt

echo "== Compilando ORIGINAL (codigo intacto + testes + copia instrumentada) =="
javac --release 17 -encoding UTF-8 -d build/original \
  original/ProcessadorPedidos.java testes/comum/MiniTeste.java testes/original/*.java \
  2>&1 | grep -v "Picked up" | tee evidencias/01_compilacao_original.txt
[ -s evidencias/01_compilacao_original.txt ] || echo "Compilacao concluida sem erros ou avisos." > evidencias/01_compilacao_original.txt

echo "== Executando testes do ORIGINAL (falhas esperadas = defeitos demonstrados) =="
java -cp build/original TestesOriginal 2>&1 | grep -v "Picked up" | tee evidencias/02_saida_testes_original.txt

echo "== Compilando REVISADO =="
javac --release 17 -Xlint:all -encoding UTF-8 -d build/revisado \
  revisado/*.java testes/comum/MiniTeste.java testes/revisado/*.java \
  2>&1 | grep -v "Picked up" | tee evidencias/03_compilacao_revisado.txt
[ -s evidencias/03_compilacao_revisado.txt ] || echo "Compilacao concluida sem erros ou avisos (-Xlint:all)." > evidencias/03_compilacao_revisado.txt

echo "== Executando testes do REVISADO (todos devem passar) =="
java -cp build/revisado TestesRevisado 2>&1 | grep -v "Picked up" | tee evidencias/04_saida_testes_revisado.txt
status=${PIPESTATUS[0]}

if command -v python3 >/dev/null 2>&1 && python3 -c "import numpy" 2>/dev/null; then
  echo "== Verificando independencia linear dos caminhos basicos =="
  python3 testes/verifica_base_caminhos.py | tee evidencias/05_verificacao_caminhos_basicos.txt
fi

echo
if [ "$status" -eq 0 ]; then echo "RESULTADO: versao revisada aprovada em todos os testes."; else echo "RESULTADO: ha falhas na versao revisada (codigo $status)."; fi
exit "$status"
