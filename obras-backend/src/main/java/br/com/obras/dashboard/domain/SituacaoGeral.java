package br.com.obras.dashboard.domain;

import java.util.List;

/** Situação de uma obra no dashboard: o pior nível entre os seus alertas. */
public enum SituacaoGeral {
    NORMAL,
    ATENCAO,
    CRITICA;

    public static SituacaoGeral de(List<Alerta> alertas) {
        if (alertas.stream().anyMatch(Alerta::ehCritico)) {
            return CRITICA;
        }
        return alertas.isEmpty() ? NORMAL : ATENCAO;
    }
}
