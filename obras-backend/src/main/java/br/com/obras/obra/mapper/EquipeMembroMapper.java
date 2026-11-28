package br.com.obras.obra.mapper;

import br.com.obras.obra.domain.AlocacaoObra;
import br.com.obras.obra.dto.EquipeMembroDto;
import br.com.obras.usuario.domain.Cargo;
import org.springframework.stereotype.Component;

@Component
public class EquipeMembroMapper {

    public EquipeMembroDto paraDto(AlocacaoObra a) {
        return new EquipeMembroDto(
            a.getUsuario().getId(),
            a.getUsuario().getNome(),
            a.getCargos().stream()
                .map(Cargo::getNome)
                .sorted()
                .toList(),
            a.getDataInicio(),
            a.getDataFim() == null ? "Ativa" : "Encerrada"
        );
    }
}
