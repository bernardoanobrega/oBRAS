package br.com.obras.obra.service;

import br.com.obras.obra.domain.AlocacaoObra;
import br.com.obras.obra.domain.Obra;
import br.com.obras.obra.dto.AlocacaoObraDto;
import br.com.obras.obra.dto.NovaAlocacaoDto;
import br.com.obras.obra.mapper.AlocacaoObraMapper;
import br.com.obras.obra.repository.AlocacaoObraRepository;
import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.port.CargoConsultaPort;
import br.com.obras.shared.port.CargoResumo;
import br.com.obras.shared.port.UsuarioConsultaPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AlocacaoObraServiceTest {
    private static final long OBRA_ID = 1L;
    private static final long USUARIO_ID = 10L;
    private static final long CARGO_ID = 20L;

    @Mock private ObraService obras;
    @Mock private AlocacaoObraRepository alocacoes;
    @Mock private UsuarioConsultaPort usuarios;
    @Mock private CargoConsultaPort cargos;
    private AlocacaoObraService service;

    private final Obra obra = mock(Obra.class);
    // ADR-21: a alocação guarda ids; nome e cargos vêm dos ports (mockados aqui)
    private final Long usuario = USUARIO_ID;
    private final Long cargo = CARGO_ID;

    /** Relógio fixo (ADR-26): o teste não depende do dia nem do fuso da máquina. */
    private static final LocalDate HOJE = LocalDate.of(2026, 6, 15);
    private static final Clock CLOCK = Clock.fixed(
            HOJE.atTime(10, 0).atZone(ZoneId.of("America/Sao_Paulo")).toInstant(), ZoneId.of("America/Sao_Paulo"));

    @BeforeEach
    void setup() {
        service = new AlocacaoObraService(obras, alocacoes, usuarios, cargos,
                new AlocacaoObraMapper(), new EquipeDados(usuarios, cargos), CLOCK);

        when(obras.obterEntidade(anyLong())).thenReturn(obra);
        when(usuarios.estaAtivo(USUARIO_ID)).thenReturn(true);
        when(usuarios.nomes(anySet())).thenReturn(Map.of(USUARIO_ID, "Ana"));
        when(alocacoes.findAtivaPorUsuario(anyLong(), anyLong())).thenReturn(Optional.empty());
        when(cargos.buscarPorIds(anySet())).thenReturn(List.of(new CargoResumo(CARGO_ID, "Engenheiro")));
        when(alocacoes.saveAndFlush(any())).thenAnswer(invocacao -> invocacao.getArgument(0));
    }

    @Test
    void alocaUsuarioAtivoComCargos() {
        AlocacaoObraDto dto = service.alocar(OBRA_ID, nova(Set.of(CARGO_ID)));

        assertAll(
                () -> assertEquals("Ana", dto.nome()),
                () -> assertEquals(List.of(CARGO_ID), dto.cargos().stream().map(c -> c.id()).toList()),
                () -> assertTrue(dto.dataInicio().equals(HOJE))
        );
    }

    @Test
    void rejeitaUsuarioInativo() {
        when(usuarios.estaAtivo(USUARIO_ID)).thenReturn(false);

        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> service.alocar(OBRA_ID, nova(Set.of(CARGO_ID))));

        assertEquals("Usuário inexistente ou inativo", erro.getMessage());
    }

    @Test
    void rejeitaCargosVazios() {
        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> service.alocar(OBRA_ID, nova(Set.of())));

        assertEquals("A alocação exige ao menos um cargo", erro.getMessage());
    }

    @Test
    void rejeitaCargoInexistente() {
        when(cargos.buscarPorIds(Set.of(999L))).thenReturn(List.of());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.alocar(OBRA_ID, nova(Set.of(999L))));
    }

    @Test
    void rejeitaAlocacaoAtivaDuplicada() {
        when(alocacoes.findAtivaPorUsuario(OBRA_ID, USUARIO_ID))
                .thenReturn(Optional.of(mock(AlocacaoObra.class)));

        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> service.alocar(OBRA_ID, nova(Set.of(CARGO_ID))));

        assertEquals("Usuário já possui alocação ativa nesta obra", erro.getMessage());
    }

    @Test
    void dataInicioEhHoje() {
        service.alocar(OBRA_ID, nova(Set.of(CARGO_ID)));

        ArgumentCaptor<AlocacaoObra> captor = ArgumentCaptor.forClass(AlocacaoObra.class);
        org.mockito.Mockito.verify(alocacoes).saveAndFlush(captor.capture());
        assertEquals(HOJE, captor.getValue().getDataInicio());
    }

    @Test
    void rejeitaAlocacaoDuplicadaNaMesmaObra() {
        when(alocacoes.findAtivaPorUsuario(OBRA_ID, USUARIO_ID))
                .thenReturn(Optional.of(mock(AlocacaoObra.class)));

        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> service.alocar(OBRA_ID, nova(Set.of(CARGO_ID))));

        assertEquals("Usuário já possui alocação ativa nesta obra", erro.getMessage());
    }

    @Test
    void encerraAlocacaoAtivaComDataDeHoje() {
        AlocacaoObra alocacao = alocacaoAtiva();
        when(alocacoes.buscarAtiva(OBRA_ID, 100L)).thenReturn(Optional.of(alocacao));

        service.encerrar(OBRA_ID, 100L);

        ArgumentCaptor<AlocacaoObra> captor = ArgumentCaptor.forClass(AlocacaoObra.class);
        org.mockito.Mockito.verify(alocacoes).save(captor.capture());
        assertAll(
                () -> assertEquals(HOJE, captor.getValue().getDataFim()),
                () -> org.junit.jupiter.api.Assertions.assertFalse(captor.getValue().estaAtiva())
        );
    }

    @Test
    void rejeitaEncerrarAlocacaoJaEncerrada() {
        AlocacaoObra encerrada = AlocacaoObra.criarEncerrada(obra, usuario,
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 2), Set.of(cargo));
        when(alocacoes.buscarAtiva(OBRA_ID, 100L)).thenReturn(Optional.of(encerrada));

        RegraNegocioException erro = assertThrows(RegraNegocioException.class,
                () -> service.encerrar(OBRA_ID, 100L));

        assertEquals("A alocação já está encerrada", erro.getMessage());
    }

    @Test
    void rejeitaEncerrarAlocacaoDeOutraObra() {
        when(alocacoes.buscarAtiva(OBRA_ID, 100L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.encerrar(OBRA_ID, 100L));
    }

    @Test
    void novaAlocacaoAposEncerramentoEhPermitida() {
        AlocacaoObra encerrada = alocacaoAtiva();
        encerrada.encerrar(HOJE);
        when(alocacoes.buscarAtiva(OBRA_ID, 100L)).thenReturn(Optional.empty());

        AlocacaoObraDto nova = service.alocar(OBRA_ID, nova(Set.of(CARGO_ID)));

        assertEquals("Ana", nova.nome());
    }

    private AlocacaoObra alocacaoAtiva() {
        return AlocacaoObra.criar(obra, usuario, LocalDate.of(2026, 1, 1), Set.of(cargo));
    }

    private NovaAlocacaoDto nova(Set<Long> cargoIds) {
        return new NovaAlocacaoDto(USUARIO_ID, List.copyOf(cargoIds));
    }
}
