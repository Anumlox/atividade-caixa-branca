import java.math.BigDecimal;
import java.util.Objects;

/**
 * Resultado imutavel do processamento de UM pedido.
 *
 * [EST-15] O original devolvia apenas {@code boolean}, sem motivo da
 * reprovacao ("falta de mensagem de retorno"). Agora cada chamada devolve
 * seu proprio resultado, com a decomposicao dos valores ou o motivo.
 *
 * @param aprovado  se o pedido foi aceito
 * @param subtotal  soma dos itens (0.00 quando reprovado)
 * @param desconto  desconto VIP aplicado (0.00 quando nao se aplica)
 * @param acrescimo acrescimo da forma de pagamento
 * @param total     subtotal - desconto + acrescimo
 * @param motivo    motivo da reprovacao; {@code null} quando aprovado
 */
public record ResultadoPedido(boolean aprovado, BigDecimal subtotal, BigDecimal desconto,
                              BigDecimal acrescimo, BigDecimal total, String motivo) {

    private static final BigDecimal ZERO = new BigDecimal("0.00");

    public ResultadoPedido {
        Objects.requireNonNull(subtotal, "subtotal");
        Objects.requireNonNull(desconto, "desconto");
        Objects.requireNonNull(acrescimo, "acrescimo");
        Objects.requireNonNull(total, "total");
        if (!aprovado && (motivo == null || motivo.isBlank())) {
            throw new IllegalArgumentException("Pedido reprovado precisa de motivo.");
        }
    }

    static ResultadoPedido aprovado(BigDecimal subtotal, BigDecimal desconto,
                                    BigDecimal acrescimo, BigDecimal total) {
        return new ResultadoPedido(true, subtotal, desconto, acrescimo, total, null);
    }

    static ResultadoPedido reprovado(String motivo) {
        return new ResultadoPedido(false, ZERO, ZERO, ZERO, ZERO, motivo);
    }
}
