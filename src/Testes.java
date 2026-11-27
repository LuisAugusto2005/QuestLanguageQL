import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Testes automáticos. Cada teste analisa um pequeno programa e confere:
 *   valido(...)  -> nenhum erro em nenhuma fase
 *   erro(...)    -> existe um erro daquela fase, naquela linha:coluna, com aquele trecho na mensagem
 *   aviso(...)   -> o programa é válido, mas gera aquele aviso
 */
public class Testes {

    static int total = 0, falhas = 0;

    public static void main(String[] args) {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));

        secao("PROGRAMAS VÁLIDOS");
        valido("programa vazio", "quest Vazia { }");
        valido("declarações dos três tipos", """
                quest T {
                    equip hp vida = 100;
                    equip flag vivo = victory;
                    equip scroll nome = "Cloud";
                    say nome; say vida; say vivo;
                }""");
        valido("precedência: * antes de +, parênteses", """
                quest T { equip hp x = 2 + 3 * 4 - (10 - 6) / 2 % 3; say x; }""");
        valido("encounter / flee encounter / flee", """
                quest T {
                    equip hp mp = 5;
                    encounter (mp > 10) { say "forte"; }
                    flee encounter (mp > 3) { say "médio"; }
                    flee { say "fraco"; }
                }""");
        valido("grind com contador", """
                quest T {
                    equip hp xp = 0;
                    grind (xp < 100) { xp = xp + 10; }
                }""");
        valido("operadores lógicos e unários", """
                quest T {
                    equip hp a = 1;
                    equip flag f = !(a > 2) && (a == 1 || -a != 3);
                    say f;
                }""");
        valido("scroll + outros tipos junta textos", """
                quest T { equip hp lv = 99; equip scroll s = "Lv " + lv + " " + victory; say s; }""");
        valido("mesmo nome em dois blocos irmãos", """
                quest T {
                    { equip hp a = 1; say a; }
                    { equip hp a = 2; say a; }
                }""");
        valido("comentários e símbolos dentro de texto", """
                // comentário com { ( @ # ;
                quest T { say "chaves { } e @ # dentro do texto"; } // fim""");

        secao("ERROS LÉXICOS");
        erro("caractere inválido '@'", "quest T { equip hp x = 1; @ say x; }", Diagnosticos.Fase.LEXICO, 1, 27, "'@'");
        erro("texto sem aspas de fechamento", "quest T {\n  say \"olá;\n}", Diagnosticos.Fase.LEXICO, 2, 7, "aspas");
        erro("número grande demais", "quest T { equip hp x = 3000000000; say x; }", Diagnosticos.Fase.LEXICO, 1, 24, "grande demais");
        erro("'&' sozinho", "quest T { equip flag f = victory & defeat; }", Diagnosticos.Fase.LEXICO, 1, 34, "'&&'");
        erro("acento em identificador", "quest T { equip hp poção = 1; }", Diagnosticos.Fase.LEXICO, 1, 22, "'ç'");

        secao("ERROS SINTÁTICOS");
        erro("falta ';'", "quest T {\n  equip hp x = 1\n  say x;\n}", Diagnosticos.Fase.SINTATICO, 3, 3, "';'");
        erro("falta ')' no encounter", "quest T {\n  encounter (victory { say 1; }\n}", Diagnosticos.Fase.SINTATICO, 2, 22, "')'");
        erro("falta '}' no fim", "quest T {\n  say 1;\n", Diagnosticos.Fase.SINTATICO, 3, 1, "fim do arquivo");
        erro("programa sem 'quest'", "equip hp x = 1;", Diagnosticos.Fase.SINTATICO, 1, 1, "'quest'");
        erro("declaração sem nome", "quest T { equip hp = 5; }", Diagnosticos.Fase.SINTATICO, 1, 20, "identificador");
        erro("tipo inexistente", "quest T { equip int x = 5; }", Diagnosticos.Fase.SINTATICO, 1, 17, "'hp'");
        erro("operador sem operando", "quest T { say 1 + ; }", Diagnosticos.Fase.SINTATICO, 1, 19, "expressão");
        erro("comparações encadeadas (a < b < c)", "quest T { say 1 < 2 < 3; }", Diagnosticos.Fase.SINTATICO, 1, 21, "'<'");
        erro("flee sem encounter", "quest T { flee { } }", Diagnosticos.Fase.SINTATICO, 1, 11, "'flee'");
        recupera("recuperação: acha os 3 erros, um por linha", """
                quest T {
                    equip hp a = ;
                    a = 1 +* 2;
                    grind (a > ) { say a; }
                    say "chegou ao fim";
                }""", 3);

        secao("ERROS SEMÂNTICOS");
        erro("variável não declarada (uso)", "quest T { say mana; }", Diagnosticos.Fase.SEMANTICO, 1, 15, "não foi declarada");
        erro("variável não declarada (atribuição)", "quest T { mana = 1; }", Diagnosticos.Fase.SEMANTICO, 1, 11, "não foi declarada");
        erro("redeclaração no mesmo escopo", "quest T {\n  equip hp x = 1;\n  equip flag x;\n}", Diagnosticos.Fase.SEMANTICO, 3, 14, "já foi declarado");
        erro("uso fora do escopo do bloco", "quest T {\n  encounter (victory) { equip hp ouro = 1; say ouro; }\n  say ouro;\n}", Diagnosticos.Fase.SEMANTICO, 3, 7, "não foi declarada");
        erro("tipo errado na declaração", "quest T { equip hp x = \"cem\"; say x; }", Diagnosticos.Fase.SEMANTICO, 1, 24, "é hp, mas recebeu um valor scroll");
        erro("tipo errado na atribuição", "quest T { equip flag f; f = 1; say f; }", Diagnosticos.Fase.SEMANTICO, 1, 29, "é flag, mas recebeu um valor hp");
        erro("condição do encounter não é flag", "quest T { encounter (1) { } }", Diagnosticos.Fase.SEMANTICO, 1, 22, "precisa ser flag");
        erro("condição do grind não é flag", "quest T { grind (\"sempre\") { } }", Diagnosticos.Fase.SEMANTICO, 1, 18, "precisa ser flag");
        erro("aritmética com flag", "quest T { say victory * 2; }", Diagnosticos.Fase.SEMANTICO, 1, 23, "precisa de hp");
        erro("'+' entre flag e hp", "quest T { say victory + 2; }", Diagnosticos.Fase.SEMANTICO, 1, 23, "'+'");
        erro("'&&' com hp", "quest T { say 1 && victory; }", Diagnosticos.Fase.SEMANTICO, 1, 17, "precisa de flag");
        erro("'!' com hp", "quest T { say !5; }", Diagnosticos.Fase.SEMANTICO, 1, 15, "'!'");
        erro("'==' entre tipos diferentes", "quest T { say 1 == \"1\"; }", Diagnosticos.Fase.SEMANTICO, 1, 17, "mesmo tipo");
        erro("'<' entre textos", "quest T { say \"a\" < \"b\"; }", Diagnosticos.Fase.SEMANTICO, 1, 19, "apenas hp");
        erro("divisão por zero", "quest T { equip hp x = 10 / 0; say x; }", Diagnosticos.Fase.SEMANTICO, 1, 29, "divisão por zero");
        erro("nome da quest usado como variável", "quest Heroi { say Heroi; }", Diagnosticos.Fase.SEMANTICO, 1, 19, "nome da quest");
        erro("variável com o nome da quest no escopo global", "quest Heroi { equip hp Heroi = 1; }", Diagnosticos.Fase.SEMANTICO, 1, 24, "já foi declarado");
        erro("valor da declaração usa a própria variável", "quest T { equip hp x = x + 1; }", Diagnosticos.Fase.SEMANTICO, 1, 24, "'x' não foi declarada");

        secao("AVISOS (o programa continua válido)");
        aviso("variável usada sem valor", "quest T { equip hp x; say x; }", 1, 27, "antes de receber um valor");
        aviso("variável nunca usada", "quest T { equip hp sobra = 1; }", 1, 20, "nunca é usada");
        aviso("variável interna esconde a externa", "quest T { equip hp x = 1; { equip hp x = 2; say x; } say x; }", 1, 38, "esconde");

        System.out.println();
        System.out.println(falhas == 0
                ? "TODOS OS " + total + " TESTES PASSARAM"
                : falhas + " DE " + total + " TESTE(S) FALHARAM");
        System.exit(falhas == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------------ verificações

    static void valido(String nome, String codigo) {
        Compilador.Analise a = Compilador.analisar(codigo);
        boolean ok = a.diag().totalErros() == 0 && a.semanticaExecutada();
        registrar(ok, nome, ok ? "válido" : "esperava válido, veio: " + a.diag().todas());
    }

    static void erro(String nome, String codigo, Diagnosticos.Fase fase, int linha, int coluna, String trecho) {
        Compilador.Analise a = Compilador.analisar(codigo);
        Diagnosticos.Mensagem achada = a.diag().da(fase).stream()
                .filter(m -> m.linha() == linha && m.coluna() == coluna && m.texto().contains(trecho))
                .findFirst().orElse(null);
        registrar(achada != null, nome, achada != null
                ? nomeFase(fase) + " na " + achada
                : "esperava " + nomeFase(fase) + " em " + linha + ":" + coluna + " com \"" + trecho + "\", veio: "
                        + a.diag().todas());
    }

    static String nomeFase(Diagnosticos.Fase fase) {
        return switch (fase) {
            case LEXICO -> "erro léxico";
            case SINTATICO -> "erro sintático";
            case SEMANTICO -> "erro semântico";
            case AVISO -> "aviso";
        };
    }

    static void recupera(String nome, String codigo, int esperados) {
        Compilador.Analise a = Compilador.analisar(codigo);
        List<Diagnosticos.Mensagem> ms = a.diag().da(Diagnosticos.Fase.SINTATICO);
        boolean ok = ms.size() == esperados && ms.stream().map(Diagnosticos.Mensagem::linha).distinct().count() == esperados;
        registrar(ok, nome, ms.size() + " erros sintáticos, nas linhas "
                + ms.stream().map(m -> String.valueOf(m.linha())).toList());
    }

    static void aviso(String nome, String codigo, int linha, int coluna, String trecho) {
        Compilador.Analise a = Compilador.analisar(codigo);
        Diagnosticos.Mensagem achado = a.diag().da(Diagnosticos.Fase.AVISO).stream()
                .filter(m -> m.linha() == linha && m.coluna() == coluna && m.texto().contains(trecho))
                .findFirst().orElse(null);
        boolean ok = a.diag().totalErros() == 0 && achado != null;
        registrar(ok, nome, ok ? "válido, com aviso na " + achado : "veio: " + a.diag().todas());
    }

    static void registrar(boolean ok, String nome, String detalhe) {
        total++;
        if (!ok) falhas++;
        System.out.printf("  %-6s %-55s %s%n", ok ? "OK" : "FALHA", nome, detalhe);
    }

    static void secao(String titulo) {
        System.out.println();
        System.out.println(titulo);
    }
}
