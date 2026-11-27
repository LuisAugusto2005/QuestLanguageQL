import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Junta os erros e avisos das três fases, cada um com linha e coluna. */
public class Diagnosticos {

    public enum Fase {
        LEXICO("Erros léxicos"),
        SINTATICO("Erros sintáticos"),
        SEMANTICO("Erros semânticos"),
        AVISO("Avisos");

        public final String titulo;

        Fase(String titulo) {
            this.titulo = titulo;
        }
    }

    public record Mensagem(Fase fase, int linha, int coluna, String texto) {
        @Override
        public String toString() {
            return "linha " + linha + ", coluna " + coluna + ": " + texto;
        }
    }

    private final List<Mensagem> mensagens = new ArrayList<>();

    public void lexico(int linha, int coluna, String texto) { mensagens.add(new Mensagem(Fase.LEXICO, linha, coluna, texto)); }
    public void sintatico(int linha, int coluna, String texto) { mensagens.add(new Mensagem(Fase.SINTATICO, linha, coluna, texto)); }
    public void semantico(int linha, int coluna, String texto) { mensagens.add(new Mensagem(Fase.SEMANTICO, linha, coluna, texto)); }
    public void aviso(int linha, int coluna, String texto) { mensagens.add(new Mensagem(Fase.AVISO, linha, coluna, texto)); }

    /** Mensagens de uma fase, em ordem de posição no código. */
    public List<Mensagem> da(Fase fase) {
        return mensagens.stream()
                .filter(m -> m.fase() == fase)
                .sorted(Comparator.comparingInt(Mensagem::linha).thenComparingInt(Mensagem::coluna))
                .toList();
    }

    public List<Mensagem> todas() {
        return List.copyOf(mensagens);
    }

    public int contar(Fase fase) {
        return (int) mensagens.stream().filter(m -> m.fase() == fase).count();
    }

    /** Total de erros (avisos não contam). */
    public int totalErros() {
        return contar(Fase.LEXICO) + contar(Fase.SINTATICO) + contar(Fase.SEMANTICO);
    }
}
