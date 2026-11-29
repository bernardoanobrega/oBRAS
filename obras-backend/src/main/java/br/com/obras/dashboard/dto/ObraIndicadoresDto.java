package br.com.obras.dashboard.dto;

import br.com.obras.dashboard.domain.SituacaoGeral;
import br.com.obras.dashboard.domain.SituacaoObra;

import java.math.BigDecimal;

/** Linha do dashboard por obra. Indicador nulo: a obra ainda não tem orçamento ou cronograma. */
public record ObraIndicadoresDto(Long obraId, String nome, String status, BigDecimal totalOrcado,
                                 BigDecimal totalRealizado, BigDecimal percentualExecutado,
                                 String saudeFinanceira, Double avancoFisico, Double avancoPlanejado,
                                 Integer desvioPrazoDias, Integer fasesAtrasadas, SituacaoGeral situacao,
                                 int quantidadeAlertas) {

    public static ObraIndicadoresDto de(SituacaoObra obra) {
        return new ObraIndicadoresDto(obra.obraId(), obra.obraNome(), obra.statusObra(), obra.totalOrcado(),
                obra.totalRealizado(), obra.percentualExecutado(), obra.saudeFinanceira(), obra.avancoFisico(),
                obra.avancoPlanejado(), obra.desvioPrazoDias(), obra.fasesAtrasadas(), obra.classificar(),
                obra.avaliarAlertas().size());
    }
}
