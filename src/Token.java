/** Um token lido pelo léxico: o tipo (ex.: ID, PONTO_VIRGULA), o texto e a posição. Só usado para exibição. */
public record Token(String tipo, String texto, int linha, int coluna) {}
