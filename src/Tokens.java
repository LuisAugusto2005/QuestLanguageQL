import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java_cup.runtime.Symbol;

/** Nomes legíveis dos tokens, usados na listagem de tokens e nas mensagens de erro sintático. */
public final class Tokens {

    private Tokens() {}

    /** Tokens que podem começar uma expressão. Se o parser espera todos eles, a mensagem diz só "uma expressão". */
    private static final Set<Integer> INICIO_EXPRESSAO = Set.of(
            sym.ID, sym.NUM, sym.TEXTO, sym.VICTORY, sym.DEFEAT, sym.ABRE_PAR, sym.MENOS, sym.NAO);

    /** Nome do tipo do token como está no sym.java (ex.: ID, PONTO_VIRGULA). */
    public static String tipo(int id) {
        return sym.terminalNames[id];
    }

    /** Como o token aparece numa mensagem de erro. */
    public static String nome(int id) {
        return switch (id) {
            case sym.EOF -> "fim do arquivo";
            case sym.ID -> "um identificador";
            case sym.NUM -> "um número";
            case sym.TEXTO -> "um texto";
            case sym.QUEST -> "'quest'";
            case sym.EQUIP -> "'equip'";
            case sym.HP -> "'hp'";
            case sym.FLAG -> "'flag'";
            case sym.SCROLL -> "'scroll'";
            case sym.ENCOUNTER -> "'encounter'";
            case sym.FLEE -> "'flee'";
            case sym.GRIND -> "'grind'";
            case sym.SAY -> "'say'";
            case sym.VICTORY -> "'victory'";
            case sym.DEFEAT -> "'defeat'";
            case sym.ABRE_PAR -> "'('";
            case sym.FECHA_PAR -> "')'";
            case sym.ABRE_CHAVE -> "'{'";
            case sym.FECHA_CHAVE -> "'}'";
            case sym.PONTO_VIRGULA -> "';'";
            case sym.ATRIB -> "'='";
            case sym.MAIS -> "'+'";
            case sym.MENOS -> "'-'";
            case sym.VEZES -> "'*'";
            case sym.DIVIDE -> "'/'";
            case sym.RESTO -> "'%'";
            case sym.IGUAL -> "'=='";
            case sym.DIFERENTE -> "'!='";
            case sym.MENOR -> "'<'";
            case sym.MENOR_IGUAL -> "'<='";
            case sym.MAIOR -> "'>'";
            case sym.MAIOR_IGUAL -> "'>='";
            case sym.E_LOGICO -> "'&&'";
            case sym.OU_LOGICO -> "'||'";
            case sym.NAO -> "'!'";
            default -> tipo(id);
        };
    }

    /** O token encontrado, com o valor quando houver (ex.: "o identificador 'vida'"). */
    public static String descrever(Symbol s) {
        return switch (s.sym) {
            case sym.ID -> "o identificador '" + s.value + "'";
            case sym.NUM -> "o número " + s.value;
            case sym.TEXTO -> "o texto \"" + s.value + "\"";
            case sym.EOF -> "o fim do arquivo";
            default -> nome(s.sym);
        };
    }

    /** Lista dos tokens esperados pelo parser no ponto do erro. */
    public static String listar(List<Integer> ids) {
        List<String> nomes = new ArrayList<>();
        if (ids.containsAll(INICIO_EXPRESSAO)) nomes.add("uma expressão");
        for (int id : ids) {
            if (id == sym.error || (nomes.contains("uma expressão") && INICIO_EXPRESSAO.contains(id))) continue;
            if (!nomes.contains(nome(id))) nomes.add(nome(id));
        }
        if (nomes.isEmpty()) return "outro token";
        if (nomes.size() == 1) return nomes.get(0);
        return "um destes: " + String.join(", ", nomes);
    }
}
