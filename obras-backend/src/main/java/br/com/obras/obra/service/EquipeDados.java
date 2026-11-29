package br.com.obras.obra.service;

import br.com.obras.obra.domain.AlocacaoObra;
import br.com.obras.shared.port.CargoConsultaPort;
import br.com.obras.shared.port.CargoResumo;
import br.com.obras.shared.port.UsuarioConsultaPort;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Resolve, em lote, os nomes de usuários e de cargos de um conjunto de alocações
 * (ADR-21: a alocação guarda só os ids). Uma chamada a cada port, nunca uma por alocação.
 */
@Component
public class EquipeDados {
    private final UsuarioConsultaPort usuarios;
    private final CargoConsultaPort cargos;

    public EquipeDados(UsuarioConsultaPort usuarios, CargoConsultaPort cargos) {
        this.usuarios = usuarios;
        this.cargos = cargos;
    }

    public Dados de(Collection<AlocacaoObra> alocacoes) {
        if (alocacoes.isEmpty()) return new Dados(Map.of(), Map.of());
        Set<Long> usuarioIds = alocacoes.stream().map(AlocacaoObra::getUsuarioId).collect(Collectors.toSet());
        Set<Long> cargoIds = alocacoes.stream()
            .flatMap(a -> a.getCargoIds().stream())
            .collect(Collectors.toSet());
        Map<Long, CargoResumo> porId = cargoIds.isEmpty() ? Map.of() : cargos.buscarPorIds(cargoIds).stream()
            .collect(Collectors.toMap(CargoResumo::id, Function.identity()));
        return new Dados(usuarios.nomes(usuarioIds), porId);
    }

    /** Nomes já carregados; só consulta mapas em memória. */
    public record Dados(Map<Long, String> nomes, Map<Long, CargoResumo> cargos) {
        public String nome(AlocacaoObra a) {
            return nomes.get(a.getUsuarioId());
        }

        /** Cargos da alocação ordenados por nome (como a API já devolvia). */
        public List<CargoResumo> cargosDe(AlocacaoObra a) {
            return a.getCargoIds().stream()
                .map(cargos::get)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(CargoResumo::nome))
                .toList();
        }
    }
}
