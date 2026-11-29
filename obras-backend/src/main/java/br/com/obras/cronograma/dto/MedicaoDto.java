package br.com.obras.cronograma.dto;

import br.com.obras.cronograma.domain.Fase;
import br.com.obras.cronograma.domain.Medicao;
import br.com.obras.cronograma.domain.enums.StatusMedicao;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MedicaoDto(Long id, Long faseId, String faseCodigo, String faseNome, String descricaoServico,
                         String unidade, BigDecimal quantidadeExecutada, LocalDate dataAfericao,
                         String observacao, Long aferidorId, StatusMedicao status, Long avaliadorId,
                         LocalDate dataAvaliacao, String motivoRejeicao) {

    public static MedicaoDto de(Medicao medicao) {
        Fase fase = medicao.getFase();
        return new MedicaoDto(medicao.getId(), fase.getId(), String.format("F-%02d", fase.getOrdem()),
                fase.getNome(), medicao.getDescricaoServico(), medicao.getUnidade(),
                medicao.getQuantidadeExecutada(), medicao.getDataAfericao(), medicao.getObservacao(),
                medicao.getAferidorId(), medicao.getStatus(), medicao.getAvaliadorId(),
                medicao.getDataAvaliacao(), medicao.getMotivoRejeicao());
    }
}
