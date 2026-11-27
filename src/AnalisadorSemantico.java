/**
 * Análise semântica: percorre a árvore, preenche a tabela de símbolos e confere as regras.
 *
 * Erros:
 *   S1  variável usada ou atribuída sem ter sido declarada (inclui uso fora do escopo dela)
 *   S2  variável declarada duas vezes no mesmo escopo
 *   S3  valor de tipo diferente do tipo da variável (declaração ou atribuição)
 *   S4  operador usado com tipos que ele não aceita
 *   S5  condição de encounter/grind que não é flag
 *   S6  divisão ou resto por zero escrito direto no código
 *   S7  nome da quest usado como se fosse variável
 * Avisos (não impedem o programa de ser válido):
 *   A1  variável lida antes de receber um valor
 *   A2  variável declarada e nunca lida
 *   A3  variável de um bloco interno com o mesmo nome de uma de fora (esconde a de fora)
 */
public class AnalisadorSemantico {

    private final TabelaSimbolos tabela;
    private final Diagnosticos diag;

    public AnalisadorSemantico(TabelaSimbolos tabela, Diagnosticos diag) {
        this.tabela = tabela;
        this.diag = diag;
    }

    public void analisar(No.Programa programa) {
        tabela.abrirEscopo("global");
        tabela.declarar(new Simbolo(programa.nome, Simbolo.Categoria.PROGRAMA, null, "global", 0,
                programa.linha, programa.coluna, true));
        // o corpo da quest é o próprio escopo global
        for (No c : programa.corpo.comandos) comando(c);
        fecharEscopo();
    }

    // ------------------------------------------------------------------ comandos

    private void comando(No n) {
        if (n instanceof No.Declaracao d) declaracao(d);
        else if (n instanceof No.Atribuicao a) atribuicao(a);
        else if (n instanceof No.Se s) se(s);
        else if (n instanceof No.Enquanto e) {
            condicao(e.condicao, "grind");
            bloco(e.corpo, "grind " + e.linha + ":" + e.coluna);
        } else if (n instanceof No.Escreva e) expr(e.valor); // say aceita qualquer tipo
        else if (n instanceof No.Bloco b) bloco(b, "bloco " + b.linha + ":" + b.coluna);
    }

    private void bloco(No.Bloco b, String nomeEscopo) {
        tabela.abrirEscopo(nomeEscopo);
        for (No c : b.comandos) comando(c);
        fecharEscopo();
    }

    /** Ao fechar um escopo, avisa das variáveis dele que nunca foram lidas (A2). */
    private void fecharEscopo() {
        for (Simbolo s : tabela.fecharEscopo().simbolos().values()) {
            if (s.categoria == Simbolo.Categoria.VARIAVEL && s.usos == 0) {
                diag.aviso(s.linha, s.coluna, "a variável '" + s.nome + "' foi declarada mas nunca é usada");
            }
        }
    }

    private void declaracao(No.Declaracao d) {
        // o valor é analisado antes de declarar: em "equip hp x = x + 1;" o x da direita é o de fora
        if (d.valor != null) {
            Tipo t = expr(d.valor);
            if (t != Tipo.ERRO && t != d.tipo) {
                diag.semantico(d.valor.linha, d.valor.coluna, "a variável '" + d.nome + "' é " + d.tipo
                        + ", mas recebeu um valor " + t);  // S3
            }
        }

        Simbolo mesmoEscopo = tabela.buscarNoEscopoAtual(d.nome);
        if (mesmoEscopo != null) {  // S2
            diag.semantico(d.linha, d.coluna, "'" + d.nome + "' já foi declarado neste escopo (em "
                    + mesmoEscopo.linha + ":" + mesmoEscopo.coluna + ")");
            return;
        }
        Simbolo deFora = tabela.buscar(d.nome);
        if (deFora != null) {  // A3
            diag.aviso(d.linha, d.coluna, "a variável '" + d.nome + "' esconde a que foi declarada em "
                    + deFora.linha + ":" + deFora.coluna + " (escopo " + deFora.escopo + ")");
        }
        TabelaSimbolos.Escopo atual = tabela.escopoAtual();
        tabela.declarar(new Simbolo(d.nome, Simbolo.Categoria.VARIAVEL, d.tipo, atual.nome(), atual.nivel(),
                d.linha, d.coluna, d.valor != null));
    }

    private void atribuicao(No.Atribuicao a) {
        Tipo t = expr(a.valor);
        Simbolo s = procurar(a.nome, a.linha, a.coluna);
        if (s == null) return;
        if (t != Tipo.ERRO && t != s.tipo) {  // S3
            diag.semantico(a.valor.linha, a.valor.coluna, "a variável '" + a.nome + "' é " + s.tipo
                    + ", mas recebeu um valor " + t);
        }
        s.inicializada = true;
    }

    private void se(No.Se s) {
        condicao(s.condicao, "encounter");
        bloco(s.entao, "encounter " + s.linha + ":" + s.coluna);
        if (s.senao instanceof No.Bloco b) bloco(b, "flee " + b.linha + ":" + b.coluna);
        else if (s.senao instanceof No.Se outro) se(outro);
    }

    private void condicao(No.Expr c, String comando) {
        Tipo t = expr(c);
        if (t != Tipo.ERRO && t != Tipo.FLAG) {  // S5
            diag.semantico(c.linha, c.coluna, "a condição do " + comando + " precisa ser flag, mas é " + t);
        }
    }

    // ------------------------------------------------------------------ expressões

    /** Calcula o tipo da expressão, guarda no nó (para aparecer na árvore) e devolve. */
    private Tipo expr(No.Expr e) {
        Tipo t;
        if (e instanceof No.Literal l) t = l.tipo;
        else if (e instanceof No.Variavel v) t = variavel(v);
        else if (e instanceof No.Unaria u) t = unaria(u);
        else t = binaria((No.Binaria) e);
        e.tipo = t;
        return t;
    }

    private Tipo variavel(No.Variavel v) {
        Simbolo s = procurar(v.nome, v.linha, v.coluna);
        if (s == null) return Tipo.ERRO;
        s.usos++;
        if (!s.inicializada && !s.avisouSemValor) {  // A1
            diag.aviso(v.linha, v.coluna, "a variável '" + v.nome + "' é usada antes de receber um valor");
            s.avisouSemValor = true;
        }
        return s.tipo;
    }

    /** Procura uma variável; reporta S1 ou S7 e devolve null se não der para usar. */
    private Simbolo procurar(String nome, int linha, int coluna) {
        Simbolo s = tabela.buscar(nome);
        if (s == null) {
            diag.semantico(linha, coluna, "a variável '" + nome + "' não foi declarada (ou não existe neste escopo)");
            return null;
        }
        if (s.categoria == Simbolo.Categoria.PROGRAMA) {
            diag.semantico(linha, coluna, "'" + nome + "' é o nome da quest, não uma variável");
            return null;
        }
        return s;
    }

    private Tipo unaria(No.Unaria u) {
        Tipo t = expr(u.operando);
        if (t == Tipo.ERRO) return Tipo.ERRO;
        Tipo esperado = u.op.equals("!") ? Tipo.FLAG : Tipo.HP;
        if (t != esperado) {  // S4
            diag.semantico(u.linha, u.coluna, "o operador '" + u.op + "' precisa de " + esperado + ", mas recebeu " + t);
            return Tipo.ERRO;
        }
        return esperado;
    }

    private Tipo binaria(No.Binaria b) {
        Tipo a = expr(b.esq), d = expr(b.dir);
        if (a == Tipo.ERRO || d == Tipo.ERRO) return Tipo.ERRO; // o erro já foi reportado lá dentro

        switch (b.op) {
            case "+":
                if (a == Tipo.HP && d == Tipo.HP) return Tipo.HP;
                if (a == Tipo.SCROLL || d == Tipo.SCROLL) return Tipo.SCROLL; // juntar textos
                return erroOperador(b, a, d, "soma hp com hp, ou junta um scroll com outro valor");
            case "-", "*", "/", "%":
                if (a != Tipo.HP || d != Tipo.HP) return erroOperador(b, a, d, "precisa de hp nos dois lados");
                if ((b.op.equals("/") || b.op.equals("%")) && b.dir instanceof No.Literal l && Integer.valueOf(0).equals(l.valor)) {
                    diag.semantico(b.dir.linha, b.dir.coluna, "divisão por zero");  // S6
                    return Tipo.ERRO;
                }
                return Tipo.HP;
            case "<", "<=", ">", ">=":
                if (a != Tipo.HP || d != Tipo.HP) return erroOperador(b, a, d, "compara apenas hp com hp");
                return Tipo.FLAG;
            case "==", "!=":
                if (a != d) return erroOperador(b, a, d, "compara apenas valores do mesmo tipo");
                return Tipo.FLAG;
            default: // && e ||
                if (a != Tipo.FLAG || d != Tipo.FLAG) return erroOperador(b, a, d, "precisa de flag nos dois lados");
                return Tipo.FLAG;
        }
    }

    private Tipo erroOperador(No.Binaria b, Tipo a, Tipo d, String regra) {  // S4
        diag.semantico(b.linha, b.coluna, "o operador '" + b.op + "' " + regra + ", mas recebeu " + a + " e " + d);
        return Tipo.ERRO;
    }
}
