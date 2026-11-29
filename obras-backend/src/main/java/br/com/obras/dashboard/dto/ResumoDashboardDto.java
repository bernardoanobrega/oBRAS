package br.com.obras.dashboard.dto;

import br.com.obras.dashboard.domain.IndicadoresCarteira;

import java.math.BigDecimal;

public record ResumoDashboardDto(int totalObras, int obrasAtivas, BigDecimal totalOrcado,
                                 BigDecimal totalRealizado, BigDecimal percentualExecutado,
                                 Double avancoFisicoMedio, int alertasCriticos, int alertasAtencao) {

    public static ResumoDashboardDto de(IndicadoresCarteira carteira) {
        return new ResumoDashboardDto(carteira.totalObras(), carteira.obrasAtivas(), carteira.totalOrcado(),
                carteira.totalRealizado(), carteira.percentualExecutado(), carteira.avancoFisicoMedio(),
                carteira.alertasCriticos(), carteira.alertasAtencao());
    }
}
