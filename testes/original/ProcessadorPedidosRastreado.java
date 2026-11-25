import java.util.ArrayList;
import java.util.List;

/**
 * COPIA INSTRUMENTADA do codigo original, usada APENAS nos testes.
 *
 * A logica e identica a original/ProcessadorPedidos.java; foram acrescentadas
 * somente marcacoes dos nos do grafo (ver diagramas/) para que cada teste
 * comprove qual caminho percorreu. O codigo original permanece intacto.
 *
 * Nos de calcularAcrescimo: A1..A10  |  Nos de processar: P1..P14
 * (o "for" original foi expresso como while equivalente apenas para marcar
 *  o no da condicao a cada avaliacao; init/condicao/incremento sao os mesmos).
 */
public class ProcessadorPedidosRastreado {
    private double ultimoTotal = 0;
    private boolean aprovado = false;

    public final List<Integer> rotaAcrescimo = new ArrayList<>();
    public final List<Integer> rotaProcessar = new ArrayList<>();

    public double calcularAcrescimo(String pagamento, double subtotal, int parcelas) {
        rotaAcrescimo.clear();
        rotaAcrescimo.add(1);                       // N1: entrada; acrescimo = 0
        double acrescimo = 0;
        rotaAcrescimo.add(2);                       // N2: switch (pagamento)
        if (pagamento == null) {
            rotaAcrescimo.add(10);                  // aresta excepcional 2 -> 10 (NPE propagada)
        }
        switch (pagamento) {                        // lanca NPE se null (mesmo comportamento do original)
            case "PIX":
                rotaAcrescimo.add(3);               // N3: acrescimo = 0; break
                acrescimo = 0;
                break;
            case "CREDITO":
                rotaAcrescimo.add(4);               // N4: if (parcelas > 1)
                if (parcelas > 1) {
                    rotaAcrescimo.add(5);           // N5
                    acrescimo = subtotal * 0.08;
                } else {
                    rotaAcrescimo.add(6);           // N6
                    acrescimo = subtotal * 0.03;
                }
                rotaAcrescimo.add(7);               // N7: break do case CREDITO
                break;
            default:
                rotaAcrescimo.add(8);               // N8: default
                acrescimo = 0;
        }
        rotaAcrescimo.add(9);                       // N9: return acrescimo
        rotaAcrescimo.add(10);                      // N10: saida
        return acrescimo;
    }

    public boolean processar(double[] precos, String pagamento, boolean vip, int parcelas) {
        rotaProcessar.clear();
        rotaProcessar.add(1);                       // N1: subtotal = 0; try; i = 0
        double subtotal = 0;
        try {
            int i = 0;
            while (true) {
                rotaProcessar.add(2);               // N2: i < precos.length (NPE se precos == null)
                if (!(i < precos.length)) {
                    break;                          // aresta 2 -> 6 (termino do laco)
                }
                rotaProcessar.add(3);               // N3: if (precos[i] >= 0)
                if (precos[i] >= 0) {
                    rotaProcessar.add(4);           // N4: subtotal += precos[i]
                    subtotal += precos[i];
                }
                rotaProcessar.add(5);               // N5: i++
                i++;
            }
            rotaProcessar.add(6);                   // N6: vip ?
            if (vip) {
                rotaProcessar.add(7);               // N7: subtotal > 100 ?
                if (subtotal > 100) {
                    rotaProcessar.add(8);           // N8: subtotal *= 0.90
                    subtotal = subtotal * 0.90;
                }
            }
            rotaProcessar.add(9);                   // N9: total = subtotal + calcularAcrescimo(...)
            double total = subtotal + calcularAcrescimo(pagamento, subtotal, parcelas);
            rotaProcessar.add(10);                  // N10: if (total >= 0)
            if (total >= 0) {
                rotaProcessar.add(11);              // N11: ultimoTotal = total; aprovado = true
                ultimoTotal = total;
                aprovado = true;
            }
        } catch (RuntimeException e) {
            rotaProcessar.add(12);                  // N12: catch vazio
        }
        rotaProcessar.add(13);                      // N13: return aprovado
        rotaProcessar.add(14);                      // N14: saida
        return aprovado;
    }

    public double getUltimoTotal() {
        return ultimoTotal;
    }

    /** Formata a rota como "1-2-3-..." para comparacao com o caminho basico. */
    public static String rota(List<Integer> nos) {
        StringBuilder sb = new StringBuilder();
        for (int n : nos) {
            if (sb.length() > 0) sb.append('-');
            sb.append(n);
        }
        return sb.toString();
    }
}
