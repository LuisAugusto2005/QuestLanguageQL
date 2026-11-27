/** Tipos da linguagem Quest. ERRO marca uma expressão que já tem erro, para não repetir mensagens. */
public enum Tipo {
    HP("hp"),          // número inteiro
    FLAG("flag"),      // booleano: victory ou defeat
    SCROLL("scroll"),  // texto
    ERRO("?");

    private final String nome;

    Tipo(String nome) {
        this.nome = nome;
    }

    @Override
    public String toString() {
        return nome;
    }
}
