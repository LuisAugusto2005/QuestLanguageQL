import java.util.List;

/** Formata linhas em colunas alinhadas. A primeira linha é o cabeçalho. */
public final class TabelaTexto {

    private TabelaTexto() {}

    public static String formatar(List<String[]> linhas) {
        int colunas = linhas.get(0).length;
        int[] largura = new int[colunas];
        for (String[] l : linhas)
            for (int c = 0; c < colunas; c++) largura[c] = Math.max(largura[c], l[c].length());

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < linhas.size(); i++) {
            sb.append(linha(linhas.get(i), largura));
            if (i == 0) {
                String[] traco = new String[colunas];
                for (int c = 0; c < colunas; c++) traco[c] = "-".repeat(largura[c]);
                sb.append(linha(traco, largura));
            }
        }
        return sb.toString();
    }

    private static String linha(String[] campos, int[] largura) {
        StringBuilder sb = new StringBuilder("  ");
        for (int c = 0; c < campos.length; c++) {
            sb.append(campos[c]);
            if (c < campos.length - 1) sb.append(" ".repeat(largura[c] - campos[c].length() + 2));
        }
        return sb.toString().stripTrailing() + "\n";
    }
}
