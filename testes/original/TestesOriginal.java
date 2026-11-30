/**
 * Programa de testes repetivel do CODIGO ORIGINAL (original/ProcessadorPedidos.java).
 *
 * - Resultado esperado = comportamento CORRETO segundo as regras de negocio
 *   (nao o que o codigo faz). Por isso alguns casos FALHAM de proposito:
 *   eles demonstram defeitos do legado (regra 3.7 do enunciado).
 * - Para os casos de caminho basico, a copia instrumentada
 *   ProcessadorPedidosRastreado confirma o caminho percorrido no grafo.
 *
 * Execucao: ver testes/executar_testes.sh ou testes/executar_testes.bat.
 */
public class TestesOriginal {

    private static final MiniTeste T = new MiniTeste("Matriz de testes - codigo ORIGINAL");

    public static void main(String[] args) {
        testesCalcularAcrescimo();
        testesProcessar();
        testesInteracaoEEstado();
        testesLimitesEInvalidos();
        T.relatorio();
        // Falhas aqui sao esperadas (demonstram defeitos); o script nao aborta.
    }

    // =====================================================================
    // calcularAcrescimo  -  V(G) = 5  -  caminhos C1..C5
    // =====================================================================
    private static void testesCalcularAcrescimo() {
        casoAcrescimo("CT01", "C1: 1-2-3-9-10", "1-2-3-9-10",
                "PIX", 200.0, 1, "0.0", "Caminho basico PIX");
        casoAcrescimo("CT02", "C2: 1-2-4-5-7-9-10", "1-2-4-5-7-9-10",
                "CREDITO", 200.0, 3, "16.0", "Credito parcelado (8%)");
        casoAcrescimo("CT03", "C3: 1-2-4-6-7-9-10", "1-2-4-6-7-9-10",
                "CREDITO", 200.0, 1, "6.0", "Credito a vista (3%) - limite parcelas = 1");
        casoAcrescimo("CT04", "C4: 1-2-8-9-10", "1-2-8-9-10",
                "BOLETO", 200.0, 1, "0.0", "Ramo default (forma sem acrescimo)");
        casoAcrescimo("CT05", "C5: 1-2-10 (excecao)", "1-2-10",
                null, 200.0, 1, "NullPointerException", "Aresta excepcional: switch em String null");
        casoAcrescimo("CT06", "C2 (limite)", "1-2-4-5-7-9-10",
                "CREDITO", 100.0, 2, "8.0", "Limite inferior do parcelado (parcelas = 2)");

        // Defeitos (esperado = regra correta; o legado deve FALHAR)
        casoAcrescimo("CT07", "C3 (entrada invalida)", "1-2-4-6-7-9-10",
                "CREDITO", 100.0, 0, "rejeitar (parcelas < 1)",
                "DEFEITO EST-08: parcelas = 0 aceito e cobrado como a vista");
        casoAcrescimo("CT08", "C4 (entrada invalida)", "1-2-8-9-10",
                "credito", 100.0, 3, "8.0 ou rejeitar forma",
                "DEFEITO EST-09: 'credito' minusculo cai no default e zera o acrescimo");
        casoAcrescimo("CT09", "C2 (entrada invalida)", "1-2-4-5-7-9-10",
                "CREDITO", -100.0, 3, "rejeitar (subtotal < 0)",
                "DEFEITO EST-13: subtotal negativo gera acrescimo negativo");
    }

    private static void casoAcrescimo(String id, String caminho, String rotaEsperada,
                                      String pagamento, double subtotal, int parcelas,
                                      String esperado, String obs) {
        String entrada = String.format("pagamento=%s, subtotal=%s, parcelas=%d",
                pagamento == null ? "null" : "\"" + pagamento + "\"", subtotal, parcelas);
        ProcessadorPedidos p = new ProcessadorPedidos();
        String observado;
        try {
            observado = MiniTeste.fmt(p.calcularAcrescimo(pagamento, subtotal, parcelas));
        } catch (RuntimeException e) {
            observado = e.getClass().getSimpleName();
        }
        // confirma o caminho na copia instrumentada
        ProcessadorPedidosRastreado r = new ProcessadorPedidosRastreado();
        try { r.calcularAcrescimo(pagamento, subtotal, parcelas); } catch (RuntimeException ignorada) { /* rota ja registrada */ }
        String rota = ProcessadorPedidosRastreado.rota(r.rotaAcrescimo);
        boolean caminhoOk = rota.equals(rotaEsperada);
        boolean passou = observado.equals(esperado) && caminhoOk;
        T.registrar(id, "calcularAcrescimo", caminho + " | percorrido: " + rota, entrada,
                "objeto novo", esperado, observado, passou, obs);
    }

    // =====================================================================
    // processar  -  V(G) = 8  -  caminhos P1..P8
    // =====================================================================
    private static void testesProcessar() {
        casoProcessar("CT10", "P1: 1-2-6-9-10-11-13-14 (0 iteracoes)", "1-2-6-9-10-11-13-14",
                new double[]{}, "PIX", false, 1, "false (pedido vazio)",
                "DEFEITO EST-06: pedido sem itens e aprovado com total 0");
        casoProcessar("CT11", "P2: 1-2-3-4-5-2-6-9-10-11-13-14 (1 iteracao)", "1-2-3-4-5-2-6-9-10-11-13-14",
                new double[]{50.0}, "PIX", false, 1, "true; total=50.0", "Caminho feliz minimo");
        casoProcessar("CT12", "P3: 1-2-3-5-2-6-9-10-11-13-14", "1-2-3-5-2-6-9-10-11-13-14",
                new double[]{-10.0}, "PIX", false, 1, "false (preco invalido)",
                "DEFEITO EST-05: preco negativo e ignorado em silencio e o pedido aprovado");
        casoProcessar("CT13", "P4: 1-2-3-4-5-2-6-7-9-10-11-13-14", "1-2-3-4-5-2-6-7-9-10-11-13-14",
                new double[]{100.0}, "PIX", true, 1, "true; total=100.0",
                "Limite VIP: subtotal = 100 nao recebe desconto (regra '> 100')");
        casoProcessar("CT14", "P5: 1-2-3-4-5-2-6-7-8-9-10-11-13-14", "1-2-3-4-5-2-6-7-8-9-10-11-13-14",
                new double[]{150.0}, "PIX", true, 1, "true; total=135.0", "VIP com desconto de 10%");
        casoProcessar("CT15", "P6: 1-2-12-13-14 (excecao)", "1-2-12-13-14",
                null, "PIX", false, 1, "false",
                "NPE em precos.length capturada. Passa so porque o objeto e novo (ver CT18)");
        casoProcessar("CT16", "P7: 1-2-6-9-12-13-14 (excecao)", "1-2-6-9-12-13-14",
                new double[]{}, null, false, 1, "false",
                "NPE vinda de calcularAcrescimo (interacao) capturada. Objeto novo (ver CT19)");

        // P8: ramo falso de (total >= 0) - inalcancavel pela API publica; so com test double.
        {
            double[] precos = {};
            ProcessadorPedidos stub = new ProcessadorPedidos() {
                @Override
                public double calcularAcrescimo(String pagamento, double subtotal, int parcelas) {
                    return -100.0; // stub: forca total < 0
                }
            };
            boolean obs = stub.processar(precos, "PIX", false, 1);
            ProcessadorPedidosRastreado r = new ProcessadorPedidosRastreado() {
                @Override
                public double calcularAcrescimo(String pagamento, double subtotal, int parcelas) {
                    return -100.0;
                }
            };
            r.processar(precos, "PIX", false, 1);
            String rota = ProcessadorPedidosRastreado.rota(r.rotaProcessar);
            String observado = obs + "; total=" + MiniTeste.fmt(stub.getUltimoTotal());
            boolean passou = observado.equals("false; total=0.0") && rota.equals("1-2-6-9-10-13-14");
            T.registrar("CT17", "processar", "P8: 1-2-6-9-10-13-14 | percorrido: " + rota,
                    "precos={}, PIX, vip=false, parcelas=1",
                    "subclasse stub: calcularAcrescimo retorna -100", "false; total=0.0", observado, passou,
                    "Ramo inalcancavel sem test double (EST-07)");
        }
    }

    // =====================================================================
    // Limites de laco, valores monetarios e entradas invalidas
    // =====================================================================
    private static void testesLimitesEInvalidos() {
        casoProcessar("CT20", "P2 repetido (laco 3 iteracoes)", "1-2-3-4-5-2-3-4-5-2-3-4-5-2-6-7-8-9-10-11-13-14",
                new double[]{40.0, 60.0, 20.0}, "CREDITO", true, 3, "true; total=116.64",
                "Multiplas iteracoes + VIP + credito parcelado (valor exato em centavos)");
        casoProcessar("CT21", "P2 repetido (2 iteracoes)", "1-2-3-4-5-2-3-4-5-2-6-9-10-11-13-14",
                new double[]{0.1, 0.2}, "PIX", false, 1, "true; total=0.3",
                "DEFEITO EST-10: double para dinheiro (0.1 + 0.2 != 0.3)");
        casoProcessar("CT22", "P3 + P2 (NaN)", "1-2-3-5-2-3-4-5-2-6-9-10-11-13-14",
                new double[]{Double.NaN, 50.0}, "PIX", false, 1, "false (preco invalido)",
                "DEFEITO EST-05: NaN >= 0 e falso -> item descartado em silencio");
        casoProcessar("CT23", "P2 (Infinity)", "1-2-3-4-5-2-6-9-10-11-13-14",
                new double[]{Double.POSITIVE_INFINITY}, "PIX", false, 1, "false (preco invalido)",
                "DEFEITO EST-05: Infinity aceito -> total infinito aprovado");
    }

    private static void casoProcessar(String id, String caminho, String rotaEsperada, double[] precos,
                                      String pagamento, boolean vip, int parcelas,
                                      String esperado, String obs) {
        String entrada = String.format("precos=%s, pagamento=%s, vip=%s, parcelas=%d",
                precos == null ? "null" : java.util.Arrays.toString(precos),
                pagamento == null ? "null" : "\"" + pagamento + "\"", vip, parcelas);
        ProcessadorPedidos p = new ProcessadorPedidos();
        boolean aprovado = p.processar(precos, pagamento, vip, parcelas);
        String observado = aprovado ? "true; total=" + MiniTeste.fmt(p.getUltimoTotal()) : "false";

        ProcessadorPedidosRastreado r = new ProcessadorPedidosRastreado();
        r.processar(precos, pagamento, vip, parcelas);
        String rota = ProcessadorPedidosRastreado.rota(r.rotaProcessar);

        // Para esperados textuais "false (motivo)" compara apenas o booleano.
        String esperadoComparavel = esperado.startsWith("false") ? "false" : esperado;
        boolean passou = observado.equals(esperadoComparavel) && rota.equals(rotaEsperada);
        T.registrar(id, "processar", caminho + " | percorrido: " + rota, entrada,
                "objeto novo (aprovado=false, ultimoTotal=0)", esperado, observado, passou, obs);
    }

    // =====================================================================
    // Interacao entre os metodos e estado dos atributos
    // =====================================================================
    private static void testesInteracaoEEstado() {
        // CT18: pedido valido seguido de pedido com precos == null
        {
            ProcessadorPedidos p = new ProcessadorPedidos();
            p.processar(new double[]{50.0}, "PIX", false, 1);           // P2 -> aprovado = true
            boolean segundo = p.processar(null, "PIX", false, 1);        // P6 -> excecao engolida
            String observado = segundo + "; ultimoTotal=" + MiniTeste.fmt(p.getUltimoTotal());
            T.registrar("CT18", "processar x2", "P2 seguido de P6",
                    "1a: {50.0},PIX ; 2a: precos=null,PIX",
                    "1a chamada aprovada (aprovado=true)", "false", observado,
                    !segundo,
                    "DEFEITO CRITICO EST-01/EST-02: pedido invalido retorna APROVADO (estado da chamada anterior)");
        }
        // CT19: pedido valido seguido de pagamento null (NPE vinda de calcularAcrescimo)
        {
            ProcessadorPedidos p = new ProcessadorPedidos();
            p.processar(new double[]{50.0}, "PIX", false, 1);
            boolean segundo = p.processar(new double[]{999.0}, null, false, 1); // P7
            String observado = segundo + "; ultimoTotal=" + MiniTeste.fmt(p.getUltimoTotal());
            T.registrar("CT19", "processar -> calcularAcrescimo", "P2 seguido de P7 (C5 dentro)",
                    "1a: {50.0},PIX ; 2a: {999.0}, pagamento=null",
                    "1a chamada aprovada", "false", observado,
                    !segundo,
                    "DEFEITO CRITICO EST-02/EST-04: NPE do switch e engolida e o retorno reaproveita o 'true' anterior");
        }
    }
}
