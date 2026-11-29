package br.com.obras.dashboard.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;

/**
 * Indicadores consolidados das obras do dashboard (RF-12). Valores financeiros e avanço médio contam só obras
 * ativas: cancelar a obra não cancela o orçamento dela, e uma obra encerrada distorceria a carteira atual.
 */
public record IndicadoresCarteira(int totalObras, int obrasAtivas, BigDecimal totalOrcado,
                                  BigDecimal totalRealizado, BigDecimal percentualExecutado,
                                  Double avancoFisicoMedio, int alertasCriticos, int alertasAtencao) {

    private static final BigDecimal CEM = new BigDecimal("100");
    private static final int CASAS_PERCENTUAL = 2;
    private static final double FATOR_UMA_CASA = 10.0;

    public static IndicadoresCarteira consolidar(List<SituacaoObra> obras, List<Alerta> alertas) {
        List<SituacaoObra> ativas = obras.stream().filter(SituacaoObra::estaAtiva).toList();
        List<SituacaoObra> comOrcamento = ativas.stream().filter(SituacaoObra::possuiOrcamento).toList();
        BigDecimal orcado = somar(comOrcamento.stream().map(SituacaoObra::totalOrcado).toList());
        BigDecimal realizado = somar(comOrcamento.stream().map(SituacaoObra::totalRealizado).toList());
        int criticos = (int) alertas.stream().filter(Alerta::ehCritico).count();
        return new IndicadoresCarteira(obras.size(), ativas.size(), orcado, realizado, percentual(realizado, orcado),
                mediaAvanco(ativas), criticos, alertas.size() - criticos);
    }

    private static BigDecimal somar(List<BigDecimal> valores) {
        return valores.stream().filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal percentual(BigDecimal parte, BigDecimal total) {
        if (total.signum() == 0) {
            return null;
        }
        return parte.multiply(CEM).divide(total, CASAS_PERCENTUAL, RoundingMode.HALF_UP);
    }

    private static Double mediaAvanco(List<SituacaoObra> obras) {
        OptionalDouble media = obras.stream()
                .map(SituacaoObra::avancoFisico)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average();
        if (media.isEmpty()) {
            return null;
        }
        return Math.round(media.getAsDouble() * FATOR_UMA_CASA) / FATOR_UMA_CASA;
    }
}
