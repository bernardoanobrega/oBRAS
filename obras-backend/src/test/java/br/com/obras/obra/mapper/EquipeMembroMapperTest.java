package br.com.obras.obra.mapper;

import br.com.obras.obra.domain.AlocacaoObra;
import br.com.obras.obra.dto.EquipeMembroDto;
import br.com.obras.usuario.domain.Cargo;
import br.com.obras.usuario.domain.Usuario;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EquipeMembroMapperTest {
    private final EquipeMembroMapper mapper = new EquipeMembroMapper();

    @Test
    void mapperCopiaUsuarioCargosOrdenadosEDataInicio() {
        Usuario usuario = mock(Usuario.class);
        when(usuario.getId()).thenReturn(10L);
        when(usuario.getNome()).thenReturn("Ana");

        Cargo engenheiro = mock(Cargo.class);
        when(engenheiro.getNome()).thenReturn("Engenheiro");
        Cargo analista = mock(Cargo.class);
        when(analista.getNome()).thenReturn("Analista");

        AlocacaoObra alocacao = mock(AlocacaoObra.class);
        when(alocacao.getUsuario()).thenReturn(usuario);
        when(alocacao.getCargos()).thenReturn(Set.of(engenheiro, analista));
        when(alocacao.getDataInicio()).thenReturn(LocalDate.of(2026, 1, 10));

        assertEquals(
            new EquipeMembroDto(10L, "Ana", List.of("Analista", "Engenheiro"),
                LocalDate.of(2026, 1, 10), "Ativa"),
            mapper.paraDto(alocacao));
    }

    @Test
    void mapperMarcaAlocacaoEncerrada() {
        AlocacaoObra alocacao = mock(AlocacaoObra.class);
        when(alocacao.getUsuario()).thenReturn(mock(Usuario.class));
        when(alocacao.getCargos()).thenReturn(Set.of());
        when(alocacao.getDataInicio()).thenReturn(LocalDate.of(2026, 1, 10));
        when(alocacao.getDataFim()).thenReturn(LocalDate.of(2026, 2, 1));

        assertEquals("Encerrada", mapper.paraDto(alocacao).situacao());
    }

    @Test
    void dtoContinuaComMesmosComponentesDoJson() {
        assertEquals(
            List.of("usuarioId", "nome", "cargos", "dataInicio", "situacao"),
            Arrays.stream(EquipeMembroDto.class.getRecordComponents()).map(RecordComponent::getName).toList());
    }
}
