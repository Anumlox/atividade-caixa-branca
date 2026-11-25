import java.util.Locale;

/**
 * Formas de pagamento aceitas.
 *
 * [EST-09] No original, qualquer texto fora de "PIX"/"CREDITO" caia no
 * {@code default} com acrescimo zero (inclusive "credito" em minusculas).
 * Agora a forma e um tipo fechado: texto desconhecido e rejeitado com
 * mensagem explicita, e uma nova forma exige incluir uma constante aqui.
 */
public enum FormaPagamento {
    PIX,
    CREDITO;

    /**
     * Converte o texto recebido (ignora maiusculas/minusculas e espacos nas pontas).
     *
     * @throws PedidoInvalidoException se o texto for nulo, vazio ou nao suportado
     */
    public static FormaPagamento deTexto(String texto) {
        if (texto == null || texto.isBlank()) {                        // [EST-04] null nao chega ao switch
            throw new PedidoInvalidoException("Forma de pagamento nao informada.");
        }
        String normalizado = texto.trim().toUpperCase(Locale.ROOT);
        for (FormaPagamento forma : values()) {
            if (forma.name().equals(normalizado)) {
                return forma;
            }
        }
        throw new PedidoInvalidoException(
                "Forma de pagamento nao suportada: '" + texto + "'. Use PIX ou CREDITO.");
    }
}
