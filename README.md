# Atividade — Teste de Caixa Branca · Cenário 3: Processamento de Pedidos

- **Disciplina:** UX/UI e Testes de Software (AS406TSN1) — Facens
- **Aluno:** Nicolas Gomes Ferreira — RA 251141
- **Classe analisada:** `ProcessadorPedidos` — métodos principais `calcularAcrescimo(...)` e `processar(...)`

---

## Sumário

1. [Introdução e cenário](#1-introdução-e-identificação-do-cenário)
2. [Como executar](#2-instruções-de-execução)
3. [Análise estática](#3-análise-estática-etapa-1)
4. [Grafos de fluxo e convenções](#4-grafos-de-fluxo-de-controle-e-convenções)
5. [Cálculo de V(G)](#5-cálculo-da-complexidade-ciclomática)
6. [Caminhos básicos](#6-caminhos-básicos-independentes)
7. [Matriz de casos de teste e resultados](#7-matriz-de-casos-de-teste-e-resultados)
8. [Correções e comparação antes/depois](#8-correções-implementadas-e-comparação-antesdepois)
9. [Limitações](#9-limitações)
10. [Conclusão e referências](#10-conclusão-e-referências)

---

## 1. Introdução e identificação do cenário

O cenário 3 é uma classe Java legada que calcula o total de um pedido:

- **`calcularAcrescimo(pagamento, subtotal, parcelas)`**: `PIX` → 0%; `CREDITO` → 3% à vista ou 8% parcelado (`parcelas > 1`); qualquer outro texto → 0%.
- **`processar(precos, pagamento, vip, parcelas)`**: soma os preços não negativos, aplica 10% de desconto para VIP com subtotal `> 100`, soma o acréscimo de `calcularAcrescimo` e, se `total >= 0`, grava `ultimoTotal` e `aprovado = true`. Exceções `RuntimeException` são capturadas e ignoradas.

**Interação entre os métodos:** `processar` chama `calcularAcrescimo` na linha 36. Uma `NullPointerException` lançada pelo `switch` de `calcularAcrescimo` (pagamento `null`) **sobe para `processar` e é engolida pelo `catch` vazio**, que então retorna o valor de `aprovado` deixado por chamadas anteriores. Esse é o defeito mais grave encontrado (EST-02, crítico).

### Estrutura do repositório

```
atividade-caixa-branca/
├── original/ProcessadorPedidos.java      # código-base, intacto (linha 1 = comentário de identificação)
├── revisado/                             # versão corrigida e comentada
│   ├── ProcessadorPedidos.java
│   ├── FormaPagamento.java
│   ├── ResultadoPedido.java
│   └── PedidoInvalidoException.java
├── testes/
│   ├── comum/MiniTeste.java              # mini-framework de testes (somente JDK)
│   ├── original/TestesOriginal.java      # testes do legado (CT01–CT23)
│   ├── original/ProcessadorPedidosRastreado.java  # cópia instrumentada que registra o caminho percorrido
│   ├── revisado/TestesRevisado.java      # testes da versão revisada (RT01–RT29)
│   ├── verifica_base_caminhos.py         # prova de independência linear dos caminhos
│   └── executar_testes.sh / .bat         # procedimento reproduzível (compila, executa e grava evidências)
├── diagramas/                            # .dot (fonte Graphviz) + .png + .svg dos dois grafos
├── evidencias/                           # saídas reais de compilação e execução
├── PLANO_DE_TESTE.xlsx                   # modelo oficial; só a aba CAIXA BRANCA (ESTÁTICO) preenchida
└── README.md
```

> A linha 1 do código-base não aparece na imagem fornecida. Ela foi preenchida com um comentário de identificação para que **a numeração de todas as demais linhas seja idêntica à imagem** (linha 2 = `public class`, linha 25 = `processar`, linha 44 = `return aprovado`). Nenhuma instrução foi alterada. O SHA-256 do arquivo é registrado em `evidencias/00_ambiente.txt`.

---

## 2. Instruções de execução

**Requisito:** JDK 17 ou superior (`java` e `javac` no PATH). Não há dependências externas (nem Maven nem JUnit), então os testes rodam em qualquer máquina com JDK. O Python 3 com `numpy` é opcional e serve só para a verificação algébrica dos caminhos.

```bash
# Na raiz do repositório
# Windows (cmd)
testes\executar_testes.bat

# Linux / macOS / Git Bash
testes/executar_testes.sh
```

O script:
1. compila o **original** com a cópia instrumentada e roda `TestesOriginal` (as falhas são **esperadas**: cada uma demonstra um defeito);
2. compila o **revisado** com `-Xlint:all` e roda `TestesRevisado`; o processo termina com código `1` se algum teste falhar;
3. grava tudo em `evidencias/`.

Execução manual equivalente:

```bash
javac --release 17 -encoding UTF-8 -d build/original original/ProcessadorPedidos.java testes/comum/MiniTeste.java testes/original/*.java
java  -cp build/original TestesOriginal

javac --release 17 -encoding UTF-8 -d build/revisado revisado/*.java testes/comum/MiniTeste.java testes/revisado/*.java
java  -cp build/revisado TestesRevisado
```

| Evidência | Conteúdo |
|---|---|
| `evidencias/00_ambiente.txt` | data, SO, versão do JDK, SHA-256 do original |
| `evidencias/01_compilacao_original.txt` | saída do `javac` (original) |
| `evidencias/02_saida_testes_original.txt` | execução completa dos testes do original e matriz gerada |
| `evidencias/03_compilacao_revisado.txt` | saída do `javac -Xlint:all` (revisado) |
| `evidencias/04_saida_testes_revisado.txt` | execução completa dos testes do revisado e matriz gerada |
| `evidencias/05_verificacao_caminhos_basicos.txt` | posto da matriz caminho × aresta |
| `evidencias/capturas/*.png` | capturas da saída do terminal da execução acima (seção 7) |

---

## 3. Análise estática (Etapa 1)

O registro completo está no **modelo oficial da disciplina, `PLANO_DE_TESTE.xlsx`, aba `CAIXA BRANCA (ESTÁTICO)`**. As outras abas não foram alteradas.

- **Colunas do modelo (A–E):** ID · ITEM (pergunta de checklist) · STATUS · ARTEFATO COM ERRO (método, linha e trecho que sustenta a conclusão) · CORREÇÕES A SEREM REALIZADAS (recomendação).
- **Colunas complementares (F–K),** acrescentadas porque o enunciado as exige: descrição da ocorrência, categoria, severidade, justificativa da severidade, risco/consequência e IDs de análise e testes.
- **22 itens de checklist,** 18 não conformidades (linhas vermelhas) e 4 conformes ou não aplicáveis (linhas azuis), seguindo as cores do modelo. Os itens cobrem as **21 ocorrências EST-01 a EST-21** usadas neste README e nos comentários do código revisado.

| Severidade | Qtd. | Ocorrências |
|---|---|---|
| **Crítica** | 1 | EST-02 |
| **Alta** | 5 | EST-01, EST-03, EST-04, EST-05, EST-09 |
| **Média** | 8 | EST-06, EST-07, EST-08, EST-10, EST-13, EST-15, EST-16, EST-21 |
| **Baixa** | 7 | EST-11, EST-12, EST-14, EST-17, EST-18, EST-19, EST-20 |

### Resumo por eixo pedido no enunciado

**Documentação, nomenclatura, organização e responsabilidades.** Não há Javadoc nem descrição das regras (EST-14). Regras implícitas como "desconto só acima de 100, estritamente", "desconto antes do acréscimo" e "3% no crédito à vista" só podem ser descobertas lendo o código. O comentário da linha 42 é enganoso (EST-17): chama de "preservar o estado" justamente o mecanismo que devolve um resultado errado. `processar` acumula soma, desconto, acréscimo, decisão e estado (EST-15) e devolve apenas `boolean`, sem motivo ("falta de mensagem de retorno"). Há números mágicos `0.08`, `0.03`, `100` e `0.90` (EST-11), e os nomes `aprovado` e `vip` são pouco expressivos (EST-19).

**Validação de entrada, estado, bordas e retornos.**
- `precos == null` → NPE na linha 28 (EST-03); `pagamento == null` → NPE na linha 8 (EST-04).
- Preços negativos e `NaN` são descartados em silêncio (`NaN >= 0` é falso), e `Infinity` é aceito (EST-05).
- Um pedido vazio é aprovado com total 0 (EST-06).
- `parcelas` não é validado: `0` ou negativo é cobrado como à vista, não há máximo e o PIX aceita parcelas (EST-08).
- `calcularAcrescimo` aceita subtotal negativo e devolve acréscimo negativo (EST-13).
- **Estado:** `aprovado` só recebe `true` (linha 39) e nunca volta a `false`. Como `return aprovado` (linha 44) lê o atributo, o retorno reflete o histórico da instância e não o pedido atual (EST-02).

**Recursos externos, fechamento e exceções.** A classe não abre arquivos nem conexões, então não há recurso a fechar. O problema está no `catch (RuntimeException e) {}` vazio (EST-01), que engole qualquer erro de programação e, somado ao EST-02, transforma falha em aprovação.

**Segurança, falhas lógicas, redundâncias e boas práticas.**
- O `default` do `switch` aceita `"credito"` (minúsculo) com acréscimo **zero**, o que permite burlar a taxa (EST-09).
- `if (total >= 0)` é **sempre verdadeiro**: o subtotal só soma valores `>= 0` e o acréscimo é `>= 0`. O ramo falso é código morto (EST-07), alcançável apenas sobrescrevendo `calcularAcrescimo` (a classe não é `final`, EST-18).
- `double` para dinheiro gera `0.1 + 0.2 = 0.30000000000000004` (EST-10).
- As atribuições `acrescimo = 0` são redundantes, uma anomalia definição-definição no fluxo de dados (EST-12).
- O estado é mutável e não sincronizado (EST-16).
- Os preços chegam prontos do chamador, o que permite *price tampering* quando vêm do cliente (EST-21).

---

## 4. Grafos de fluxo de controle e convenções

Os dois grafos foram feitos em **Graphviz** (`diagramas/*.dot`, que funciona como o "arquivo-fonte"), renderizados em PNG e SVG e calculados sobre o **código original**. A caixa "LEGENDA" nas imagens é apenas informativa e não conta como nó.

### Convenções adotadas

| Item | Convenção |
|---|---|
| Entrada / saída | Nó de entrada (verde) e um **único nó de saída** (círculo duplo) por método, recebendo tanto o `return` quanto a saída excepcional. |
| Comandos sequenciais | Comandos em sequência sem desvio formam um único nó (ex.: nó 1 de `processar` = `subtotal = 0; try; int i = 0`). |
| `if` | Nó de decisão (losango) com aresta V e F. |
| `for` | Três partes: inicialização (no nó 1), **condição** (nó 2, com aresta F = término do laço) e incremento `i++` (nó 5, com aresta de retorno 5→2). |
| Condição composta `vip && subtotal > 100` | Dividida em **dois nós de decisão** (6 e 7), refletindo o curto-circuito do `&&`: se `vip` for falso, `subtotal > 100` não é avaliado (aresta 6→9). |
| `switch` | Um nó de decisão com uma aresta por `case` + `default`. `break` vira aresta até o nó após o `switch`. O nó 7 de `calcularAcrescimo` representa explicitamente o `break` do `case "CREDITO"` (junção do `if/else`). |
| `return` | Aresta até o nó de saída. |
| Exceções | **Somente as relevantes**, em linha tracejada vermelha (ver tabela abaixo). |

### Exceções e arestas excepcionais modeladas

| Método | Aresta | Exceção | Quando ocorre |
|---|---|---|---|
| `calcularAcrescimo` | 2 → 10 | `NullPointerException` (propaga ao chamador) | `switch` sobre `pagamento == null` (L8) |
| `processar` | 2 → 12 | `NullPointerException` → `catch` | `precos == null` em `precos.length` (L28) |
| `processar` | 9 → 12 | `NullPointerException` vinda de `calcularAcrescimo` → `catch` | `pagamento == null` (interação entre os métodos, L36) |

**Não modeladas** (justificativa): `ArrayIndexOutOfBoundsException` em `precos[i]` é impossível, porque o índice é limitado por `i < precos.length`. `ArithmeticException` não ocorre em `double`. Os `Error`s da JVM (`OutOfMemoryError` etc.) não são `RuntimeException`, não são capturados e não dependem da lógica do método.

### Grafo 1 — `calcularAcrescimo(...)`

![Grafo calcularAcrescimo](diagramas/grafo_calcularAcrescimo.png)

| Nó | Linha(s) | Conteúdo |
|---|---|---|
| 1 | 6–7 | entrada; `acrescimo = 0` |
| 2 | 8 | `switch (pagamento)` — **decisão** |
| 3 | 9–11 | `case "PIX": acrescimo = 0; break;` |
| 4 | 12–13 | `case "CREDITO": if (parcelas > 1)` — **decisão** |
| 5 | 14 | `acrescimo = subtotal * 0.08` |
| 6 | 16 | `acrescimo = subtotal * 0.03` |
| 7 | 18 | `break;` (junção do if/else) |
| 8 | 19–20 | `default: acrescimo = 0` |
| 9 | 22 | `return acrescimo` |
| 10 | — | saída (normal ou exceção) |

**Arestas (13):** 1→2, 2→3 (PIX), 2→4 (CREDITO), 2→8 (default), 2→10 (NPE), 3→9 (break), 4→5 (V), 4→6 (F), 5→7, 6→7, 7→9 (break), 8→9, 9→10 (return).

### Grafo 2 — `processar(...)`

![Grafo processar](diagramas/grafo_processar.png)

| Nó | Linha(s) | Conteúdo |
|---|---|---|
| 1 | 25–28 | entrada; `subtotal = 0`; `try`; `int i = 0` |
| 2 | 28 | `i < precos.length` — **decisão** (+ NPE) |
| 3 | 29 | `if (precos[i] >= 0)` — **decisão** |
| 4 | 30 | `subtotal += precos[i]` |
| 5 | 28 | `i++` |
| 6 | 33 | `vip` — **decisão** (1ª condição do `&&`) |
| 7 | 33 | `subtotal > 100` — **decisão** (2ª condição) |
| 8 | 34 | `subtotal = subtotal * 0.90` |
| 9 | 36 | `total = subtotal + calcularAcrescimo(...)` — **decisão implícita** (normal × NPE) |
| 10 | 37 | `if (total >= 0)` — **decisão** |
| 11 | 38–39 | `ultimoTotal = total; aprovado = true` |
| 12 | 41–43 | `catch (RuntimeException e) { }` (vazio) |
| 13 | 44 | `return aprovado` |
| 14 | — | saída |

**Arestas (20):** 1→2, 2→3 (V), 2→6 (F, término do laço), 2→12 (NPE), 3→4 (V), 3→5 (F), 4→5, 5→2 (retorno do laço), 6→7 (V), 6→9 (F, curto-circuito), 7→8 (V), 7→9 (F), 8→9, 9→10 (normal), 9→12 (NPE), 10→11 (V), 10→13 (F), 11→13, 12→13, 13→14.

---

## 5. Cálculo da complexidade ciclomática

Fórmula: **V(G) = E − N + 2P**, com P = 1 (cada método é um grafo conexo).

| Método | N | E | P | V(G) = E − N + 2P | Decisões (π + 1) | Regiões |
|---|---|---|---|---|---|---|
| `calcularAcrescimo` | 10 | 13 | 1 | 13 − 10 + 2 = **5** | 4 + 1 = 5 | 5 |
| `processar` | 14 | 20 | 1 | 20 − 14 + 2 = **8** | 7 + 1 = 8 | 8 |

### Checagem por decisões (π + 1)

Um nó com *k* arestas de saída equivale a *k − 1* decisões binárias.

- **`calcularAcrescimo`:** o nó 2 (`switch`) tem 4 saídas (PIX, CREDITO, default, NPE), o que dá 3, e o nó 4 (`if`) dá 1. π = 4, então **V(G) = 5**.
  - *Convenção do `switch`:* cada `case`/`default` é uma saída; *n* saídas contam como *n − 1* decisões. O `break` não cria decisão, só define o destino da aresta.
- **`processar`:** o nó 2 tem 3 saídas (V, F, NPE), o que dá 2. Os nós 3, 6, 7 e 10 dão 1 cada. O nó 9 tem 2 saídas (normal, NPE), o que dá 1. π = 2 + 1 + 1 + 1 + 1 + 1 = 7, então **V(G) = 8**.
  - *Convenção do fluxo excepcional:* cada ponto do código que pode desviar para o `catch` (ou para fora do método) ganha uma aresta extra e conta como decisão.

### Checagem por regiões

Os dois grafos foram desenhados **planares** (sem cruzamento de arestas). Pela fórmula de Euler para grafos planares conexos, o número de regiões é R = E − N + 2: **5** e **8**, contando a região externa. Em `processar`, as regiões internas são delimitadas por: o laço 2-3-5 (via 4 e direto), o ciclo do laço 2→…→5→2, o `&&` (6-7-9 e 7-8-9), o `if (total >= 0)` (10-11-13 / 10-13) e as duas arestas excepcionais (2→12 e 9→12).

### Sensibilidade à convenção

Se as arestas excepcionais **não** fossem modeladas, os valores seriam V(G) = 4 (`calcularAcrescimo`) e V(G) = 6 (`processar`). Optou-se por modelá-las porque os defeitos mais graves (EST-01/02/03/04) estão justamente nesses desvios.

---

## 6. Caminhos básicos independentes

O conjunto é uma **base** e não a lista de todos os caminhos: o laço gera infinitos caminhos possíveis, mas qualquer um deles é combinação linear dos caminhos da base. A independência foi **verificada algebricamente** por `testes/verifica_base_caminhos.py`: o posto da matriz caminho × aresta é 5 e 8, igual a V(G), e todas as arestas são cobertas (`evidencias/05_verificacao_caminhos_basicos.txt`).

![Ambiente, integridade do original e verificação dos caminhos](evidencias/capturas/03_ambiente_e_caminhos.png)

### `calcularAcrescimo` — 5 caminhos

| Caminho | Nós | Condição de execução | Aresta nova |
|---|---|---|---|
| C1 | 1-2-3-9-10 | `pagamento = "PIX"` | 2→3, 3→9 |
| C2 | 1-2-4-5-7-9-10 | `"CREDITO"` e `parcelas > 1` | 2→4, 4→5, 5→7, 7→9 |
| C3 | 1-2-4-6-7-9-10 | `"CREDITO"` e `parcelas <= 1` | 4→6, 6→7 |
| C4 | 1-2-8-9-10 | qualquer outro texto (default) | 2→8, 8→9 |
| C5 | 1-2-10 | `pagamento == null` → **NPE** | 2→10 |

### `processar` — 8 caminhos

| Caminho | Nós | Condição de execução | Iterações / exceção |
|---|---|---|---|
| P1 | 1-2-6-9-10-11-13-14 | `precos = {}`, `vip = false`, pagamento válido | **0 iterações** |
| P2 | 1-2-3-4-5-2-6-9-10-11-13-14 | 1 preço `>= 0`, `vip = false` | 1 iteração (ramo V) |
| P3 | 1-2-3-5-2-6-9-10-11-13-14 | 1 preço `< 0` (ou NaN), `vip = false` | 1 iteração (ramo F) |
| P4 | 1-2-3-4-5-2-6-7-9-10-11-13-14 | `vip = true` e subtotal `<= 100` | 1 iteração |
| P5 | 1-2-3-4-5-2-6-7-8-9-10-11-13-14 | `vip = true` e subtotal `> 100` | 1 iteração |
| P6 | 1-2-12-13-14 | `precos == null` | **NPE** em L28 |
| P7 | 1-2-6-9-12-13-14 | `precos = {}`, `pagamento == null` | **NPE** de `calcularAcrescimo` (interação: contém C5) |
| P8 | 1-2-6-9-10-13-14 | `total < 0` | **inalcançável** pela API pública (EST-07); exercitado só com *stub* |

**Laço (teste de ciclos):** zero iterações (P1/CT10), uma (P2/CT11) e várias (CT20, 3 iterações; CT21/CT22, 2 iterações).

**Condições (`vip && subtotal > 100`):** (F, —) em CT11, (V, F) em CT13 com o limite exato 100 e (V, V) em CT14. Em (F, —) a 2ª condição não é avaliada por causa do curto-circuito.

### Caminhos que dependem de condições difíceis de induzir (2.6)

| Caminho | Dificuldade | Estratégia usada / recomendada |
|---|---|---|
| **P8** (`total < 0`) | Impossível pela API: subtotal e acréscimo são sempre `>= 0` | **Stub por subclasse** que sobrescreve `calcularAcrescimo` para retornar −100 (CT17). Em projeto real: Mockito `spy`/`doReturn`. |
| **P6/P7/C5** (exceções) | Exigem `null`, valor que integrações reais produzem em JSON incompleto | Entradas `null` diretas. Em integração: *fakes* de repositório/requisição que devolvem campos nulos. |
| **Interação + estado** (CT18/CT19) | Depende da **ordem** das chamadas na mesma instância | Teste com sequência controlada (pedido válido seguido de inválido). |
| Concorrência (EST-16) | Não determinística | Teste de estresse com `ExecutorService` (RT29). Ferramentas como jcstress em cenário real. |
| Overflow para `Infinity` | Exige valores extremos | Entrada `Double.POSITIVE_INFINITY` / `Double.MAX_VALUE` (CT23). |

**Como o caminho percorrido é comprovado:** `testes/original/ProcessadorPedidosRastreado.java` é uma **cópia instrumentada** com a mesma lógica do original e marcações dos nós. Cada teste roda o original, para obter o resultado observado, e a cópia, para obter o caminho, e compara o caminho com o esperado. O original não foi tocado.

---

## 7. Matriz de casos de teste e resultados

**Convenção do resultado esperado:** é o comportamento **correto segundo a regra de negócio**, e não o que o código faz. Por isso os testes do legado que **falham** demonstram defeitos (regra 3.7). As saídas completas e reproduzíveis estão em `evidencias/02_…` e `evidencias/04_…`. Pré-condição padrão: **objeto novo** (`aprovado = false`, `ultimoTotal = 0`).

### 7.1 Código original — 23 casos: 13 passaram, 10 falharam (10 defeitos demonstrados)

**Captura da execução** (`testes/executar_testes.sh`, saída completa em `evidencias/02_saida_testes_original.txt`):

![Execução dos testes do original](evidencias/capturas/01_testes_original.png)


| ID | Método | Caminho | Entrada | Esperado | Observado | Situação |
|---|---|---|---|---|---|---|
| CT01 | calcularAcrescimo | C1 | `"PIX"`, 200, 1 | 0.0 | 0.0 | PASSOU |
| CT02 | calcularAcrescimo | C2 | `"CREDITO"`, 200, 3 | 16.0 | 16.0 | PASSOU |
| CT03 | calcularAcrescimo | C3 | `"CREDITO"`, 200, 1 | 6.0 | 6.0 | PASSOU |
| CT04 | calcularAcrescimo | C4 | `"BOLETO"`, 200, 1 | 0.0 | 0.0 | PASSOU |
| CT05 | calcularAcrescimo | C5 | `null`, 200, 1 | NullPointerException | NullPointerException | PASSOU |
| CT06 | calcularAcrescimo | C2 (limite) | `"CREDITO"`, 100, **2** | 8.0 | 8.0 | PASSOU |
| CT07 | calcularAcrescimo | C3 | `"CREDITO"`, 100, **0** | rejeitar | 3.0 | **FALHOU** — EST-08 |
| CT08 | calcularAcrescimo | C4 | `"credito"`, 100, 3 | 8.0 ou rejeitar | 0.0 | **FALHOU** — EST-09 |
| CT09 | calcularAcrescimo | C2 | `"CREDITO"`, **−100**, 3 | rejeitar | −8.0 | **FALHOU** — EST-13 |
| CT10 | processar | P1 (0 iter.) | `{}`, PIX, F, 1 | false (vazio) | true; total=0.0 | **FALHOU** — EST-06 |
| CT11 | processar | P2 (1 iter.) | `{50}`, PIX, F, 1 | true; 50.0 | true; 50.0 | PASSOU |
| CT12 | processar | P3 | `{-10}`, PIX, F, 1 | false | true; total=0.0 | **FALHOU** — EST-05 |
| CT13 | processar | P4 (limite) | `{100}`, PIX, **V**, 1 | true; 100.0 | true; 100.0 | PASSOU |
| CT14 | processar | P5 | `{150}`, PIX, V, 1 | true; 135.0 | true; 135.0 | PASSOU |
| CT15 | processar | P6 | `null`, PIX, F, 1 | false | false | PASSOU¹ |
| CT16 | processar | P7 | `{}`, `null`, F, 1 | false | false | PASSOU¹ |
| CT17 | processar | P8 | `{}` + **stub** (acréscimo −100) | false; total 0.0 | false; total 0.0 | PASSOU |
| CT18 | processar ×2 | P2 → P6 | 1ª `{50}`; 2ª `precos=null` | **false** | **true**; ultimoTotal=50.0 | **FALHOU** — EST-01/02 (crítico) |
| CT19 | processar → calcularAcrescimo | P2 → P7 (C5) | 1ª `{50}`; 2ª `{999}`, `null` | **false** | **true**; ultimoTotal=50.0 | **FALHOU** — EST-02/04 (crítico) |
| CT20 | processar | laço 3 iter. | `{40,60,20}`, CREDITO, V, 3 | true; 116.64 | true; 116.64 | PASSOU |
| CT21 | processar | laço 2 iter. | `{0.1, 0.2}`, PIX, F, 1 | true; 0.3 | true; 0.30000000000000004 | **FALHOU** — EST-10 |
| CT22 | processar | P3+P2 | `{NaN, 50}`, PIX, F, 1 | false | true; 50.0 | **FALHOU** — EST-05 |
| CT23 | processar | P2 | `{+Infinity}`, PIX, F, 1 | false | true; Infinity | **FALHOU** — EST-05 |

¹ CT15 e CT16 passam **só porque o objeto é novo**. Repetidos após um pedido aprovado (CT18 e CT19), retornam `true`.

Os 13 caminhos básicos (C1–C5 e P1–P8) tiveram o **caminho percorrido confirmado** pela cópia instrumentada (coluna "percorrido" em `evidencias/02_saida_testes_original.txt`).

### 7.2 Versão revisada — 29 casos: 29 passaram

**Captura da execução** (saída completa em `evidencias/04_saida_testes_revisado.txt`):

![Execução dos testes do revisado](evidencias/capturas/02_testes_revisado.png)


| ID | Corresponde a | Entrada | Esperado | Observado | Situação |
|---|---|---|---|---|---|
| RT01–RT03, RT06 | CT01–03, CT06 | mesmas | 0.0 / 16.0 / 6.0 / 8.0 | idem | PASSOU |
| RT04 | CT04 | `"BOLETO"` | PedidoInvalidoException | "Forma de pagamento nao suportada: 'BOLETO'…" | PASSOU (mudança intencional) |
| RT05 | CT05 | `null` | PedidoInvalidoException | "Forma de pagamento nao informada." | PASSOU |
| RT07 | CT07 | parcelas = 0 | PedidoInvalidoException | "Numero de parcelas deve ser >= 1…" | PASSOU |
| RT08 | CT08 | `"credito"`, 3 | 8.0 | 8.0 | PASSOU |
| RT09 | CT09 | subtotal −100 | PedidoInvalidoException | "Valor-base … deve ser >= 0" | PASSOU |
| RT10 | CT10 | `{}` | REPROVADO | "Pedido sem itens." | PASSOU |
| RT11 | CT11 | `{50}` | APROVADO 50.00 | APROVADO 50.00 | PASSOU |
| RT12 | CT12 | `{-10}` | REPROVADO | "Preco do item 0 e negativo: -10.0" | PASSOU |
| RT13 / RT14 | CT13 / CT14 | `{100}` / `{150}` VIP | 100.00 / 135.00 | idem | PASSOU |
| RT15 / RT16 | CT15 / CT16 | `null` precos / pagamento | REPROVADO com motivo | idem | PASSOU |
| RT17 | novo | CREDITO 12 parcelas | APROVADO 108.00 | idem | PASSOU |
| RT18 | CT18 | válido → `precos=null` | REPROVADO; ultimoTotal=50.00 | idem | PASSOU |
| RT19 | CT19 | válido → `pagamento=null` | REPROVADO; ultimoTotal=50.00 | idem | PASSOU |
| RT20 | CT20 | `{40,60,20}` CREDITO VIP 3x | 116.64 | 116.64 | PASSOU |
| RT21 | CT21 | `{0.1, 0.2}` | **0.30** | **0.30** | PASSOU |
| RT22 / RT23 | CT22 / CT23 | NaN / Infinity | REPROVADO | "…nao e um numero finito…" | PASSOU |
| RT24 | novo | CREDITO 13 parcelas | REPROVADO | "Maximo de 12 parcelas…" | PASSOU |
| RT25 | novo | PIX 2 parcelas | REPROVADO | "PIX nao admite parcelamento…" | PASSOU |
| RT26 | novo (limite VIP) | `{100.01}` VIP | 90.01 | 90.01 | PASSOU |
| RT27 | novo | `{10.005}` | REPROVADO | "…mais de 2 casas decimais…" | PASSOU |
| RT28 | novo | `{0.0, 30.0}` | APROVADO 30.00 | idem | PASSOU |
| RT29 | concorrência | 8 threads × 2000 chamadas, instância compartilhada | 0 resultados trocados | 0 | PASSOU |

**Testes que comprovam as correções:** RT18 e RT19 (crítico), RT10, RT12, RT22 e RT23 (validação de preços), RT04, RT05 e RT08 (forma de pagamento), RT07, RT24 e RT25 (parcelas), RT09 (subtotal negativo), RT21 (precisão monetária) e RT29 (estado/concorrência).

---

## 8. Correções implementadas e comparação antes/depois

### Principais correções (código em `revisado/`, com marcas `[EST-xx]` nos comentários)

| Defeito | Correção |
|---|---|
| EST-01 / EST-02 (catch vazio + estado reaproveitado) | `processar` devolve um `ResultadoPedido` **por chamada**. Só `PedidoInvalidoException` é capturada, e ela vira reprovação **com motivo**. Qualquer outra exceção propaga. O atributo `aprovado` deixou de existir. |
| EST-03 / EST-04 / EST-09 | `precos` e `pagamento` são validados antes de qualquer cálculo. O pagamento é convertido para o enum `FormaPagamento` (sem diferenciar maiúsculas de minúsculas), e formas desconhecidas são rejeitadas. |
| EST-05 / EST-06 | Rejeita preço negativo, NaN, infinito e com mais de 2 casas, informando o índice do item. Rejeita pedido sem itens. |
| EST-07 | `if (total >= 0)` removido (era código morto). |
| EST-08 / EST-13 | Parcelas entre 1 e 12, PIX só à vista. Valor-base do acréscimo `>= 0`. |
| EST-10 / EST-11 / EST-12 | `BigDecimal` com 2 casas (HALF_UP), constantes nomeadas e `switch` expression sem atribuições redundantes. |
| EST-14 / EST-15 / EST-17 | Javadoc com regras e premissas. Métodos privados de responsabilidade única (`somarItens`, `converterPreco`, `calcularDescontoVip`, `validarParcelas`). Comentário enganoso removido. |
| EST-16 / EST-18 | Métodos `synchronized` (atualização atômica) e classe `final`. |

**Premissas novas (decisões de projeto, ajustáveis nas constantes):** a forma `BOLETO`/desconhecida passou a ser rejeitada em vez de cobrada com 0%; o máximo é de 12 parcelas; PIX não é parcelável; preços têm no máximo 2 casas. Itens com preço 0 (brindes) continuam aceitos. As regras originais (desconto VIP > 100 antes do acréscimo; 3% / 8%) foram **mantidas**.

**Compatibilidade:** `processar` agora retorna `ResultadoPedido` (com `aprovado()`, `total()` e `motivo()`) no lugar de `boolean`, e `getUltimoTotal()` retorna `BigDecimal`. Existe uma sobrecarga `calcularAcrescimo(String, double, int)` com a assinatura original.

### Comparação antes × depois

| Critério | Original | Revisado |
|---|---|---|
| **Segurança** | `"credito"` burla a taxa; pedido inválido aprovado após um válido; `Infinity` aceito | Forma validada por enum; cada pedido avaliado isoladamente; valores não finitos rejeitados |
| **Confiabilidade** | Retorno depende do histórico da instância; estado não atômico | Resultado imutável por chamada; estado sincronizado (RT29: 0 inconsistências em 16 000 chamadas) |
| **Tratamento de erros** | `catch (RuntimeException)` vazio, sem mensagem | Exceção de negócio específica → reprovação com motivo; bugs propagam |
| **Precisão** | `double` (0.1 + 0.2 ≠ 0.3) | `BigDecimal`, 2 casas |
| **Legibilidade** | Números mágicos, sem documentação, método com 5 responsabilidades | Constantes nomeadas, Javadoc, métodos pequenos |
| **Testes** | 10 de 23 casos falham (defeitos) | 29 de 29 passam |

### Mudança de complexidade ciclomática

Para comparar de forma justa, apliquei ao revisado **a mesma convenção do original** (seção 4): cada condição simples de `&&`/`||` conta como uma decisão, assim como cada `if`, `for`, `case` e ternário. Também conta como decisão cada chamada que pode lançar exceção relevante, seja para o `catch`, seja para fora do método.

| Método | V(G) original | V(G) revisado | Decisões consideradas |
|---|---|---|---|
| `processar` | **8** | **5** | 4 chamadas que podem lançar `PedidoInvalidoException` para o `catch` (`deTexto`, `validarParcelas`, `somarItens`, `calcularAcrescimo`) |
| `calcularAcrescimo(FormaPagamento, …)` | **5** | **7** | `forma == null`; `base == null`; `base < 0`; exceção de `validarParcelas`; `switch` (2 ramos); ternário `parcelas > 1` |
| `calcularAcrescimo(String, double, int)` (compatibilidade) | — | 4 | `!isFinite`; exceção de `deTexto`; exceção da chamada interna |
| `somarItens` | — | 5 | `null`; vazio; `for`; exceção de `converterPreco` |
| `converterPreco` | — | 4 | não finito; negativo; mais de 2 casas |
| `calcularDescontoVip` | — | 3 | `vip`; `subtotal > 100` |
| `validarParcelas` | — | 5 | `< 1`; `PIX`; `≠ 1`; `> 12` |
| `FormaPagamento.deTexto` | — | 5 | `null`; vazio; `for`; `equals` |
| Construtor de `ResultadoPedido` | — | 8 | 4 `requireNonNull`; `!aprovado`; `motivo == null`; `motivo` vazio |
| **Soma** | **13** | **46** | |

A complexidade **total aumentou bastante**, porque o original simplesmente não validava nada e cada validação nova é uma decisão a mais. O que melhorou foi a **distribuição**:
- **`processar`**, o método com estado e com o defeito crítico, caiu de **8 para 5** e agora só orquestra.
- **O maior valor da classe (8)** está agora num construtor de invariantes, sem laço nem estado, cujos caminhos são triviais de testar.
- **Cada método tem uma única responsabilidade**, então os caminhos de cada um podem ser testados isoladamente.

Isso confirma o que o enunciado aponta: é possível melhorar o código sem reduzir V(G).

---

## 9. Limitações

- **Grafos e caminhos foram feitos apenas para o original**, como pede a regra 3.1. Para o revisado, V(G) foi obtido por contagem de decisões, sem diagrama.
- **Sem JUnit/Maven:** optou-se por um mini-framework (`MiniTeste`) para rodar com o JDK puro, sem baixar dependências. Os testes são repetíveis e determinísticos, exceto o RT29, que é um teste de estresse de concorrência. Eles não geram relatório de cobertura (JaCoCo). A cobertura de caminhos foi comprovada pela cópia instrumentada.
- **As capturas em `evidencias/capturas/`** foram geradas como imagem a partir da saída real do terminal; o conteúdo de texto é idêntico aos logs `.txt` da mesma pasta. Ao rodar `testes/executar_testes.sh`/`.bat`, os logs são regravados.
- **A cópia instrumentada** reescreve o `for` como `while` equivalente para marcar o nó da condição a cada avaliação. A lógica é a mesma, e os resultados observados vêm sempre do original intacto.
- **P8 só é exercitável com test double.** Ele prova o comportamento do ramo, não que o ramo seja alcançável em produção.
- **RT29 (concorrência)** é um teste de estresse: um resultado verde reduz o risco, mas não prova ausência de condição de corrida.
- As **premissas novas** (12 parcelas, PIX à vista, 2 casas, rejeição de formas desconhecidas) não constam no enunciado e precisariam de validação com o "negócio".
- O modelo oficial tem só 5 colunas (ID, item, status, artefato, correções). Os campos que o enunciado exige e o modelo não tem foram acrescentados à direita, sem alterar as colunas originais.

---

## 10. Conclusão e referências

A análise estrutural mostrou que o legado, apesar de pequeno (V(G) = 5 e 8), contém um **defeito crítico que nenhum teste de caminho isolado revela**: CT15 e CT16 passam, mas a mesma entrada após um pedido aprovado (CT18 e CT19) retorna `true`. O defeito só aparece ao combinar a análise do fluxo excepcional (arestas 2→12 e 9→12) com o estado dos atributos. A análise também revelou um ramo morto (P8), detectável apenas pelo grafo, e falhas de validação de borda que os casos limite expuseram. A versão revisada corrige todos os itens de severidade crítica, alta e média dentro do escopo da classe, sem capturas vazias, e passa em 29 de 29 testes.

**Referências**
- Material da aula 10: *Testes de Caixa Branca* — UX/UI e Testes de Software, Facens.
- McCABE, T. J. A Complexity Measure. *IEEE Transactions on Software Engineering*, SE-2(4), 1976.
- PRESSMAN, R. S.; MAXIM, B. R. *Engenharia de Software: uma abordagem profissional*. 8. ed. AMGH, 2016 (cap. de teste de caminho básico).
- Oracle. *Java SE 17 — BigDecimal* e *The Java Language Specification, §14.11 (switch)*.
