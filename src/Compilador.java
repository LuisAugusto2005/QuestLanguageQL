import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java_cup.runtime.Symbol;

/**
 * Programa principal: analisa um arquivo .quest nas três fases.
 *   java -cp "out;lib/java-cup-runtime-11b.jar" Compilador exemplos/valido1.quest
 *
 * Integração: o Parser (CUP) pede um token por vez ao Lexer (JFlex) pela interface Scanner,
 * monta a árvore com as ações da gramática e, se não houver erro sintático, a árvore passa
 * pela análise semântica, que preenche a tabela de símbolos.
 */
public class Compilador {

    /** Tudo o que a análise produziu. */
    public record Analise(List<Token> tokens, No.Programa arvore, TabelaSimbolos tabela,
                          Diagnosticos diag, boolean semanticaExecutada) {}

    public static Analise analisar(String fonte) {
        Diagnosticos diag = new Diagnosticos();
        Lexer lexer = new Lexer(new StringReader(fonte), diag);
        Parser parser = new Parser(lexer, diag);

        // 1 + 2) léxica e sintática juntas: o parser chama lexer.next_token() quando precisa de um token
        No.Programa arvore = null;
        try {
            Symbol resultado = parser.parse();
            if (!parser.abortado && resultado != null && resultado.value instanceof No.Programa p) arvore = p;
        } catch (Exception e) {
            diag.sintatico(0, 0, "falha inesperada no parser: " + e);
        }
        lexer.lerAteOFim(); // se o parser parou no meio, lê o resto para listar todos os tokens e erros léxicos

        // 3) semântica: só faz sentido numa árvore sem erros sintáticos
        TabelaSimbolos tabela = new TabelaSimbolos();
        boolean semantica = arvore != null && diag.contar(Diagnosticos.Fase.SINTATICO) == 0;
        if (semantica) new AnalisadorSemantico(tabela, diag).analisar(arvore);

        return new Analise(lexer.tokens, arvore, tabela, diag, semantica);
    }

    public static void main(String[] args) throws IOException {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        if (args.length == 0) {
            System.out.println("Uso: run.bat <arquivo.quest>    (ex.: run.bat exemplos\\valido1.quest)");
            return;
        }
        String fonte = Files.readString(Path.of(args[0]), StandardCharsets.UTF_8).replace("﻿", "");
        Analise a = analisar(fonte);

        titulo("CÓDIGO-FONTE: " + args[0]);
        String[] linhas = fonte.split("\r?\n", -1);
        for (int i = 0; i < linhas.length; i++) System.out.printf("%4d | %s%n", i + 1, linhas[i]);

        titulo("1) ANÁLISE LÉXICA: " + a.tokens().size() + " tokens");
        List<String[]> tabelaTokens = new ArrayList<>();
        tabelaTokens.add(new String[] {"linha:col", "token", "lexema"});
        for (Token t : a.tokens()) tabelaTokens.add(new String[] {t.linha() + ":" + t.coluna(), t.tipo(), t.texto()});
        System.out.print(TabelaTexto.formatar(tabelaTokens));

        titulo("2) ANÁLISE SINTÁTICA: árvore sintática");
        if (a.arvore() == null) {
            System.out.println("  Árvore não construída: o parser não conseguiu se recuperar de um erro sintático.");
        } else {
            if (a.diag().contar(Diagnosticos.Fase.SINTATICO) > 0)
                System.out.println("  (árvore parcial: os comandos com erro sintático foram descartados)");
            if (a.semanticaExecutada())
                System.out.println("  (cada expressão mostra o tipo calculado na análise semântica depois do ':')");
            System.out.print(a.arvore().desenhar().indent(2));
        }

        titulo("3) ANÁLISE SEMÂNTICA: tabela de símbolos");
        if (a.semanticaExecutada()) System.out.print(a.tabela().formatar());
        else System.out.println("  Não executada: a análise semântica precisa de uma árvore sem erros sintáticos.");

        titulo("4) ERROS E AVISOS");
        for (Diagnosticos.Fase fase : Diagnosticos.Fase.values()) {
            List<Diagnosticos.Mensagem> ms = a.diag().da(fase);
            System.out.println("  " + fase.titulo + " (" + ms.size() + ")" + (ms.isEmpty() ? ": nenhum" : ":"));
            for (Diagnosticos.Mensagem m : ms) System.out.println("    " + m);
        }

        System.out.println();
        int erros = a.diag().totalErros();
        int avisos = a.diag().contar(Diagnosticos.Fase.AVISO);
        if (erros == 0) {
            System.out.println("RESULTADO: QUEST COMPLETA! Programa válido"
                    + (avisos > 0 ? " (" + avisos + " aviso(s))." : "."));
        } else {
            System.out.printf("RESULTADO: GAME OVER... %d erro(s): %d léxico(s), %d sintático(s), %d semântico(s).%n",
                    erros, a.diag().contar(Diagnosticos.Fase.LEXICO), a.diag().contar(Diagnosticos.Fase.SINTATICO),
                    a.diag().contar(Diagnosticos.Fase.SEMANTICO));
        }
        System.exit(erros == 0 ? 0 : 1);
    }

    private static void titulo(String texto) {
        System.out.println();
        System.out.println("=".repeat(70));
        System.out.println(texto);
        System.out.println("=".repeat(70));
    }
}
