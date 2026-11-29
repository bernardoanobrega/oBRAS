package br.com.obras.obra.mapper;

import br.com.obras.obra.domain.AlocacaoObra;
import br.com.obras.obra.dto.AlocacaoObraDto;
import br.com.obras.obra.service.EquipeDados;
import br.com.obras.shared.port.CargoResumo;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AlocacaoObraMapperTest {
    private final AlocacaoObraMapper mapper = new AlocacaoObraMapper();

    /**
     * ADR-21: a alocação guarda só os ids; nome e cargos chegam resolvidos em lote
     * (EquipeDados.Dados), e os cargos saem ordenados por nome, como antes.
     */
    @Test
    void mapperIncluiCargosENomeDoUsuario() {
        AlocacaoObra alocacao = alocacao();
        EquipeDados.Dados dados = new EquipeDados.Dados(
                Map.of(10L, "Ana"),
                Map.of(2L, new CargoResumo(2L, "Engenheiro"), 1L, new CargoResumo(1L, "Analista")));

        AlocacaoObraDto dto = mapper.paraDto(alocacao, dados.nome(alocacao), dados.cargosDe(alocacao));

        assertAll(
                () -> assertEquals(10L, dto.usuarioId()),
                () -> assertEquals("Ana", dto.nome()),
                () -> assertEquals("Ana", dto.nomeUsuario()),
                () -> assertEquals(List.of(1L, 2L), dto.cargos().stream().map(c -> c.id()).toList()),
                () -> assertEquals(List.of("Analista", "Engenheiro"),
                        dto.cargos().stream().map(c -> c.nome()).toList()),
                () -> assertEquals(LocalDate.of(2026, 1, 10), dto.dataInicio())
        );
    }

    private AlocacaoObra alocacao() {
        AlocacaoObra alocacao = new AlocacaoObra();
        ReflectionTestUtils.setField(alocacao, "id", 100L);
        ReflectionTestUtils.setField(alocacao, "usuarioId", 10L);
        ReflectionTestUtils.setField(alocacao, "dataInicio", LocalDate.of(2026, 1, 10));
        ReflectionTestUtils.setField(alocacao, "cargoIds", new java.util.HashSet<>(Set.of(2L, 1L)));
        return alocacao;
    }
}
