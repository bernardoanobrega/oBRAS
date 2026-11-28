package br.com.obras.obra.repository;

import br.com.obras.obra.domain.AlocacaoObra;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface AlocacaoObraRepository extends JpaRepository<AlocacaoObra, Long> {
    @Query("""
        select distinct a
            from AlocacaoObra a
            left join fetch a.cargoIds
        where a.obra.id = :obraId
            and a.dataFim is null            
    """)
    List<AlocacaoObra> findEquipeAtiva(@Param("obraId") Long obraId);

    @Query("""
        select a from AlocacaoObra a
        where a.obra.id = :obraId
          and a.dataFim is null
          and a.usuarioId = :usuarioId
    """)
    Optional<AlocacaoObra> findAtivaPorUsuario(
        @Param("obraId") Long obraId,
        @Param("usuarioId") Long usuarioId
    );

    @Query("""
        select a from AlocacaoObra a
        where a.obra.id = :obraId
          and a.dataFim is null
          and a.id in :ids
    """)
    List<AlocacaoObra> findAtivasPorIds(@Param("obraId") Long obraId, @Param("ids") Set<Long> ids);

    /** Ids dos usuários com alocação ativa na obra (para listar candidatos sem N+1). */
    @Query("select a.usuarioId from AlocacaoObra a where a.obra.id = :obraId and a.dataFim is null")
    Set<Long> usuarioIdsAtivos(@Param("obraId") Long obraId);

    default List<AlocacaoObra> listarPorObra(Long obraId) {
        return findEquipeAtiva(obraId);
    }

    @Query("""
        select distinct a from AlocacaoObra a
        left join fetch a.cargoIds
        where a.obra.id = :obraId and a.id = :alocacaoId and a.dataFim is null
    """)
    Optional<AlocacaoObra> buscarAtiva(@Param("obraId") Long obraId,
                                       @Param("alocacaoId") Long alocacaoId);
}
