# Quest — uma mini-linguagem com cara de JRPG ヾ(≧▽≦*)o

![Java 17](https://img.shields.io/badge/Java-17-orange)
![JFlex 1.9.1](https://img.shields.io/badge/JFlex-1.9.1-blue)
![CUP 0.11b](https://img.shields.io/badge/CUP-0.11b-blue)
![Testes](https://img.shields.io/badge/testes-45%20passando-brightgreen)

Analisador **léxico, sintático e semântico** para a **Quest**, uma linguagem de brinquedo em que
declarar variável é *equipar*, o `if` é um *encontro* e o `while` é... *farmar XP*.

Trabalho da disciplina de Compiladores: o léxico é gerado com **JFlex**, o sintático com **CUP**
(LALR(1)) e o semântico verifica escopo e tipos sobre a árvore sintática.

```
quest BatalhaSlime {
    equip hp vidaSlime = 45;
    equip flag venceu = defeat;

    grind (vidaSlime > 0) {
        vidaSlime = vidaSlime - 12;
    }

    encounter (vidaSlime <= 0) {
        venceu = victory;
        say "O Slime foi derrotado!";
    } flee {
        say "GAME OVER";
    }

    say venceu;
}
```

## A linguagem

| Quest | Equivale a | Para que serve |
|---|---|---|
| `quest Nome { ... }` | programa | o programa inteiro; o bloco é o escopo global |
| `equip tipo nome = valor;` | declaração | declara uma variável (o valor inicial é opcional) |
| `hp` | `int` | número inteiro (pontos de vida) |
| `flag` | `boolean` | valor lógico (as *flags* de evento dos jogos) |
| `scroll` | `string` | texto (um pergaminho) |
| `victory` / `defeat` | `true` / `false` | os dois valores de `flag` |
| `encounter (c) { } flee { }` | `if` / `else` | condicional; `flee encounter` encadeia um *else-if* |
| `grind (c) { }` | `while` | laço de repetição |
| `say expr;` | `print` | mostra um valor na tela |

**Operadores:** `+ - * / %`, `== != < <= > >=`, `&& || !` e `-` unário.
O `+` também junta textos quando um dos lados é `scroll`. Comentários começam com `//`.

**Regras que o analisador verifica:**

- ❌ variável usada sem ter sido declarada, ou fora do bloco onde foi declarada
- ❌ variável declarada duas vezes no mesmo escopo
- ❌ tipo errado em declaração e atribuição (`equip hp vida = "cem";`)
- ❌ operador com tipos que ele não aceita (`victory * 2`)
- ❌ condição de `encounter`/`grind` que não é `flag`
- ❌ divisão por zero escrita no código
- ⚠️ avisos: variável usada antes de receber valor, variável nunca usada, variável que esconde outra de fora

## Como rodar

Você só precisa do **Java 17 ou mais novo**. O JFlex e o CUP já estão na pasta `lib/`.

**Windows:**

```bat
run.bat exemplos\valido1.quest     :: analisa um arquivo
testes.bat                         :: roda os 45 testes automáticos
```

Os dois scripts chamam o `compilar.bat`, que gera o léxico e o sintático e compila tudo.

**Linux / macOS:** os mesmos comandos do `compilar.bat`, com `:` no lugar de `;` no classpath:

```sh
java -cp lib/java-cup-11b.jar java_cup.Main -destdir src -parser Parser -symbols sym -expect 0 src/Parser.cup
java -cp "lib/jflex-1.9.1.jar:lib/java-cup-runtime-11b.jar" jflex.Main -q --nobak -d src src/Lexer.flex
mkdir -p out && javac -encoding UTF-8 -cp lib/java-cup-runtime-11b.jar -d out src/*.java

java -cp "out:lib/java-cup-runtime-11b.jar" Compilador exemplos/valido1.quest
java -cp "out:lib/java-cup-runtime-11b.jar" Testes
```

## O que aparece na saída

Para cada arquivo, o analisador mostra quatro seções: **tokens**, **árvore sintática**,
**tabela de símbolos** e **erros por fase**, todos com linha e coluna.
Saída real para `quest Q { equip hp x = 2 + 3 * 4; say x; }`:

```
2) ANÁLISE SINTÁTICA: árvore sintática
  Programa (quest Q)  [1:7]
  └── corpo: Bloco  [1:9]
      ├── Declaração (equip hp x)  [1:20]
      │   └── valor: Operação + : hp  [1:26]
      │       ├── Número 2 : hp  [1:24]
      │       └── Operação * : hp  [1:30]
      │           ├── Número 3 : hp  [1:28]
      │           └── Número 4 : hp  [1:32]
      └── Escreva (say)  [1:35]
          └── valor: Variável x : hp  [1:39]

3) ANÁLISE SEMÂNTICA: tabela de símbolos
  #  nome  categoria  tipo  escopo  nível  declarado em  inicializada  usos
  1  Q     programa   -     global  0      1:7           -             -
  2  x     variável   hp    global  0      1:20          sim           1

RESULTADO: QUEST COMPLETA! Programa válido.
```

E quando algo dá errado (`exemplos/invalido_semantico.quest`):

```
  Erros semânticos (9):
    linha 5, coluna 14: 'vida' já foi declarado neste escopo (em 3:14)
    linha 6, coluna 12: a variável 'vida' é hp, mas recebeu um valor scroll
    linha 7, coluna 5: a variável 'mana' não foi declarada (ou não existe neste escopo)
    linha 8, coluna 16: a condição do encounter precisa ser flag, mas é hp
    ...
  Avisos (3):
    linha 15, coluna 9: a variável 'nome' é usada antes de receber um valor
    ...

RESULTADO: GAME OVER... 9 erro(s): 0 léxico(s), 0 sintático(s), 9 semântico(s).
```

Os erros sintáticos dizem o que era esperado, e o parser se recupera para achar vários erros de uma vez:

```
linha 4, coluna 5: encontrei 'equip', mas esperava um destes: ';', '+', '-', '*', '/', ...
linha 5, coluna 19: encontrei '*', mas esperava uma expressão
```

## Como funciona

```
 código .quest ──► Lexer (JFlex) ──tokens──► Parser (CUP) ──árvore──► Analisador semântico ──► saída
                        │                         │                          │
                        └─────────────── Diagnosticos (erros e avisos) ───────┘
```

- O `Lexer.flex` usa a opção `%cup`: o parser pede um token por vez ao lexer, e os dois usam os
  códigos de token do `sym.java` gerado pelo CUP.
- As ações do `Parser.cup` montam a árvore sintática. A gramática é LALR(1) e tem **0 conflitos**
  (90 estados).
- O analisador semântico percorre a árvore com uma tabela de símbolos em **pilha de escopos**,
  calcula o tipo de cada expressão e aplica as regras acima.

## Estrutura

```
├── src/
│   ├── Lexer.flex                 especificação léxica (JFlex)
│   ├── Parser.cup                 gramática e ações (CUP)
│   ├── AnalisadorSemantico.java   regras de escopo e tipos
│   ├── TabelaSimbolos.java        tabela de símbolos com pilha de escopos
│   ├── No.java                    nós da árvore sintática
│   ├── Compilador.java            programa principal
│   ├── Testes.java                45 testes automáticos
│   └── ...                        Lexer.java, Parser.java e sym.java são gerados
├── exemplos/                      2 programas válidos e 3 com erros (léxico, sintático, semântico)
├── lib/                           JFlex 1.9.1 e CUP 0.11b
├── compilar.bat · run.bat · testes.bat
└── Relatorio.pdf                  relatório completo do trabalho
```

Feito por **Luis Augusto Marques Costa**.
