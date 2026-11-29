package br.com.obras.shared.port;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Obra e equipe para o módulo diario, sem ele importar o módulo obra (ADR-21/22).
 * Implementada pelo módulo obra.
 */
public interface ObraEquipePort {

    /** Lança RecursoNaoEncontradoException (404) se a obra não existe ou foi excluída. */
    void exigirObra(Long obraId);

    /** Alocação ativa do usuário na obra (o autor de uma ocorrência). */
    Optional<AlocacaoResumo> alocacaoAtiva(Long obraId, Long usuarioId);

    /** Alocações ativas da obra entre os ids informados (a equipe presente). */
    List<AlocacaoResumo> alocacoesAtivasPorIds(Long obraId, Set<Long> alocacaoIds);

    /** Resumo com nome de alocações ativas ou encerradas, em lote, por id (para exibir diários antigos). */
    Map<Long, AlocacaoResumo> resumos(Collection<Long> alocacaoIds);
}
