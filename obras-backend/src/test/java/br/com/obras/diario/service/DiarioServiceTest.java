package br.com.obras.diario.service;

import br.com.obras.auditoria.domain.AcaoAuditoria;
import br.com.obras.auditoria.domain.Auditavel;
import br.com.obras.auditoria.service.AuditoriaService;
import br.com.obras.diario.domain.CategoriaOcorrencia;
import br.com.obras.diario.domain.Clima;
import br.com.obras.diario.domain.Ocorrencia;
import br.com.obras.diario.domain.RegistroDiario;
import br.com.obras.diario.domain.RegistroFotografico;
import br.com.obras.diario.dto.NovaOcorrenciaDto;
import br.com.obras.diario.dto.NovaOcorrenciaRapidaDto;
import br.com.obras.diario.dto.NovoDiarioDto;
import br.com.obras.diario.mapper.DiarioMapper;
import br.com.obras.diario.repository.ContagemOcorrencias;
import br.com.obras.diario.repository.OcorrenciaRepository;
import br.com.obras.diario.repository.ParalisacaoRepository;
import br.com.obras.diario.repository.RegistroDiarioRepository;
import br.com.obras.diario.repository.RegistroFotograficoRepository;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.port.AlocacaoResumo;
import br.com.obras.shared.port.ObraEquipePort;
import br.com.obras.shared.security.UsuarioAutenticado;
import br.com.obras.shared.storage.ArquivoArmazenado;
import br.com.obras.shared.storage.ArquivoStorageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DiarioServiceTest {
    private static final Long OBRA_ID = 2L;
    private static final Long USUARIO_ID = 10L;
    private static final LocalDate DATA = LocalDate.of(2026, 11, 18);

    @Mock private RegistroDiarioRepository diarios;
    @Mock private OcorrenciaRepository ocorrencias;
    @Mock private ParalisacaoRepository paralisacoes;
    @Mock private RegistroFotograficoRepository fotos;
    @Mock private ObraEquipePort obras;
    @Mock private AuditoriaService auditoria;
    @Mock private ArquivoStorageService storage;
    @Mock private PlatformTransactionManager transacoes;
    @Mock private jakarta.persistence.EntityManager em;
    @Spy private DiarioMapper mapper = new DiarioMapper();
    @InjectMocks private DiarioService service;

    @BeforeEach
    void autenticar() {
        var auth = new UsernamePasswordAuthenticationToken(
            new UsuarioAutenticado(USUARIO_ID, "admin"), null, List.of()
        );
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void criarDiarioSalvaEquipePresente() {
        Long obra = obra();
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
        Long obra = obra();
        when(diarios.buscarAtivoPorData(OBRA_ID, DATA)).thenReturn(Optional.of(diario(auditavel(1L), obra)));

        var dto = new NovoDiarioDto(DATA, Clima.NUBLADO, "Duplicado", Set.of());

        RegraNegocioException e = assertThrows(
            RegraNegocioException.class, () -> service.criar(OBRA_ID, dto)
        );
        assertEquals("Já existe registro para o dia", e.getMessage());
        verify(diarios, never()).saveAndFlush(any());
    }

    @Test
    void ocorrenciaRapidaSemDiarioExigeClima() {
        Long obra = obra();
        when(diarios.buscarAtivoPorData(OBRA_ID, DATA)).thenReturn(Optional.empty());

        var dto = new NovaOcorrenciaRapidaDto(
            DATA, null, CategoriaOcorrencia.OUTRO, "Fachada leste", DATA.atTime(9, 0)
        );

        RegraNegocioException e = assertThrows(
            RegraNegocioException.class, () -> service.ocorrenciaRapida(OBRA_ID, dto)
        );
        assertEquals("Clima é obrigatório quando não existe diário no dia", e.getMessage());
        verifyNoInteractions(auditoria);
    }

    @Test
    void ocorrenciaRapidaComCategoriaNulaUsaOutro() {
        prepararOcorrenciaRapidaEmDiarioExistente();

        var dto = new NovaOcorrenciaRapidaDto(
            DATA, null, null, "Fachada leste", DATA.atTime(9, 0)
        );

        assertEquals(CategoriaOcorrencia.OUTRO.name(), service.ocorrenciaRapida(OBRA_ID, dto).categoria());
    }

    @Test
    void ocorrenciaRapidaMantemCategoriaInformada() {
        prepararOcorrenciaRapidaEmDiarioExistente();

        var dto = new NovaOcorrenciaRapidaDto(
            DATA, null, CategoriaOcorrencia.SEGURANCA, "Andaime sem guarda-corpo", DATA.atTime(9, 0)
        );

        assertEquals(CategoriaOcorrencia.SEGURANCA.name(), service.ocorrenciaRapida(OBRA_ID, dto).categoria());
    }

    /**
     * ADR-19: o INSERT do diário bate no índice único (outra requisição criou o diário
     * do dia ao mesmo tempo). A transação que falhou é desfeita e a nova tentativa
     * vincula a ocorrência ao diário que a outra criou.
     */
    @Test
    void corridaNoDiarioRepeteEVinculaAoDiarioCriado() {
        Long obra = obra();
        RegistroDiario daOutraRequisicao = diario(auditavel(100L), obra);
        when(diarios.buscarAtivoPorData(OBRA_ID, DATA))
            .thenReturn(Optional.empty(), Optional.empty(), Optional.of(daOutraRequisicao));
        when(diarios.saveAndFlush(any(RegistroDiario.class))).thenThrow(new DataIntegrityViolationException(
            "duplicate key value violates unique constraint \"uk_registro_diario_obra_data_ativo\""));
        AlocacaoResumo autor = alocacao(7L);
        when(obras.alocacaoAtiva(OBRA_ID, USUARIO_ID)).thenReturn(Optional.of(autor));
        when(auditoria.criar(any(AcaoAuditoria.class), isNull())).thenAnswer(i -> auditavel(200L));
        when(ocorrencias.saveAndFlush(any(Ocorrencia.class))).thenAnswer(i -> i.getArgument(0));

        var dto = new NovaOcorrenciaRapidaDto(
            DATA, Clima.CHUVA_FORTE, null, "Fachada leste", DATA.atTime(9, 0)
        );
        var result = service.ocorrenciaRapida(OBRA_ID, dto);

        assertEquals(100L, result.diarioId(), "vinculada ao diário da outra requisição");
        verify(transacoes, times(2)).getTransaction(any());
        verify(transacoes, times(1)).rollback(any());
        verify(diarios, times(1)).saveAndFlush(any(RegistroDiario.class));
    }

    /** L32: o autor é a alocação do usuário do token; o payload nem tem campo de autor. */
    @Test
    void autorNaoVemDoPayload() {
        Long obra = obra();
        when(diarios.buscar(OBRA_ID, 100L)).thenReturn(Optional.of(diario(auditavel(100L), obra)));
        AlocacaoResumo doToken = alocacao(7L);
        when(obras.alocacaoAtiva(OBRA_ID, USUARIO_ID)).thenReturn(Optional.of(doToken));
        when(auditoria.criar(any(AcaoAuditoria.class), isNull())).thenAnswer(i -> auditavel(200L));
        when(ocorrencias.saveAndFlush(any(Ocorrencia.class))).thenAnswer(i -> i.getArgument(0));

        var dto = new NovaOcorrenciaDto(CategoriaOcorrencia.OUTRO, "Registro", DATA.atTime(9, 0), null);
        var result = service.adicionarOcorrencia(OBRA_ID, 100L, dto);

        var salva = org.mockito.ArgumentCaptor.forClass(Ocorrencia.class);
        verify(ocorrencias).saveAndFlush(salva.capture());
        verify(obras).alocacaoAtiva(OBRA_ID, USUARIO_ID);
        assertEquals(doToken.alocacaoId(), salva.getValue().getAlocacaoObraId(), "autor = alocação do usuário autenticado");
        assertEquals(7L, result.autor().alocacaoId());
        assertTrue(java.util.Arrays.stream(NovaOcorrenciaDto.class.getRecordComponents())
                .noneMatch(c -> c.getName().toLowerCase().contains("autor")
                        || c.getName().toLowerCase().contains("usuario")),
            "o DTO de entrada não aceita autor nem usuário");
    }

    private void prepararOcorrenciaRapidaEmDiarioExistente() {
        Long obra = obra();
        when(diarios.buscarAtivoPorData(OBRA_ID, DATA)).thenReturn(Optional.of(diario(auditavel(100L), obra)));
        AlocacaoResumo autor = alocacao(7L);
        when(obras.alocacaoAtiva(OBRA_ID, USUARIO_ID)).thenReturn(Optional.of(autor));
        when(auditoria.criar(any(AcaoAuditoria.class), isNull())).thenAnswer(i -> auditavel(200L));
        when(ocorrencias.saveAndFlush(any(Ocorrencia.class))).thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void anexarFotoRejeitaPdfEArquivoFalsoSemGravar() {
        Long obra = obra();
        RegistroDiario diario = diario(auditavel(100L), obra);
        Ocorrencia ocorrencia = Ocorrencia.criar(
            auditavel(200L), diario, 7L, DATA.atTime(9, 0), CategoriaOcorrencia.OUTRO, "Fachada"
        );
        ReflectionTestUtils.setField(ocorrencia, "id", 300L);
        when(ocorrencias.buscar(OBRA_ID, 300L)).thenReturn(Optional.of(ocorrencia));

        MultipartFile pdf = mock(MultipartFile.class);
        MultipartFile falso = mock(MultipartFile.class);
        when(storage.formatoReconhecido(pdf)).thenReturn(Optional.of("PDF"));
        when(storage.formatoReconhecido(falso)).thenReturn(Optional.empty());

        // D3 (L35): a regra das fotos é conferida antes do storage gravar qualquer coisa
        for (MultipartFile arquivo : List.of(pdf, falso)) {
            RegraNegocioException e = assertThrows(
                RegraNegocioException.class, () -> service.anexarFoto(OBRA_ID, 300L, arquivo, "Fachada")
            );
            assertEquals("Fotos: use PNG ou JPG", e.getMessage());
        }
        verify(storage, never()).armazenar(any());
        verify(storage, never()).descartar(any());
        verifyNoInteractions(fotos);
    }

    @Test
    void excluirFotoMantemOcorrencia() {
        Long obra = obra();
        Auditavel diarioAuditavel = auditavel(100L);
        RegistroDiario diario = diario(diarioAuditavel, obra);
        Auditavel ocorrenciaAuditavel = auditavel(200L);
        Ocorrencia ocorrencia = Ocorrencia.criar(
            ocorrenciaAuditavel, diario, 7L, DATA.atTime(9, 0), CategoriaOcorrencia.OUTRO, "Fachada"
        );
        ReflectionTestUtils.setField(ocorrencia, "id", 300L);
        Auditavel fotoAuditavel = auditavel(400L);
        RegistroFotografico foto = RegistroFotografico.criar(
            fotoAuditavel, ocorrencia, "2026/11/foto.jpg", null
        );
        ReflectionTestUtils.setField(foto, "id", 400L);
        when(fotos.buscar(OBRA_ID, 400L)).thenReturn(Optional.of(foto));
        doAnswer(i -> {
            i.getArgument(0, Auditavel.class).excluir();
            return null;
        }).when(auditoria).excluir(any(Auditavel.class));

        service.excluirFoto(OBRA_ID, 400L);

        assertAll(
            () -> assertTrue(fotoAuditavel.isExcluido()),
            () -> assertFalse(ocorrenciaAuditavel.isExcluido()),
            () -> assertFalse(diarioAuditavel.isExcluido())
        );
        verify(fotos).buscar(OBRA_ID, 400L);
        verify(fotos, never()).saveAndFlush(any());
        verify(ocorrencias, never()).saveAndFlush(any());
    }

    @Test
    void exclusaoAudita() {
        Auditavel auditavel = auditavel(400L);
        RegistroFotografico foto = RegistroFotografico.criar(
            auditavel,
            Ocorrencia.criar(auditavel(200L), diario(auditavel(100L), obra()), 7L,
                DATA.atTime(9, 0), CategoriaOcorrencia.OUTRO, "Fachada"),
            "2026/11/foto.jpg", null
        );
        ReflectionTestUtils.setField(foto, "id", 400L);
        when(fotos.buscar(OBRA_ID, 400L)).thenReturn(Optional.of(foto));
        doAnswer(i -> {
            i.getArgument(0, Auditavel.class).excluir();
            return null;
        }).when(auditoria).excluir(any(Auditavel.class));

        service.excluirFoto(OBRA_ID, 400L);

        verify(auditoria).excluir(auditavel);
        assertTrue(auditavel.isExcluido());
    }

    @Test
    void excluirDiarioMarcaAuditavelEExcluido() {
        Auditavel auditavel = auditavel(100L);
        RegistroDiario diario = diario(auditavel, obra());
        when(diarios.buscar(OBRA_ID, 100L)).thenReturn(Optional.of(diario));
        doAnswer(i -> {
            i.getArgument(0, Auditavel.class).excluir();
            return null;
        }).when(auditoria).excluir(any(Auditavel.class));

        service.excluir(OBRA_ID, 100L);

        assertTrue(auditavel.isExcluido());
        assertTrue(diario.isExcluido());
        verify(auditoria).excluir(auditavel);
        verify(diarios).saveAndFlush(diario);
    }

    @Test
    void listarContaOcorrenciasNumaConsultaSo() {
        Long obra = obra();
        RegistroDiario comOcorrencias = diario(auditavel(100L), obra);
        RegistroDiario semOcorrencias = diario(auditavel(101L), obra);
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
        RegistroDiario diario = diario(auditavel(100L), obra());
        ReflectionTestUtils.setField(diario, "versao", 3L);
        when(diarios.buscar(OBRA_ID, 100L)).thenReturn(Optional.of(diario));

        assertThrows(org.springframework.dao.OptimisticLockingFailureException.class, () -> service.editar(
            OBRA_ID, 100L, new br.com.obras.diario.dto.AlterarDiarioDto(Clima.CHUVA_FORTE, "Outra", Set.of(), 2L)));

        assertEquals(Clima.NUBLADO, diario.getClima(), "a entidade não foi alterada");
        verify(diarios, never()).saveAndFlush(any());
        verifyNoInteractions(auditoria);
    }

    @Test
    void editarOcorrenciaComVersaoDesatualizadaNaoGrava() {
        Ocorrencia ocorrencia = Ocorrencia.criar(
            auditavel(200L), diario(auditavel(100L), obra()), 7L, DATA.atTime(9, 0),
            CategoriaOcorrencia.OUTRO, "Original"
        );
        ReflectionTestUtils.setField(ocorrencia, "versao", 5L);
        when(ocorrencias.buscar(OBRA_ID, 200L)).thenReturn(Optional.of(ocorrencia));

        assertThrows(org.springframework.dao.OptimisticLockingFailureException.class, () -> service.editarOcorrencia(
            OBRA_ID, 200L, new br.com.obras.diario.dto.AlterarOcorrenciaDto(
                CategoriaOcorrencia.SEGURANCA, "Outra", DATA.atTime(9, 0), null, 4L)));

        assertEquals("Original", ocorrencia.getDescricao());
        verify(ocorrencias, never()).saveAndFlush(any());
        verify(em, never()).lock(any(), any());
    }

    private Long obra() {
        return OBRA_ID; // ADR-21: o diário guarda só o id da obra
    }

    private Auditavel auditavel(Long id) {
        Auditavel auditavel = Auditavel.novo();
        ReflectionTestUtils.setField(auditavel, "id", id);
        return auditavel;
    }

    private AlocacaoResumo alocacao(Long id) {
        return new AlocacaoResumo(id, USUARIO_ID, "Maria");
    }

    private RegistroDiario diario(Auditavel auditavel, Long obra) {
        RegistroDiario diario = RegistroDiario.criar(
            auditavel, obra, DATA, Clima.NUBLADO, "Registro", Set.of()
        );
        ReflectionTestUtils.setField(diario, "id", auditavel.getId());
        return diario;
    }
}
