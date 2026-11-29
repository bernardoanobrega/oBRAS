package br.com.obras.obra.mapper;

import br.com.obras.obra.domain.AlocacaoObra;
import br.com.obras.obra.dto.AlocacaoObraDto;
import br.com.obras.shared.port.CargoResumo;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AlocacaoObraMapper {
    /** Nome e cargos já vêm resolvidos em lote pelo service (ADR-21). */
    public AlocacaoObraDto paraDto(AlocacaoObra alocacao, String nome, List<CargoResumo> cargos) {
        return AlocacaoObraDto.de(alocacao, nome, cargos);
    }
}
