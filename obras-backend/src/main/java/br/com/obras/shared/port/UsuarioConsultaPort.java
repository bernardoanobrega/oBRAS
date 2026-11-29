package br.com.obras.shared.port;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Consultas a usuários para outros módulos. Implementada pelo módulo usuario (ADR-22: só records). */
public interface UsuarioConsultaPort {

    boolean estaAtivo(Long usuarioId);

    Optional<String> nome(Long usuarioId);

    /** Nomes em lote (uma consulta), por id. Ids inexistentes ficam fora do mapa. */
    Map<Long, String> nomes(Set<Long> usuarioIds);

    List<UsuarioResumo> listarAtivos();
}
