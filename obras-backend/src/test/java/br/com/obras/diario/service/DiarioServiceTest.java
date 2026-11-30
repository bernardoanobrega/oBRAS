package br.com.obras.diario.service;

import br.com.obras.auditoria.domain.AcaoAuditoria;
import br.com.obras.auditoria.domain.Auditavel;
import br.com.obras.auditoria.domain.RegistroAuditoria;
import br.com.obras.auditoria.service.AuditoriaService;
import br.com.obras.diario.domain.Clima;
import br.com.obras.diario.domain.RegistroDiario;
import br.com.obras.diario.dto.AlterarDiarioDto;
import br.com.obras.diario.dto.NovoDiarioDto;
import br.com.obras.diario.mapper.DiarioMapper;
import br.com.obras.diario.repository.ContagemOcorrencias;
import br.com.obras.diario.repository.OcorrenciaRepository;
import br.com.obras.diario.repository.RegistroDiarioRepository;
import br.com.obras.diario.repository.RegistroFotograficoRepository;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.port.AlocacaoResumo;
import br.com.obras.shared.port.ObraEquipePort;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static br.com.obras.diario.service.DadosDiario.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DiarioServiceTest {
    @Mock private RegistroDiarioRepository diarios;
    @Mock private OcorrenciaRepository ocorrencias;
    @Mock private RegistroFotograficoRepository fotos;
    @Mock private ObraEquipePort obras;
    @Mock private AuditoriaService auditoria;
    private DiarioService service;

    @BeforeEach
    void preparar() {
        autenticar();
        service = new DiarioService(diarios, ocorrencias, fotos, obras, auditoria, new DiarioMapper(), CLOCK);
    }

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void criarDiarioSalvaEquipePresente() {
        when(diarios.buscarAtivoPorData(OBRA_ID, DATA)).thenReturn(Optional.empty());
        AlocacaoResumo alocacao = alocacao(7L);
        when(obras.alocacoesAtivasPorIds(OBRA_ID, Set.of(7L))).thenReturn(List.of(alocacao));
        when(obras.resumos(Set.of(7L))).thenReturn(Map.of(7L, alocacao)); // nomes em lote (ADR-21)
        when(auditoria.criar(any(AcaoAuditoria.class), isNull())).thenAnswer(i -> auditavel(100L));
        when(diarios.saveAndFlush(any(RegistroDiario.class))).thenAnswer(i -> i.getArgument(0));

        var dto = new NovoDiarioDto(DATA, Clima.ENSOLARADO, "Concretagem", Set.of(7L));
        var result = service.criar(OBRA_ID, dto);

        assertEquals(Clima.ENSOLARADO.name(), result.clima());
        assertEquals(7L, result.equipePresente().get(0).alocacaoId());
        assertEquals("Maria", result.equipePresente().get(0).nome());
        verify(auditoria).criar(AcaoAuditoria.CRIACAO, null);
    }

    @Test
    void criarDiarioDuplicadoLancaRegraNegocio() {
        when(diarios.buscarAtivoPorData(OBRA_ID, DATA)).thenReturn(Optional.of(diario(auditavel(1L))));

        var dto = new NovoDiarioDto(DATA, Clima.NUBLADO, "Duplicado", Set.of());

        RegraNegocioException e = assertThrows(
            RegraNegocioException.class, () -> service.criar(OBRA_ID, dto)
        );
        assertEquals("Já existe registro para o dia", e.getMessage());
        verify(diarios, never()).saveAndFlush(any());
    }

    /** ADR-25: a entidade gera o registro com os campos alterados; o service só grava. */
    @Test
    void editarDiarioAuditaCamposAlteradosNoHorarioDoClock() {
        RegistroDiario diario = diario(auditavel(100L));
        ReflectionTestUtils.setField(diario, "versao", 3L);
        when(diarios.buscar(OBRA_ID, 100L)).thenReturn(Optional.of(diario));
        when(diarios.saveAndFlush(diario)).thenReturn(diario);

        service.editar(OBRA_ID, 100L, new AlterarDiarioDto(Clima.CHUVA_FORTE, "Registro", Set.of(), 3L));

        ArgumentCaptor<RegistroAuditoria> registro = ArgumentCaptor.forClass(RegistroAuditoria.class);
        verify(auditoria).registrar(registro.capture());
        assertAll(
            () -> assertEquals(AcaoAuditoria.EDICAO, registro.getValue().getAcao()),
            () -> assertEquals(USUARIO_ID, registro.getValue().getUsuarioId()),
            () -> assertEquals(AGORA, registro.getValue().getDataHora()),
            () -> assertEquals("{\"campos\":[\"clima\"]}", registro.getValue().getDetalhe())
        );
    }

    @Test
    void excluirDiarioMarcaAuditavelEExcluidoEAudita() {
        Auditavel auditavel = auditavel(100L);
        RegistroDiario diario = diario(auditavel);
        when(diarios.buscar(OBRA_ID, 100L)).thenReturn(Optional.of(diario));

        service.excluir(OBRA_ID, 100L);

        assertTrue(auditavel.isExcluido());
        assertTrue(diario.isExcluido());
        verify(auditoria).registrar(argThat((RegistroAuditoria r) ->
            r.getAcao() == AcaoAuditoria.EXCLUSAO && r.getAuditavel() == auditavel && AGORA.equals(r.getDataHora())));
        verify(diarios).saveAndFlush(diario);
    }

    @Test
    void listarContaOcorrenciasNumaConsultaSo() {
        RegistroDiario comOcorrencias = diario(auditavel(100L));
        RegistroDiario semOcorrencias = diario(auditavel(101L));
        when(diarios.listarPorObra(OBRA_ID)).thenReturn(List.of(comOcorrencias, semOcorrencias));
        when(ocorrencias.contarPorDiarios(List.of(100L, 101L)))
            .thenReturn(List.of(new ContagemOcorrencias(100L, 3L)));

        var resumo = service.listar(OBRA_ID);

        assertEquals(3L, resumo.get(0).totalOcorrencias());
        assertEquals(0L, resumo.get(1).totalOcorrencias(), "diário sem ocorrência não volta na contagem");
        verify(ocorrencias, times(1)).contarPorDiarios(anyCollection());
    }

    // ---------- ADR-23: lock otimista ----------

    @Test
    void editarDiarioComVersaoDesatualizadaNaoGrava() {
        RegistroDiario diario = diario(auditavel(100L));
        ReflectionTestUtils.setField(diario, "versao", 3L);
        when(diarios.buscar(OBRA_ID, 100L)).thenReturn(Optional.of(diario));

        assertThrows(OptimisticLockingFailureException.class, () -> service.editar(
            OBRA_ID, 100L, new AlterarDiarioDto(Clima.CHUVA_FORTE, "Outra", Set.of(), 2L)));

        assertEquals(Clima.NUBLADO, diario.getClima(), "a entidade não foi alterada");
        verify(diarios, never()).saveAndFlush(any());
        verifyNoInteractions(auditoria);
    }
}
