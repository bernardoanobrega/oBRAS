package br.com.obras.obra.service;

import br.com.obras.obra.domain.AlocacaoObra;
import br.com.obras.obra.repository.AlocacaoObraRepository;
import br.com.obras.shared.port.AlocacaoResumo;
import br.com.obras.shared.port.ObraEquipePort;
import br.com.obras.shared.port.UsuarioConsultaPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Implementa o {@link ObraEquipePort} para o módulo diario não importar o módulo obra
 * (ADR-21/22). Os nomes vêm em lote do {@link UsuarioConsultaPort}.
 */
@Component
public class ObraEquipeAdapter implements ObraEquipePort {
    private final ObraService obras;
    private final AlocacaoObraRepository alocacoes;
    private final UsuarioConsultaPort usuarios;

    public ObraEquipeAdapter(ObraService obras, AlocacaoObraRepository alocacoes, UsuarioConsultaPort usuarios) {
        this.obras = obras;
        this.alocacoes = alocacoes;
        this.usuarios = usuarios;
    }

    @Override
    @Transactional(readOnly = true)
    public void exigirObra(Long obraId) {
        obras.obterEntidade(obraId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AlocacaoResumo> alocacaoAtiva(Long obraId, Long usuarioId) {
        return obras.alocacaoAtiva(obraId, usuarioId).map(a -> resumir(List.of(a)).get(a.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AlocacaoResumo> alocacoesAtivasPorIds(Long obraId, Set<Long> alocacaoIds) {
        return List.copyOf(resumir(obras.alocacoesAtivasPorIds(obraId, alocacaoIds)).values());
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, AlocacaoResumo> resumos(Collection<Long> alocacaoIds) {
        if (alocacaoIds.isEmpty()) return Map.of();
        return resumir(alocacoes.findAllById(new HashSet<>(alocacaoIds)));
    }

    private Map<Long, AlocacaoResumo> resumir(List<AlocacaoObra> lista) {
        if (lista.isEmpty()) return Map.of();
        Map<Long, String> nomes = usuarios.nomes(
            lista.stream().map(AlocacaoObra::getUsuarioId).collect(Collectors.toSet()));
        return lista.stream()
            .map(a -> new AlocacaoResumo(a.getId(), a.getUsuarioId(), nomes.get(a.getUsuarioId())))
            .collect(Collectors.toMap(AlocacaoResumo::alocacaoId, Function.identity()));
    }
}
