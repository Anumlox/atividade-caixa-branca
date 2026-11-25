import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Processa pedidos de venda: soma os itens, aplica o desconto VIP e o
 * acrescimo da forma de pagamento.
 *
 * <h2>Regras de negocio (mantidas do original e agora documentadas - EST-14)</h2>
 * <ul>
 *   <li>Desconto VIP de 10% somente quando o subtotal for <b>estritamente maior</b> que R$ 100,00.</li>
 *   <li>O acrescimo e calculado sobre o subtotal <b>ja com desconto</b>.</li>
 *   <li>PIX: sem acrescimo. CREDITO: 3% a vista (1 parcela) e 8% parcelado (2 a 12 parcelas).</li>
 * </ul>
 *
 * <h2>Premissas novas (assumidas na revisao; ajustaveis nas constantes)</h2>
 * <ul>
 *   <li>Pedido precisa de pelo menos 1 item; precos devem ser finitos, &gt;= 0 e com no maximo 2 casas.</li>
 *   <li>Parcelas: 1 a {@value #MAX_PARCELAS}; PIX so aceita 1 parcela.</li>
 *   <li>Valores monetarios em {@link BigDecimal}, arredondados a centavos (HALF_UP).</li>
 * </ul>
 *
 * IDs entre colchetes (ex.: [EST-02]) referem-se a planilha PLANO_DE_TESTE.xlsx.
 */
public final class ProcessadorPedidos {   // [EST-18] final: regras nao podem ser alteradas por subclasse

    // [EST-11] numeros magicos viraram constantes nomeadas
    public static final BigDecimal LIMITE_DESCONTO_VIP = new BigDecimal("100.00");
    public static final BigDecimal PERCENTUAL_DESCONTO_VIP = new BigDecimal("0.10");
    public static final BigDecimal TAXA_CREDITO_A_VISTA = new BigDecimal("0.03");
    public static final BigDecimal TAXA_CREDITO_PARCELADO = new BigDecimal("0.08");
    public static final int MAX_PARCELAS = 12;

    private static final int CASAS_MONETARIAS = 2;
    private static final RoundingMode ARREDONDAMENTO = RoundingMode.HALF_UP;
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(CASAS_MONETARIAS);

    // [EST-02][EST-16] estado: guardado e lido sob o mesmo lock (metodos synchronized).
    // Nao existe mais o atributo "aprovado" reaproveitado entre chamadas.
    private BigDecimal ultimoTotalAprovado = ZERO;
    private ResultadoPedido ultimoResultado;

    /**
     * Processa um pedido.
     *
     * @return resultado DESTA chamada: aprovado com os valores, ou reprovado com o motivo.
     *         Nunca reaproveita o resultado de chamadas anteriores.
     */
    public synchronized ResultadoPedido processar(double[] precos, String pagamento, boolean vip, int parcelas) {
        ResultadoPedido resultado;
        try {
            // Validacao primeiro (fail fast): nenhum atributo e alterado antes de tudo estar valido.
            FormaPagamento forma = FormaPagamento.deTexto(pagamento);          // [EST-04][EST-09]
            validarParcelas(forma, parcelas);                                 // [EST-08]
            BigDecimal subtotal = somarItens(precos);                         // [EST-03][EST-05][EST-06]
            BigDecimal desconto = calcularDescontoVip(subtotal, vip);
            BigDecimal base = subtotal.subtract(desconto);
            BigDecimal acrescimo = calcularAcrescimo(forma, base, parcelas);
            // [EST-07] o "if (total >= 0)" foi removido: com entradas validadas o total
            // nunca e negativo, entao o ramo era codigo morto.
            resultado = ResultadoPedido.aprovado(subtotal, desconto, acrescimo, base.add(acrescimo));
            ultimoTotalAprovado = resultado.total();
        } catch (PedidoInvalidoException e) {
            // [EST-01] captura ESPECIFICA e NAO vazia: vira reprovacao com motivo.
            // Outras RuntimeExceptions (bugs) propagam normalmente.
            resultado = ResultadoPedido.reprovado(e.getMessage());
        }
        ultimoResultado = resultado;                                           // [EST-02] sempre o da chamada atual
        return resultado;
    }

    /**
     * Acrescimo da forma de pagamento sobre um valor-base.
     *
     * @throws PedidoInvalidoException se algum argumento for invalido
     */
    public BigDecimal calcularAcrescimo(FormaPagamento forma, BigDecimal base, int parcelas) {
        if (forma == null) {
            throw new PedidoInvalidoException("Forma de pagamento nao informada.");
        }
        if (base == null || base.signum() < 0) {                               // [EST-13]
            throw new PedidoInvalidoException("Valor-base do acrescimo deve ser >= 0. Recebido: " + base);
        }
        validarParcelas(forma, parcelas);
        BigDecimal taxa = switch (forma) {                                     // [EST-12] sem atribuicoes redundantes
            case PIX -> BigDecimal.ZERO;
            case CREDITO -> parcelas > 1 ? TAXA_CREDITO_PARCELADO : TAXA_CREDITO_A_VISTA;
        };
        return base.multiply(taxa).setScale(CASAS_MONETARIAS, ARREDONDAMENTO);
    }

    /**
     * Versao de compatibilidade com a assinatura original (String/double).
     * Mesmo calculo, mas com validacao e valor em centavos.
     *
     * @throws PedidoInvalidoException se algum argumento for invalido
     */
    public double calcularAcrescimo(String pagamento, double subtotal, int parcelas) {
        if (!Double.isFinite(subtotal)) {
            throw new PedidoInvalidoException("Subtotal deve ser um numero finito. Recebido: " + subtotal);
        }
        return calcularAcrescimo(FormaPagamento.deTexto(pagamento), BigDecimal.valueOf(subtotal), parcelas)
                .doubleValue();
    }

    /** Total do ultimo pedido APROVADO (0.00 se nenhum foi aprovado). */
    public synchronized BigDecimal getUltimoTotal() {
        return ultimoTotalAprovado;
    }

    /** Resultado da ultima chamada a {@link #processar}, aprovada ou nao. */
    public synchronized Optional<ResultadoPedido> getUltimoResultado() {
        return Optional.ofNullable(ultimoResultado);
    }

    // --------------------------------------------------------------------
    // Regras auxiliares (cada uma com uma responsabilidade - EST-15)
    // --------------------------------------------------------------------

    private static BigDecimal somarItens(double[] precos) {
        if (precos == null) {                                                  // [EST-03]
            throw new PedidoInvalidoException("Lista de precos nao informada.");
        }
        if (precos.length == 0) {                                              // [EST-06]
            throw new PedidoInvalidoException("Pedido sem itens.");
        }
        BigDecimal soma = ZERO;
        for (int i = 0; i < precos.length; i++) {
            soma = soma.add(converterPreco(precos[i], i));
        }
        return soma;
    }

    private static BigDecimal converterPreco(double preco, int indice) {
        // [EST-05] o original descartava negativos/NaN em silencio e aceitava Infinity
        if (!Double.isFinite(preco)) {
            throw new PedidoInvalidoException("Preco do item " + indice + " nao e um numero finito: " + preco);
        }
        if (preco < 0) {
            throw new PedidoInvalidoException("Preco do item " + indice + " e negativo: " + preco);
        }
        // [EST-10] BigDecimal.valueOf usa a representacao decimal (0.1 -> 0.1, sem 0.1000000000000000055...)
        BigDecimal valor = BigDecimal.valueOf(preco);
        if (valor.stripTrailingZeros().scale() > CASAS_MONETARIAS) {
            throw new PedidoInvalidoException("Preco do item " + indice + " tem mais de 2 casas decimais: " + preco);
        }
        return valor.setScale(CASAS_MONETARIAS, ARREDONDAMENTO);
    }

    private static BigDecimal calcularDescontoVip(BigDecimal subtotal, boolean vip) {
        if (vip && subtotal.compareTo(LIMITE_DESCONTO_VIP) > 0) {
            return subtotal.multiply(PERCENTUAL_DESCONTO_VIP).setScale(CASAS_MONETARIAS, ARREDONDAMENTO);
        }
        return ZERO;
    }

    private static void validarParcelas(FormaPagamento forma, int parcelas) {
        if (parcelas < 1) {
            throw new PedidoInvalidoException("Numero de parcelas deve ser >= 1. Recebido: " + parcelas);
        }
        if (forma == FormaPagamento.PIX && parcelas != 1) {
            throw new PedidoInvalidoException("PIX nao admite parcelamento. Recebido: " + parcelas + " parcelas.");
        }
        if (parcelas > MAX_PARCELAS) {
            throw new PedidoInvalidoException("Maximo de " + MAX_PARCELAS + " parcelas. Recebido: " + parcelas);
        }
    }
}
