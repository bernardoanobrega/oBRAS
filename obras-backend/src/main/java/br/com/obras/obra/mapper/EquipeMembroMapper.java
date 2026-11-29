package br.com.obras.obra.mapper;

import br.com.obras.obra.domain.AlocacaoObra;
import br.com.obras.obra.dto.EquipeMembroDto;
import br.com.obras.shared.port.CargoResumo;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EquipeMembroMapper {

    /** Nome e cargos já vêm resolvidos em lote pelo service (ADR-21: a alocação só tem os ids). */
    public EquipeMembroDto paraDto(AlocacaoObra a, String nome, List<CargoResumo> cargos) {
        return new EquipeMembroDto(
            a.getUsuarioId(),
            nome,
            cargos.stream().map(CargoResumo::nome).sorted().toList(),
            a.getDataInicio(),
            a.getDataFim() == null ? "Ativa" : "Encerrada"
        );
    }
}
