/* Analisador léxico da linguagem Quest (uma mini-linguagem com cara de JRPG).
   O JFlex gera o Lexer.java a partir deste arquivo.
   Com a opção %cup, o Lexer implementa a interface Scanner do CUP e entrega
   os tokens direto para o Parser, usando os códigos definidos em sym.java. */

import java_cup.runtime.Symbol;
import java.util.ArrayList;
import java.util.List;

%%

%class Lexer
%cup
%unicode
%line
%column

%{
  /** Todos os tokens lidos, na ordem, para mostrar na saída. */
  public final List<Token> tokens = new ArrayList<>();

  private Diagnosticos diag;
  private boolean fimLido = false;

  public Lexer(java.io.Reader entrada, Diagnosticos diag) {
    this(entrada);
    this.diag = diag;
  }

  /** Cria o token que vai para o parser. left = linha e right = coluna (contando a partir de 1). */
  private Symbol token(int tipo, Object valor) {
    int linha = yyline + 1, coluna = yycolumn + 1;
    tokens.add(new Token(Tokens.tipo(tipo), yytext(), linha, coluna));
    return new Symbol(tipo, linha, coluna, valor);
  }

  private Symbol token(int tipo) {
    return token(tipo, null);
  }

  private void erro(String mensagem) {
    diag.lexico(yyline + 1, yycolumn + 1, mensagem);
  }

  /** Se o parser parou antes do fim, lê o resto do arquivo para listar todos os tokens e erros léxicos. */
  public void lerAteOFim() {
    try {
      while (!fimLido) next_token();
    } catch (java.io.IOException e) {
      throw new java.io.UncheckedIOException(e);
    }
  }
%}

%eofval{
  if (!fimLido) tokens.add(new Token("EOF", "$", yyline + 1, yycolumn + 1));
  fimLido = true;
  return new Symbol(sym.EOF, yyline + 1, yycolumn + 1);
%eofval}

DIGITO = [0-9]
LETRA  = [A-Za-z_]
ID     = {LETRA} ({LETRA} | {DIGITO})*

%%

[ \t\r\n\f]+      { /* espaços são ignorados */ }
"//" [^\r\n]*     { /* comentários são ignorados */ }

/* palavras reservadas (vêm antes de ID: em caso de empate, vale a primeira regra) */
"quest"           { return token(sym.QUEST); }
"equip"           { return token(sym.EQUIP); }
"hp"              { return token(sym.HP); }
"flag"            { return token(sym.FLAG); }
"scroll"          { return token(sym.SCROLL); }
"encounter"       { return token(sym.ENCOUNTER); }
"flee"            { return token(sym.FLEE); }
"grind"           { return token(sym.GRIND); }
"say"             { return token(sym.SAY); }
"victory"         { return token(sym.VICTORY); }
"defeat"          { return token(sym.DEFEAT); }

/* operadores */
"=="              { return token(sym.IGUAL); }
"!="              { return token(sym.DIFERENTE); }
"<="              { return token(sym.MENOR_IGUAL); }
">="              { return token(sym.MAIOR_IGUAL); }
"<"               { return token(sym.MENOR); }
">"               { return token(sym.MAIOR); }
"&&"              { return token(sym.E_LOGICO); }
"||"              { return token(sym.OU_LOGICO); }
"!"               { return token(sym.NAO); }
"="               { return token(sym.ATRIB); }
"+"               { return token(sym.MAIS); }
"-"               { return token(sym.MENOS); }
"*"               { return token(sym.VEZES); }
"/"               { return token(sym.DIVIDE); }
"%"               { return token(sym.RESTO); }

/* delimitadores */
"("               { return token(sym.ABRE_PAR); }
")"               { return token(sym.FECHA_PAR); }
"{"               { return token(sym.ABRE_CHAVE); }
"}"               { return token(sym.FECHA_CHAVE); }
";"               { return token(sym.PONTO_VIRGULA); }

/* valores */
{DIGITO}+         { try {
                      return token(sym.NUM, Integer.valueOf(yytext()));
                    } catch (NumberFormatException e) {
                      erro("o número " + yytext() + " é grande demais (o máximo é " + Integer.MAX_VALUE + ")");
                      return token(sym.NUM, 0);
                    } }
{ID}              { return token(sym.ID, yytext()); }
\" [^\"\r\n]* \"  { return token(sym.TEXTO, yytext().substring(1, yylength() - 1)); }
\" [^\"\r\n]*     { erro("texto sem aspas de fechamento: " + yytext());
                    return token(sym.TEXTO, yytext().substring(1)); }

/* erros léxicos: o caractere é reportado e descartado, e a leitura continua */
"&" | "|"         { erro("'" + yytext() + "' sozinho não existe; o operador lógico é '" + yytext() + yytext() + "'"); }
[^]               { erro("caractere '" + yytext() + "' não reconhecido"); }
