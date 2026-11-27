/** Uma entrada da tabela de símbolos. */
public class Simbolo {

    public enum Categoria { PROGRAMA, VARIAVEL }

    public final String nome;
    public final Categoria categoria;
    public final Tipo tipo;        // null para o nome do programa
    public final String escopo;    // nome do escopo onde foi declarado (ex.: "global", "grind 5:5")
    public final int nivel;        // 0 = global, 1 = bloco dentro do global, ...
    public final int linha, coluna;

    public boolean inicializada;   // já recebeu algum valor?
    public int usos;               // quantas vezes o valor foi lido
    boolean avisouSemValor;        // para avisar "usada sem valor" só uma vez

    public Simbolo(String nome, Categoria categoria, Tipo tipo, String escopo, int nivel,
                   int linha, int coluna, boolean inicializada) {
        this.nome = nome;
        this.categoria = categoria;
        this.tipo = tipo;
        this.escopo = escopo;
        this.nivel = nivel;
        this.linha = linha;
        this.coluna = coluna;
        this.inicializada = inicializada;
    }
}
