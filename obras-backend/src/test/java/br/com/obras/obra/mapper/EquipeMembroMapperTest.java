package br.com.obras.obra.mapper;

import br.com.obras.obra.domain.AlocacaoObra;
import br.com.obras.obra.dto.EquipeMembroDto;
import br.com.obras.shared.port.CargoResumo;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** ADR-21: a alocação guarda ids; nome e cargos chegam resolvidos em lote pelo service. */
class EquipeMembroMapperTest {
    private final EquipeMembroMapper mapper = new EquipeMembroMapper();

    @Test
    void mapperCopiaUsuarioCargosOrdenadosEDataInicio() {
        AlocacaoObra alocacao = mock(AlocacaoObra.class);
        when(alocacao.getUsuarioId()).thenReturn(10L);
        when(alocacao.getDataInicio()).thenReturn(LocalDate.of(2026, 1, 10));
        List<CargoResumo> cargos = List.of(new CargoResumo(2L, "Engenheiro"), new CargoResumo(1L, "Analista"));

        assertEquals(
            new EquipeMembroDto(10L, "Ana", List.of("Analista", "Engenheiro"),
                LocalDate.of(2026, 1, 10), "Ativa"),
            mapper.paraDto(alocacao, "Ana", cargos));
    }

    @Test
    void mapperMarcaAlocacaoEncerrada() {
        AlocacaoObra alocacao = mock(AlocacaoObra.class);
        when(alocacao.getUsuarioId()).thenReturn(10L);
        when(alocacao.getDataInicio()).thenReturn(LocalDate.of(2026, 1, 10));
        when(alocacao.getDataFim()).thenReturn(LocalDate.of(2026, 2, 1));

        assertEquals("Encerrada", mapper.paraDto(alocacao, "Ana", List.of()).situacao());
    }

    @Test
    void dtoContinuaComMesmosComponentesDoJson() {
        assertEquals(
            List.of("usuarioId", "nome", "cargos", "dataInicio", "situacao"),
            Arrays.stream(EquipeMembroDto.class.getRecordComponents()).map(RecordComponent::getName).toList());
    }
}
