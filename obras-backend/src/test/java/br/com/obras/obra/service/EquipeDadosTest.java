package br.com.obras.obra.service;

import br.com.obras.obra.domain.AlocacaoObra;
import br.com.obras.obra.domain.Obra;
import br.com.obras.shared.port.CargoConsultaPort;
import br.com.obras.shared.port.CargoResumo;
import br.com.obras.shared.port.UsuarioConsultaPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** ADR-21: nomes de usuários e cargos de várias alocações vêm em lote, sem N+1. */
@ExtendWith(MockitoExtension.class)
class EquipeDadosTest {
    @Mock private UsuarioConsultaPort usuarios;
    @Mock private CargoConsultaPort cargos;

    @Test
    void umaChamadaPorPortParaVariasAlocacoes() {
        Obra obra = mock(Obra.class);
        AlocacaoObra ana = AlocacaoObra.criar(obra, 1L, LocalDate.of(2026, 1, 1), Set.of(20L, 21L));
        AlocacaoObra bruno = AlocacaoObra.criar(obra, 2L, LocalDate.of(2026, 1, 1), Set.of(21L));
        when(usuarios.nomes(Set.of(1L, 2L))).thenReturn(Map.of(1L, "Ana", 2L, "Bruno"));
        when(cargos.buscarPorIds(Set.of(20L, 21L))).thenReturn(List.of(
                new CargoResumo(20L, "Engenheiro"), new CargoResumo(21L, "Almoxarife")));

        EquipeDados.Dados dados = new EquipeDados(usuarios, cargos).de(List.of(ana, bruno));

        assertAll(
                () -> assertEquals("Ana", dados.nome(ana)),
                () -> assertEquals("Bruno", dados.nome(bruno)),
                () -> assertEquals(List.of("Almoxarife", "Engenheiro"),
                        dados.cargosDe(ana).stream().map(CargoResumo::nome).toList(), "ordem alfabética"),
                () -> verify(usuarios, times(1)).nomes(Set.of(1L, 2L)),
                () -> verify(cargos, times(1)).buscarPorIds(Set.of(20L, 21L))
        );
    }

    @Test
    void semAlocacoesNaoConsultaNada() {
        EquipeDados.Dados dados = new EquipeDados(usuarios, cargos).de(List.of());

        assertEquals(Map.of(), dados.nomes());
        verifyNoInteractions(usuarios, cargos);
    }
}
