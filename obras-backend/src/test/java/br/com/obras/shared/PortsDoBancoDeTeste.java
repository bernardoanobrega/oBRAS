package br.com.obras.shared;

import br.com.obras.shared.port.CargoConsultaPort;
import br.com.obras.shared.port.CargoResumo;
import br.com.obras.shared.port.UsuarioConsultaPort;
import br.com.obras.shared.port.UsuarioResumo;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Para testes de integração de obra/diário: implementa os ports do módulo usuario
 * lendo direto das tabelas {@code usuario} e {@code cargo} do banco de teste.
 * Desde o ADR-21 os nomes não vêm mais por {@code join fetch}; com este bean o teste
 * continua vendo os nomes reais gravados, sem subir o módulo usuario inteiro.
 */
@TestConfiguration
public class PortsDoBancoDeTeste {

    @Bean
    UsuarioConsultaPort usuarioConsultaPortDoBanco(NamedParameterJdbcTemplate jdbc) {
        return new UsuarioConsultaPort() {
            @Override
            public boolean estaAtivo(Long usuarioId) {
                return Boolean.TRUE.equals(jdbc.query(
                        "SELECT situacao = 'ATIVO' FROM usuario WHERE id = :id", Map.of("id", usuarioId),
                        rs -> rs.next() ? rs.getBoolean(1) : false));
            }

            @Override
            public Optional<String> nome(Long usuarioId) {
                return Optional.ofNullable(nomes(Set.of(usuarioId)).get(usuarioId));
            }

            @Override
            public Map<Long, String> nomes(Set<Long> usuarioIds) {
                Map<Long, String> nomes = new HashMap<>();
                if (usuarioIds.isEmpty()) return nomes;
                jdbc.query("SELECT id, nome FROM usuario WHERE id IN (:ids)", Map.of("ids", usuarioIds),
                        rs -> { nomes.put(rs.getLong("id"), rs.getString("nome")); });
                return nomes;
            }

            @Override
            public List<UsuarioResumo> listarAtivos() {
                return jdbc.query("SELECT id, nome FROM usuario WHERE situacao = 'ATIVO' ORDER BY id", Map.of(),
                        (rs, i) -> new UsuarioResumo(rs.getLong("id"), rs.getString("nome")));
            }
        };
    }

    @Bean
    CargoConsultaPort cargoConsultaPortDoBanco(NamedParameterJdbcTemplate jdbc) {
        return new CargoConsultaPort() {
            @Override
            public List<CargoResumo> buscarPorIds(Set<Long> ids) {
                if (ids.isEmpty()) return List.of();
                return jdbc.query("SELECT id, nome FROM cargo WHERE id IN (:ids)", Map.of("ids", ids),
                        (rs, i) -> new CargoResumo(rs.getLong("id"), rs.getString("nome")));
            }

            @Override
            public List<CargoResumo> listar() {
                return jdbc.query("SELECT id, nome FROM cargo ORDER BY nome", Map.of(),
                        (rs, i) -> new CargoResumo(rs.getLong("id"), rs.getString("nome")));
            }
        };
    }
}
