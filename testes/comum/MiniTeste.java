import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Mini-framework de testes sem dependencias externas (so JDK).
 * Cada caso registra: ID, metodo, caminho, entrada, pre-condicao, esperado,
 * observado e situacao (PASSOU/FALHOU). Ao final imprime a matriz em Markdown,
 * que e a evidencia reproduzivel copiada para evidencias/ e para o README.
 */
public final class MiniTeste {

    /** Uma linha da matriz de casos de teste. */
    public static final class Caso {
        final String id, metodo, caminho, entrada, preCondicao, esperado, observado, observacao;
        final boolean passou;

        Caso(String id, String metodo, String caminho, String entrada, String preCondicao,
             String esperado, String observado, boolean passou, String observacao) {
            this.id = id; this.metodo = metodo; this.caminho = caminho; this.entrada = entrada;
            this.preCondicao = preCondicao; this.esperado = esperado; this.observado = observado;
            this.passou = passou; this.observacao = observacao;
        }
    }

    private final String titulo;
    private final List<Caso> casos = new ArrayList<>();

    public MiniTeste(String titulo) {
        this.titulo = titulo;
    }

    /** Registra um caso; imprime imediatamente uma linha de log. */
    public void registrar(String id, String metodo, String caminho, String entrada, String preCondicao,
                          String esperado, String observado, boolean passou, String observacao) {
        Caso c = new Caso(id, metodo, caminho, entrada, preCondicao, esperado, observado, passou, observacao);
        casos.add(c);
        System.out.printf("[%s] %-6s %s | esperado: %s | observado: %s%n",
                passou ? "PASSOU" : "FALHOU", id, metodo, esperado, observado);
    }

    // ---------- utilitarios de comparacao/formatacao ----------

    public static boolean quase(double esperado, double observado) {
        return Math.abs(esperado - observado) < 1e-9;
    }

    public static String fmt(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return String.valueOf(v);
        // Mostra o valor double "cru" para evidenciar imprecisao quando existir.
        return Double.toString(v);
    }

    public static String fmt2(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    public static String descreverExcecao(Throwable t) {
        return t.getClass().getSimpleName() + (t.getMessage() != null ? ": " + t.getMessage() : "");
    }

    // ---------- relatorio ----------

    /** Imprime a matriz em Markdown e o resumo. Retorna o numero de falhas. */
    public int relatorio() {
        long falhas = casos.stream().filter(c -> !c.passou).count();
        System.out.println();
        System.out.println("## " + titulo);
        System.out.println();
        System.out.println("| ID | Metodo | Caminho(s) | Entrada | Pre-condicao | Resultado esperado | Resultado observado | Situacao | Observacao |");
        System.out.println("|---|---|---|---|---|---|---|---|---|");
        for (Caso c : casos) {
            System.out.printf("| %s | %s | %s | %s | %s | %s | %s | %s | %s |%n",
                    c.id, c.metodo, esc(c.caminho), esc(c.entrada), esc(c.preCondicao),
                    esc(c.esperado), esc(c.observado), c.passou ? "PASSOU" : "**FALHOU**", esc(c.observacao));
        }
        System.out.println();
        System.out.printf("Resumo: %d casos | %d passaram | %d falharam%n",
                casos.size(), casos.size() - falhas, falhas);
        return (int) falhas;
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("|", "\\|");
    }
}
