package br.com.obras.dashboard.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Fotografia de uma obra montada a partir dos módulos (RF-09 e RF-10). Campos de orçamento e cronograma
 * ficam nulos quando a obra ainda não tem esses planos: indicador indisponível não vira zero.
 */
public record SituacaoObra(Long obraId, String obraNome, String statusObra,
                           BigDecimal totalOrcado, BigDecimal totalRealizado, BigDecimal percentualExecutado,
                           String saudeFinanceira, Double avancoFisico, Double avancoPlanejado,
                           Integer desvioPrazoDias, Integer fasesAtrasadas,
                           int materiaisEsgotados, int materiaisAbaixoMinimo, int devolucoesAtrasadas) {

    /** Atraso estimado no término, em dias, a partir do qual o prazo passa a ser crítico. */
    public static final int TOLERANCIA_ATRASO_DIAS = 7;

    private static final Set<String> STATUS_ENCERRADOS = Set.of("CONCLUIDA", "CANCELADA");
    private static final String STATUS_PARALISADA = "PARALISADA";
    private static final String SAUDE_CRITICA = "CRITICA";
    private static final String SAUDE_ATENCAO = "ATENCAO";

    public boolean estaAtiva() {
        return !STATUS_ENCERRADOS.contains(statusObra);
    }

    public boolean possuiOrcamento() {
        return totalOrcado != null;
    }

    /** RF-11: regras de alerta. Obra concluída ou cancelada não gera alerta. */
    public List<Alerta> avaliarAlertas() {
        if (!estaAtiva()) {
            return List.of();
        }
        List<Alerta> alertas = new ArrayList<>();
        avaliarOrcamento(alertas);
        avaliarPrazo(alertas);
        if (materiaisEsgotados > 0) {
            alertas.add(alerta(TipoAlerta.MATERIAL_ESGOTADO,
                    "%d material(is) sem saldo em estoque.".formatted(materiaisEsgotados)));
        }
        if (materiaisAbaixoMinimo > 0) {
            alertas.add(alerta(TipoAlerta.MATERIAL_ABAIXO_MINIMO,
                    "%d material(is) abaixo do estoque mínimo.".formatted(materiaisAbaixoMinimo)));
        }
        if (devolucoesAtrasadas > 0) {
            alertas.add(alerta(TipoAlerta.DEVOLUCAO_ATRASADA,
                    "%d equipamento(s) com devolução vencida.".formatted(devolucoesAtrasadas)));
        }
        if (STATUS_PARALISADA.equals(statusObra)) {
            alertas.add(alerta(TipoAlerta.OBRA_PARALISADA, "A obra está paralisada."));
        }
        return List.copyOf(alertas);
    }

    public SituacaoGeral classificar() {
        return SituacaoGeral.de(avaliarAlertas());
    }

    private void avaliarOrcamento(List<Alerta> alertas) {
        if (SAUDE_CRITICA.equals(saudeFinanceira)) {
            alertas.add(alerta(TipoAlerta.ORCAMENTO_ESTOURADO, "O custo realizado passou do valor orçado."));
        } else if (SAUDE_ATENCAO.equals(saudeFinanceira)) {
            alertas.add(alerta(TipoAlerta.ORCAMENTO_EM_ATENCAO,
                    "A execução atingiu o limite de alerta ou há item acima do orçado."));
        }
    }

    private void avaliarPrazo(List<Alerta> alertas) {
        if (desvioPrazoDias != null && desvioPrazoDias > TOLERANCIA_ATRASO_DIAS) {
            alertas.add(alerta(TipoAlerta.PRAZO_EM_ATRASO,
                    "Término estimado %d dia(s) após o previsto.".formatted(desvioPrazoDias)));
        } else if (fasesAtrasadas != null && fasesAtrasadas > 0) {
            alertas.add(alerta(TipoAlerta.FASES_ATRASADAS,
                    "%d fase(s) atrasada(s) em relação ao planejado.".formatted(fasesAtrasadas)));
        }
    }

    private Alerta alerta(TipoAlerta tipo, String mensagem) {
        return new Alerta(tipo, obraId, obraNome, mensagem);
    }
}
