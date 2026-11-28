package br.com.obras.orcamento.service;

import br.com.obras.orcamento.dto.OrcamentoDto;
import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import br.com.obras.shared.port.OrcamentoPainelPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
public class OrcamentoPainelAdapter implements OrcamentoPainelPort {
    private final OrcamentoService orcamentos;

    public OrcamentoPainelAdapter(OrcamentoService orcamentos) {
        this.orcamentos = orcamentos;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Resumo> resumoDaObra(Long obraId) {
        try {
            OrcamentoDto dto = orcamentos.buscarPorObra(obraId);
            return Optional.of(new Resumo(
                dto.indicadores().totalOrcado(),
                dto.indicadores().totalRealizado(),
                dto.percentualLimiteAlerta()
            ));
        } catch (RecursoNaoEncontradoException e) {
            return Optional.empty();
        }
    }
}
