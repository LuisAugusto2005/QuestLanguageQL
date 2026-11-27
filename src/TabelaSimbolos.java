import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tabela de símbolos com escopos aninhados.
 *
 * Durante a análise, uma pilha de escopos: cada bloco { } empilha um escopo novo e,
 * ao fechar, desempilha. A busca de um nome começa no escopo do topo e desce até o global.
 * Como os escopos somem ao fechar, a lista "todos" guarda cada símbolo já declarado,
 * para a tabela completa ser exibida no fim.
 */
public class TabelaSimbolos {

    public record Escopo(String nome, int nivel, Map<String, Simbolo> simbolos) {}

    private final Deque<Escopo> pilha = new ArrayDeque<>();
    private final List<Simbolo> todos = new ArrayList<>();

    public void abrirEscopo(String nome) {
        pilha.push(new Escopo(nome, pilha.size(), new LinkedHashMap<>()));
    }

    /** Fecha o escopo do topo e devolve os símbolos que estavam nele. */
    public Escopo fecharEscopo() {
        return pilha.pop();
    }

    public Escopo escopoAtual() {
        return pilha.peek();
    }

    /** Insere no escopo atual. Quem chama já conferiu se o nome está livre. */
    public void declarar(Simbolo s) {
        pilha.peek().simbolos().put(s.nome, s);
        todos.add(s);
    }

    /** Procura só no escopo atual (para detectar redeclaração). */
    public Simbolo buscarNoEscopoAtual(String nome) {
        return pilha.peek().simbolos().get(nome);
    }

    /** Procura do escopo atual até o global; devolve null se o nome não existe em nenhum. */
    public Simbolo buscar(String nome) {
        for (Escopo e : pilha) { // ArrayDeque itera do topo para o fundo
            Simbolo s = e.simbolos().get(nome);
            if (s != null) return s;
        }
        return null;
    }

    public List<Simbolo> todos() {
        return List.copyOf(todos);
    }

    /** A tabela completa, formatada em colunas. */
    public String formatar() {
        if (todos.isEmpty()) return "  (vazia)\n";
        List<String[]> linhas = new ArrayList<>();
        linhas.add(new String[] {"#", "nome", "categoria", "tipo", "escopo", "nível", "declarado em", "inicializada", "usos"});
        int i = 1;
        for (Simbolo s : todos) {
            boolean var = s.categoria == Simbolo.Categoria.VARIAVEL;
            linhas.add(new String[] {
                    String.valueOf(i++),
                    s.nome,
                    var ? "variável" : "programa",
                    var ? s.tipo.toString() : "-",
                    s.escopo,
                    String.valueOf(s.nivel),
                    s.linha + ":" + s.coluna,
                    var ? (s.inicializada ? "sim" : "não") : "-",
                    var ? String.valueOf(s.usos) : "-"
            });
        }
        return TabelaTexto.formatar(linhas);
    }
}
