/**
 * Erro de regra de negocio / dado de entrada invalido em um pedido.
 *
 * E a UNICA excecao que {@link ProcessadorPedidos#processar} converte em
 * pedido reprovado (com o motivo). Qualquer outra RuntimeException e um erro
 * de programacao e continua propagando - nada e engolido (corrige EST-01).
 */
public class PedidoInvalidoException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    public PedidoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
