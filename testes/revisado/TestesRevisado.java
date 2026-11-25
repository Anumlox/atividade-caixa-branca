import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.ArrayList;

/**
 * Programa de testes repetivel da VERSAO REVISADA (revisado/).
 *
 * Os IDs RTnn espelham os CTnn do original (mesmo cenario/entrada) para
 * permitir a comparacao antes/depois. RT24+ cobrem regras novas.
 * Todos devem PASSAR; o processo termina com codigo 1 se algum falhar.
 */
public class TestesRevisado {

    private static final MiniTeste T = new MiniTeste("Matriz de testes - versao REVISADA");

    public static void main(String[] args) throws Exception {
        acrescimo();
        processar();
        estadoEInteracao();
        limitesEInvalidos();
        concorrencia();
        int falhas = T.relatorio();
        System.exit(falhas == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------------ acrescimo
    private static void acrescimo() {
        casoAcr("RT01", "PIX", 200.0, 1, "0.0", "PIX sem acrescimo (CT01)");
        casoAcr("RT02", "CREDITO", 200.0, 3, "16.0", "Credito parcelado 8% (CT02)");
        casoAcr("RT03", "CREDITO", 200.0, 1, "6.0", "Credito a vista 3% (CT03)");
        casoAcr("RT04", "BOLETO", 200.0, 1, "PedidoInvalidoException",
                "Mudanca intencional: forma desconhecida e rejeitada (CT04, EST-09)");
        casoAcr("RT05", null, 200.0, 1, "PedidoInvalidoException",
                "null nao gera mais NPE; erro de negocio com mensagem (CT05, EST-04)");
        casoAcr("RT06", "CREDITO", 100.0, 2, "8.0", "Limite: 2 parcelas = parcelado (CT06)");
        casoAcr("RT07", "CREDITO", 100.0, 0, "PedidoInvalidoException", "Corrige CT07 (EST-08)");
        casoAcr("RT08", "credito", 100.0, 3, "8.0", "Corrige CT08: texto normalizado (EST-09)");
        casoAcr("RT09", "CREDITO", -100.0, 3, "PedidoInvalidoException", "Corrige CT09 (EST-13)");
    }

    private static void casoAcr(String id, String pag, double subtotal, int parcelas, String esperado, String obs) {
        ProcessadorPedidos p = new ProcessadorPedidos();
        String observado;
        try {
            observado = MiniTeste.fmt(p.calcularAcrescimo(pag, subtotal, parcelas));
        } catch (RuntimeException e) {
            observado = MiniTeste.descreverExcecao(e);
        }
        boolean passou = observado.equals(esperado) || observado.startsWith(esperado + ":");
        T.registrar(id, "calcularAcrescimo", "-",
                String.format("pagamento=%s, subtotal=%s, parcelas=%d", q(pag), subtotal, parcelas),
                "objeto novo", esperado, observado, passou, obs);
    }

    // ------------------------------------------------------------------ processar
    private static void processar() {
        casoProc("RT10", new double[]{}, "PIX", false, 1, "REPROVADO", "Pedido sem itens", "Corrige CT10 (EST-06)");
        casoProc("RT11", new double[]{50.0}, "PIX", false, 1, "APROVADO total=50.00", null, "CT11");
        casoProc("RT12", new double[]{-10.0}, "PIX", false, 1, "REPROVADO", "negativo", "Corrige CT12 (EST-05)");
        casoProc("RT13", new double[]{100.0}, "PIX", true, 1, "APROVADO total=100.00", null, "Limite VIP = 100 sem desconto (CT13)");
        casoProc("RT14", new double[]{150.0}, "PIX", true, 1, "APROVADO total=135.00", null, "VIP 10% (CT14)");
        casoProc("RT15", null, "PIX", false, 1, "REPROVADO", "precos nao informada", "CT15 agora com motivo (EST-03)");
        casoProc("RT16", new double[]{50.0}, null, false, 1, "REPROVADO", "nao informada", "CT16 agora com motivo (EST-04)");
        casoProc("RT17", new double[]{100.0}, "CREDITO", false, 12, "APROVADO total=108.00", null, "Limite superior: 12 parcelas");
    }

    // ------------------------------------------------------------------ estado
    private static void estadoEInteracao() {
        {
            ProcessadorPedidos p = new ProcessadorPedidos();
            p.processar(new double[]{50.0}, "PIX", false, 1);
            ResultadoPedido r = p.processar(null, "PIX", false, 1);
            String obs = desc(r) + "; ultimoTotal=" + p.getUltimoTotal()
                    + "; ultimoResultado.aprovado=" + p.getUltimoResultado().map(ResultadoPedido::aprovado).orElse(null);
            boolean passou = !r.aprovado() && p.getUltimoTotal().compareTo(new BigDecimal("50.00")) == 0
                    && Boolean.FALSE.equals(p.getUltimoResultado().map(ResultadoPedido::aprovado).orElse(null));
            T.registrar("RT18", "processar x2", "-", "1a: {50.0},PIX ; 2a: precos=null,PIX",
                    "1a chamada aprovada", "REPROVADO; ultimoTotal=50.00 (ultimo aprovado)", obs, passou,
                    "Corrige CT18 (EST-01/EST-02)");
        }
        {
            ProcessadorPedidos p = new ProcessadorPedidos();
            p.processar(new double[]{50.0}, "PIX", false, 1);
            ResultadoPedido r = p.processar(new double[]{999.0}, null, false, 1);
            boolean passou = !r.aprovado() && p.getUltimoTotal().compareTo(new BigDecimal("50.00")) == 0;
            T.registrar("RT19", "processar -> calcularAcrescimo", "-", "1a: {50.0},PIX ; 2a: {999.0}, pagamento=null",
                    "1a chamada aprovada", "REPROVADO; ultimoTotal=50.00", desc(r) + "; ultimoTotal=" + p.getUltimoTotal(),
                    passou, "Corrige CT19 (EST-02/EST-04)");
        }
    }

    // ------------------------------------------------------------------ limites / invalidos
    private static void limitesEInvalidos() {
        casoProc("RT20", new double[]{40.0, 60.0, 20.0}, "CREDITO", true, 3, "APROVADO total=116.64", null,
                "3 iteracoes + VIP + parcelado (CT20)");
        casoProc("RT21", new double[]{0.1, 0.2}, "PIX", false, 1, "APROVADO total=0.30", null,
                "Corrige CT21: BigDecimal exato (EST-10)");
        casoProc("RT22", new double[]{Double.NaN, 50.0}, "PIX", false, 1, "REPROVADO", "finito", "Corrige CT22 (EST-05)");
        casoProc("RT23", new double[]{Double.POSITIVE_INFINITY}, "PIX", false, 1, "REPROVADO", "finito", "Corrige CT23 (EST-05)");
        casoProc("RT24", new double[]{100.0}, "CREDITO", false, 13, "REPROVADO", "Maximo de 12", "Acima do limite de parcelas (EST-08)");
        casoProc("RT25", new double[]{100.0}, "PIX", false, 2, "REPROVADO", "PIX nao admite", "PIX parcelado (EST-08)");
        casoProc("RT26", new double[]{100.01}, "PIX", true, 1, "APROVADO total=90.01", null,
                "Limite VIP: 100.01 recebe desconto (10.001 -> 10.00)");
        casoProc("RT27", new double[]{10.005}, "PIX", false, 1, "REPROVADO", "2 casas", "Preco com 3 casas decimais");
        casoProc("RT28", new double[]{0.0, 30.0}, "PIX", false, 1, "APROVADO total=30.00", null, "Item com preco 0 (brinde) e aceito");
    }

    // ------------------------------------------------------------------ concorrencia
    private static void concorrencia() throws Exception {
        ProcessadorPedidos compartilhado = new ProcessadorPedidos();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Future<Integer>> futuros = new ArrayList<>();
        for (int t = 0; t < 8; t++) {
            futuros.add(pool.submit(() -> {
                int erros = 0;
                for (int i = 0; i < 2000; i++) {
                    boolean valido = (i % 2 == 0);
                    ResultadoPedido r = compartilhado.processar(valido ? new double[]{10.0} : null, "PIX", false, 1);
                    if (r.aprovado() != valido) erros++;
                }
                return erros;
            }));
        }
        int erros = 0;
        for (Future<Integer> f : futuros) erros += f.get();
        pool.shutdown();
        pool.awaitTermination(30, TimeUnit.SECONDS);
        T.registrar("RT29", "processar (concorrente)", "-",
                "8 threads x 2000 chamadas alternando {10.0} e null na MESMA instancia",
                "instancia compartilhada", "0 resultados trocados", erros + " resultados trocados", erros == 0,
                "Cada chamada devolve o proprio resultado (EST-02/EST-16)");
    }

    // ------------------------------------------------------------------ utilitarios
    private static void casoProc(String id, double[] precos, String pag, boolean vip, int parcelas,
                                 String esperado, String trechoMotivo, String obs) {
        ProcessadorPedidos p = new ProcessadorPedidos();
        ResultadoPedido r = p.processar(precos, pag, vip, parcelas);
        String observado = desc(r);
        boolean passou;
        String esperadoTxt = esperado;
        if (esperado.equals("REPROVADO")) {
            esperadoTxt = "REPROVADO (motivo contem \"" + trechoMotivo + "\")";
            passou = !r.aprovado() && r.motivo().contains(trechoMotivo);
        } else {
            passou = observado.equals(esperado);
        }
        T.registrar(id, "processar", "-",
                String.format("precos=%s, pagamento=%s, vip=%s, parcelas=%d",
                        precos == null ? "null" : Arrays.toString(precos), q(pag), vip, parcelas),
                "objeto novo", esperadoTxt, observado, passou, obs);
    }

    private static String desc(ResultadoPedido r) {
        return r.aprovado() ? "APROVADO total=" + r.total() : "REPROVADO: " + r.motivo();
    }

    private static String q(String s) {
        return s == null ? "null" : "\"" + s + "\"";
    }
}
