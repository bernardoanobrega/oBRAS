package br.com.obras.obra.dto;

import br.com.obras.obra.domain.AlocacaoObra;
import br.com.obras.shared.port.CargoResumo;

import java.time.LocalDate;
import java.util.List;

public record EquipeMembroDto(
    Long usuarioId,
    String nome,
    List<String> cargos,
    LocalDate dataInicio
) {
    public static EquipeMembroDto de(AlocacaoObra a, String nome, List<CargoResumo> cargos) {
        return new EquipeMembroDto(
            a.getUsuarioId(),
            nome,
            cargos.stream().map(CargoResumo::nome).sorted().toList(),
            a.getDataInicio()
        );
    }
}