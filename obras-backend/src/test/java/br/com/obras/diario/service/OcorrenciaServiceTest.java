package br.com.obras.diario.service;

import br.com.obras.auditoria.domain.AcaoAuditoria;
import br.com.obras.auditoria.service.AuditoriaService;
import br.com.obras.diario.domain.CategoriaOcorrencia;
import br.com.obras.diario.domain.Clima;
import br.com.obras.diario.domain.Ocorrencia;
import br.com.obras.diario.domain.RegistroDiario;
import br.com.obras.diario.dto.AlterarOcorrenciaDto;
import br.com.obras.diario.dto.NovaOcorrenciaDto;
import br.com.obras.diario.dto.NovaOcorrenciaRapidaDto;
import br.com.obras.diario.mapper.DiarioMapper;
import br.com.obras.diario.repository.OcorrenciaRepository;
import br.com.obras.diario.repository.ParalisacaoRepository;
import br.com.obras.diario.repository.RegistroDiarioRepository;
import br.com.obras.diario.repository.RegistroFotograficoRepository;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.port.AlocacaoResumo;
import br.com.obras.shared.port.ObraEquipePort;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.Arrays;
import java.util.Optional;

import static br.com.obras.diario.service.DadosDiario.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OcorrenciaServiceTest {
    @Mock private RegistroDiarioRepository diarios;
    @Mock private OcorrenciaRepository ocorrencias;
    @Mock private ParalisacaoRepository paralisacoes;
    @Mock private RegistroFotograficoRepository fotos;
    @Mock private ObraEquipePort obras;
    @Mock private AuditoriaService auditoria;
    @Mock private PlatformTransactionManager transacoes;
    @Mock private EntityManager em;
    private OcorrenciaService service;

    @BeforeEach
    void preparar() {
        autenticar();
        DiarioMapper mapper = new DiarioMapper();
        // o DiarioService real (com repositórios simulados): a ocorrência rápida cria o diário por ele
        DiarioService diarioService = new DiarioService(diarios, ocorrencias, fotos, obras, auditoria, mapper, CLOCK);
        service = new OcorrenciaService(ocorrencias, paralisacoes, fotos, diarioService, obras, auditoria,
            mapper, em, transacoes, CLOCK);
    }

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void ocorrenciaRapidaSemDiarioExigeClima() {
        when(diarios.buscarAtivoPorData(OBRA_ID, DATA)).thenReturn(Optional.empty());

        var dto = new NovaOcorrenciaRapidaDto(
            DATA, null, CategoriaOcorrencia.OUTRO, "Fachada leste", DATA.atTime(9, 0)
        );

        RegraNegocioException e = assertThrows(
            RegraNegocioException.class, () -> service.registrarRapida(OBRA_ID, dto)
        );
        assertEquals("Clima é obrigatório quando não existe diário no dia", e.getMessage());
        verifyNoInteractions(auditoria);
    }

    @Test
    void ocorrenciaRapidaComCategoriaNulaUsaOutro() {
        prepararOcorrenciaRapidaEmDiarioExistente();

        var dto = new NovaOcorrenciaRapidaDto(DATA, null, null, "Fachada leste", DATA.atTime(9, 0));

        assertEquals(CategoriaOcorrencia.OUTRO.name(), service.registrarRapida(OBRA_ID, dto).categoria());
    }

    @Test
    void ocorrenciaRapidaMantemCategoriaInformada() {
        prepararOcorrenciaRapidaEmDiarioExistente();

        var dto = new NovaOcorrenciaRapidaDto(
            DATA, null, CategoriaOcorrencia.SEGURANCA, "Andaime sem guarda-corpo", DATA.atTime(9, 0)
        );

        assertEquals(CategoriaOcorrencia.SEGURANCA.name(), service.registrarRapida(OBRA_ID, dto).categoria());
    }

    /** ADR-26: sem horário informado, vale o "agora" do Clock, não o relógio da máquina. */
    @Test
    void ocorrenciaRapidaSemHorarioUsaAgoraDoClock() {
        prepararOcorrenciaRapidaEmDiarioExistente();

        var dto = new NovaOcorrenciaRapidaDto(DATA, null, null, "Sem horário", null);

        assertEquals(AGORA, service.registrarRapida(OBRA_ID, dto).dataHora());
    }

    /**
     * ADR-19: o INSERT do diário bate no índice único (outra requisição criou o diário
     * do dia ao mesmo tempo). A transação que falhou é desfeita e a nova tentativa
     * vincula a ocorrência ao diário que a outra criou.
     */
    @Test
    void corridaNoDiarioRepeteEVinculaAoDiarioCriado() {
        RegistroDiario daOutraRequisicao = diario(auditavel(100L));
        when(diarios.buscarAtivoPorData(OBRA_ID, DATA))
            .thenReturn(Optional.empty(), Optional.empty(), Optional.of(daOutraRequisicao));
        when(diarios.saveAndFlush(any(RegistroDiario.class))).thenThrow(new DataIntegrityViolationException(
            "duplicate key value violates unique constraint \"uk_registro_diario_obra_data_ativo\""));
        AlocacaoResumo autor = alocacao(7L);
        when(obras.alocacaoAtiva(OBRA_ID, USUARIO_ID)).thenReturn(Optional.of(autor));
        when(auditoria.criar(any(AcaoAuditoria.class), isNull())).thenAnswer(i -> auditavel(200L));
        when(ocorrencias.saveAndFlush(any(Ocorrencia.class))).thenAnswer(i -> i.getArgument(0));

        var dto = new NovaOcorrenciaRapidaDto(DATA, Clima.CHUVA_FORTE, null, "Fachada leste", DATA.atTime(9, 0));
        var result = service.registrarRapida(OBRA_ID, dto);

        assertEquals(100L, result.diarioId(), "vinculada ao diário da outra requisição");
        verify(transacoes, times(2)).getTransaction(any());
        verify(transacoes, times(1)).rollback(any());
        verify(diarios, times(1)).saveAndFlush(any(RegistroDiario.class));
    }

    /** L32: o autor é a alocação do usuário do token; o payload nem tem campo de autor. */
    @Test
    void autorNaoVemDoPayload() {
        when(diarios.buscar(OBRA_ID, 100L)).thenReturn(Optional.of(diario(auditavel(100L))));
        AlocacaoResumo doToken = alocacao(7L);
        when(obras.alocacaoAtiva(OBRA_ID, USUARIO_ID)).thenReturn(Optional.of(doToken));
        when(auditoria.criar(any(AcaoAuditoria.class), isNull())).thenAnswer(i -> auditavel(200L));
        when(ocorrencias.saveAndFlush(any(Ocorrencia.class))).thenAnswer(i -> i.getArgument(0));

        var dto = new NovaOcorrenciaDto(CategoriaOcorrencia.OUTRO, "Registro", DATA.atTime(9, 0), null);
        var result = service.adicionar(OBRA_ID, 100L, dto);

        ArgumentCaptor<Ocorrencia> salva = ArgumentCaptor.forClass(Ocorrencia.class);
        verify(ocorrencias).saveAndFlush(salva.capture());
        verify(obras).alocacaoAtiva(OBRA_ID, USUARIO_ID);
        assertEquals(doToken.alocacaoId(), salva.getValue().getAlocacaoObraId(), "autor = alocação do usuário autenticado");
        assertEquals(7L, result.autor().alocacaoId());
        assertTrue(Arrays.stream(NovaOcorrenciaDto.class.getRecordComponents())
                .noneMatch(c -> c.getName().toLowerCase().contains("autor")
                        || c.getName().toLowerCase().contains("usuario")),
            "o DTO de entrada não aceita autor nem usuário");
    }

    // ---------- ADR-23: lock otimista ----------

    @Test
    void editarOcorrenciaComVersaoDesatualizadaNaoGrava() {
        Ocorrencia ocorrencia = ocorrencia(auditavel(200L), diario(auditavel(100L)), "Original");
        ReflectionTestUtils.setField(ocorrencia, "versao", 5L);
        when(ocorrencias.buscar(OBRA_ID, 200L)).thenReturn(Optional.of(ocorrencia));

        assertThrows(OptimisticLockingFailureException.class, () -> service.editar(
            OBRA_ID, 200L, new AlterarOcorrenciaDto(CategoriaOcorrencia.SEGURANCA, "Outra", DATA.atTime(9, 0), null, 4L)));

        assertEquals("Original", ocorrencia.getDescricao());
        verify(ocorrencias, never()).saveAndFlush(any());
        verify(em, never()).lock(any(), any());
        verifyNoInteractions(auditoria);
    }

    private void prepararOcorrenciaRapidaEmDiarioExistente() {
        when(diarios.buscarAtivoPorData(OBRA_ID, DATA)).thenReturn(Optional.of(diario(auditavel(100L))));
        AlocacaoResumo autor = alocacao(7L);
        when(obras.alocacaoAtiva(OBRA_ID, USUARIO_ID)).thenReturn(Optional.of(autor));
        when(auditoria.criar(any(AcaoAuditoria.class), isNull())).thenAnswer(i -> auditavel(200L));
        when(ocorrencias.saveAndFlush(any(Ocorrencia.class))).thenAnswer(i -> i.getArgument(0));
    }
}
