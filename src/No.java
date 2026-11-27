import java.util.ArrayList;
import java.util.List;

/**
 * Nós da árvore sintática abstrata (AST). As ações do Parser.cup criam esses nós.
 * Cada nó guarda a linha e a coluna de onde veio, para as mensagens de erro.
 */
public abstract class No {

    public int linha, coluna;

    No(int linha, int coluna) {
        this.linha = linha;
        this.coluna = coluna;
    }

    /** Texto do nó na árvore impressa. */
    public abstract String rotulo();

    /** Filhos do nó, cada um com o papel que tem no pai (ex.: "condição"). O papel pode ser null. */
    public List<Filho> filhos() {
        return List.of();
    }

    public record Filho(String papel, No no) {}

    /** Desenha a árvore a partir deste nó, com ├── e └──. */
    public String desenhar() {
        StringBuilder sb = new StringBuilder();
        sb.append(rotulo()).append("  [").append(linha).append(':').append(coluna).append("]\n");
        desenharFilhos(sb, "");
        return sb.toString();
    }

    private void desenharFilhos(StringBuilder sb, String prefixo) {
        List<Filho> fs = filhos();
        for (int i = 0; i < fs.size(); i++) {
            boolean ultimo = i == fs.size() - 1;
            Filho f = fs.get(i);
            sb.append(prefixo).append(ultimo ? "└── " : "├── ");
            if (f.papel() != null) sb.append(f.papel()).append(": ");
            sb.append(f.no().rotulo()).append("  [").append(f.no().linha).append(':').append(f.no().coluna).append("]\n");
            f.no().desenharFilhos(sb, prefixo + (ultimo ? "    " : "│   "));
        }
    }

    // ------------------------------------------------------------------ comandos

    /** quest Nome { ... } */
    public static final class Programa extends No {
        public final String nome;
        public final Bloco corpo;

        public Programa(String nome, Bloco corpo, int linha, int coluna) {
            super(linha, coluna);
            this.nome = nome;
            this.corpo = corpo;
        }

        public String rotulo() { return "Programa (quest " + nome + ")"; }
        public List<Filho> filhos() { return List.of(new Filho("corpo", corpo)); }
    }

    /** { comandos } — cada bloco abre um novo escopo. */
    public static final class Bloco extends No {
        public final List<No> comandos = new ArrayList<>();

        public Bloco() {
            super(0, 0);
        }

        public void adicionar(No comando) { comandos.add(comando); }

        public void posicionar(int linha, int coluna) {
            this.linha = linha;
            this.coluna = coluna;
        }

        public String rotulo() { return "Bloco" + (comandos.isEmpty() ? " (vazio)" : ""); }

        public List<Filho> filhos() {
            List<Filho> fs = new ArrayList<>();
            for (No c : comandos) fs.add(new Filho(null, c));
            return fs;
        }
    }

    /** equip tipo nome [= valor]; */
    public static final class Declaracao extends No {
        public final Tipo tipo;
        public final String nome;
        public final Expr valor; // pode ser null

        public Declaracao(Tipo tipo, String nome, Expr valor, int linha, int coluna) {
            super(linha, coluna);
            this.tipo = tipo;
            this.nome = nome;
            this.valor = valor;
        }

        public String rotulo() { return "Declaração (equip " + tipo + " " + nome + ")"; }
        public List<Filho> filhos() { return valor == null ? List.of() : List.of(new Filho("valor", valor)); }
    }

    /** nome = valor; */
    public static final class Atribuicao extends No {
        public final String nome;
        public final Expr valor;

        public Atribuicao(String nome, Expr valor, int linha, int coluna) {
            super(linha, coluna);
            this.nome = nome;
            this.valor = valor;
        }

        public String rotulo() { return "Atribuição (" + nome + " =)"; }
        public List<Filho> filhos() { return List.of(new Filho("valor", valor)); }
    }

    /** encounter (condição) { então } [flee { senão } | flee encounter ...] */
    public static final class Se extends No {
        public final Expr condicao;
        public final Bloco entao;
        public final No senao; // Bloco, outro Se (flee encounter) ou null

        public Se(Expr condicao, Bloco entao, No senao, int linha, int coluna) {
            super(linha, coluna);
            this.condicao = condicao;
            this.entao = entao;
            this.senao = senao;
        }

        public String rotulo() { return "Se (encounter)"; }

        public List<Filho> filhos() {
            List<Filho> fs = new ArrayList<>(List.of(new Filho("condição", condicao), new Filho("então", entao)));
            if (senao != null) fs.add(new Filho("senão (flee)", senao));
            return fs;
        }
    }

    /** grind (condição) { corpo } */
    public static final class Enquanto extends No {
        public final Expr condicao;
        public final Bloco corpo;

        public Enquanto(Expr condicao, Bloco corpo, int linha, int coluna) {
            super(linha, coluna);
            this.condicao = condicao;
            this.corpo = corpo;
        }

        public String rotulo() { return "Enquanto (grind)"; }
        public List<Filho> filhos() { return List.of(new Filho("condição", condicao), new Filho("corpo", corpo)); }
    }

    /** say valor; */
    public static final class Escreva extends No {
        public final Expr valor;

        public Escreva(Expr valor, int linha, int coluna) {
            super(linha, coluna);
            this.valor = valor;
        }

        public String rotulo() { return "Escreva (say)"; }
        public List<Filho> filhos() { return List.of(new Filho("valor", valor)); }
    }

    // ------------------------------------------------------------------ expressões

    /** Uma expressão. O tipo é preenchido pela análise semântica e aparece na árvore. */
    public abstract static class Expr extends No {
        public Tipo tipo;

        Expr(int linha, int coluna) {
            super(linha, coluna);
        }

        protected abstract String descricao();

        public final String rotulo() {
            return descricao() + (tipo == null ? "" : " : " + tipo);
        }
    }

    /** a op b */
    public static final class Binaria extends Expr {
        public final String op;
        public final Expr esq, dir;

        public Binaria(String op, Expr esq, Expr dir, int linha, int coluna) {
            super(linha, coluna);
            this.op = op;
            this.esq = esq;
            this.dir = dir;
        }

        protected String descricao() { return "Operação " + op; }
        public List<Filho> filhos() { return List.of(new Filho(null, esq), new Filho(null, dir)); }
    }

    /** !a  ou  -a */
    public static final class Unaria extends Expr {
        public final String op;
        public final Expr operando;

        public Unaria(String op, Expr operando, int linha, int coluna) {
            super(linha, coluna);
            this.op = op;
            this.operando = operando;
        }

        protected String descricao() { return "Operação unária " + op; }
        public List<Filho> filhos() { return List.of(new Filho(null, operando)); }
    }

    /** Valor escrito direto no código: 42, "texto", victory, defeat. */
    public static final class Literal extends Expr {
        public final Object valor;

        public Literal(Tipo tipo, Object valor, int linha, int coluna) {
            super(linha, coluna);
            this.tipo = tipo;
            this.valor = valor;
        }

        protected String descricao() {
            return switch (tipo) {
                case HP -> "Número " + valor;
                case SCROLL -> "Texto \"" + valor + "\"";
                default -> "Flag " + (Boolean.TRUE.equals(valor) ? "victory" : "defeat");
            };
        }
    }

    /** Uso de uma variável. */
    public static final class Variavel extends Expr {
        public final String nome;

        public Variavel(String nome, int linha, int coluna) {
            super(linha, coluna);
            this.nome = nome;
        }

        protected String descricao() { return "Variável " + nome; }
    }
}
