package br.com.obras.obra.dto;

import br.com.obras.obra.domain.AlocacaoObra;
import br.com.obras.shared.port.CargoResumo;

import java.time.LocalDate;
import java.util.List;

public record AlocacaoObraDto(
        Long id,
        Long usuarioId,
        String nome,
        String nomeUsuario,
        LocalDate dataInicio,
        LocalDate dataFim,
        List<CargoDto> cargos
) {
    /** Nome e cargos vêm resolvidos pelo service (ADR-21: a alocação só tem os ids). */
    public static AlocacaoObraDto de(AlocacaoObra alocacao, String nome, List<CargoResumo> cargos) {
        return new AlocacaoObraDto(alocacao.getId(), alocacao.getUsuarioId(),
                nome, nome, alocacao.getDataInicio(), alocacao.getDataFim(),
                cargos.stream().map(CargoDto::de).toList());
    }
}
