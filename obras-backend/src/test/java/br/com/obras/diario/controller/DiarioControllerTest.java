package br.com.obras.diario.controller;

import org.springframework.dao.OptimisticLockingFailureException;
import br.com.obras.diario.FotoFixtures;
import br.com.obras.diario.dto.DiarioDto;
import br.com.obras.diario.dto.FotoDownloadDto;
import br.com.obras.diario.dto.FotoDto;
import br.com.obras.diario.dto.MembroDiarioDto;
import br.com.obras.diario.dto.OcorrenciaDto;
import br.com.obras.diario.service.DiarioService;
import br.com.obras.diario.service.FotoService;
import br.com.obras.diario.service.OcorrenciaService;
import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.security.JwtService;
import br.com.obras.shared.security.PermissaoEvaluator;
import br.com.obras.shared.security.SecurityConfig;
import br.com.obras.shared.security.UsuarioAutenticado;
import br.com.obras.shared.storage.ArquivoStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * L34: contrato HTTP do diário. Sobe só a camada web (controller, segurança,
 * JSON e GlobalExceptionHandler); o service e a permissão são mocks. A regra de
 * negócio e o isolamento real entre obras estão provados nos testes do service.
 */
@WebMvcTest(controllers = {DiarioController.class, OcorrenciaController.class, FotoController.class})
@Import(SecurityConfig.class)
@TestPropertySource(properties = "app.cors.allowed-origins=http://localhost:5173")
class DiarioControllerTest {
    private static final Long OBRA_ID = 5L;
    private static final String OBRA = "/api/obras/5";
    private static final LocalDate DIA = LocalDate.of(2026, 11, 18);
    private static final LocalDateTime DEZ_HORAS = DIA.atTime(10, 0);

    private static final String DIARIO = """
            {"data":"2026-11-18","clima":"ENSOLARADO","descricao":"Concretagem"}
            """;
    private static final String ALTERAR_DIARIO = """
            {"clima":"NUBLADO","descricao":"Concretagem","versao":0}
            """;
    private static final String ALTERAR_OCORRENCIA = """
            {"categoria":"LOGISTICA","descricao":"Atraso do aço","dataHora":"2026-11-18T10:00:00","versao":0}
            """;
    private static final String OCORRENCIA = """
            {"categoria":"LOGISTICA","descricao":"Atraso do aço","dataHora":"2026-11-18T10:00:00"}
            """;
    private static final String RAPIDA_SEM_CLIMA = """
            {"data":"2026-11-18","descricao":"Fachada leste","dataHora":"2026-11-18T10:00:00"}
            """;

    @Autowired private MockMvc mvc;
    @MockBean private DiarioService service;
    @MockBean private OcorrenciaService ocorrenciaService;
    @MockBean private FotoService fotoService;
    @MockBean(name = "perm") private PermissaoEvaluator perm;
    @MockBean private JwtService jwtService;

    // ---------- autenticação e permissão ----------

    @Test
    void semTokenRetorna401() throws Exception {
        mvc.perform(get(OBRA + "/diarios")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service, ocorrenciaService, fotoService);
    }

    /**
     * "Testar obra alheia em todos os endpoints": o usuário pode tudo, menos a ação
     * exigida pela rota na obra da URL. Prova que cada rota confere a ação certa,
     * na obra da URL, e que o service nem é chamado. Cobre o {@code postSemPermissaoRetorna403}.
     */
    @ParameterizedTest(name = "{0} sem {1} → 403")
    @MethodSource("rotasDoContrato")
    void semPermissaoRetorna403EmTodasAsRotas(String rota, String acao, MockHttpServletRequestBuilder req)
            throws Exception {
        when(perm.pode(anyLong(), anyString(), anyString())).thenReturn(true);
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", acao)).thenReturn(false);

        mvc.perform(req.with(usuarioLogado()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.mensagem").value("Você não tem permissão para esta operação"));
        verifyNoInteractions(service, ocorrenciaService, fotoService);
    }

    static Stream<Arguments> rotasDoContrato() {
        return Stream.of(
                Arguments.of("GET /diarios", "VISUALIZAR", get(OBRA + "/diarios")),
                Arguments.of("POST /diarios", "CRIAR", json(post(OBRA + "/diarios"), DIARIO)),
                Arguments.of("GET /diarios/{id}", "VISUALIZAR", get(OBRA + "/diarios/1")),
                Arguments.of("PUT /diarios/{id}", "EDITAR", json(put(OBRA + "/diarios/1"), ALTERAR_DIARIO)),
                Arguments.of("POST /diarios/{id}/ocorrencias", "CRIAR",
                        json(post(OBRA + "/diarios/1/ocorrencias"), OCORRENCIA)),
                Arguments.of("PUT /ocorrencias/{id}", "EDITAR", json(put(OBRA + "/ocorrencias/7"), ALTERAR_OCORRENCIA)),
                Arguments.of("POST /ocorrencias-rapidas", "CRIAR",
                        json(post(OBRA + "/ocorrencias-rapidas"), RAPIDA_SEM_CLIMA)),
                Arguments.of("POST /ocorrencias/{id}/fotos", "CRIAR",
                        multipart(OBRA + "/ocorrencias/7/fotos").file(foto()))
        );
    }

    /** D2 (a): permissão vale por obra. Poder na obra 6 não abre a obra 5. */
    @Test
    void semPermissaoNaObraRetorna403() throws Exception {
        when(perm.pode(6L, "DETALHES_OBRA", "VISUALIZAR")).thenReturn(true);
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "VISUALIZAR")).thenReturn(false);

        mvc.perform(get(OBRA + "/diarios/1").with(usuarioLogado()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service, ocorrenciaService, fotoService);
    }

    @Test
    void permissaoGlobalNaoSubstituiEscopoDeObraSemRegra() throws Exception {
        when(perm.podeGlobal("DETALHES_OBRA", "VISUALIZAR")).thenReturn(true);
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "VISUALIZAR")).thenReturn(false);

        mvc.perform(get(OBRA + "/diarios/1").with(usuarioLogado()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service, ocorrenciaService, fotoService);
    }

    @Test
    void usuarioComVisualizarNaoCria() throws Exception {
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "VISUALIZAR")).thenReturn(true);
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "CRIAR")).thenReturn(false);
        when(service.listar(OBRA_ID)).thenReturn(List.of());

        mvc.perform(get(OBRA + "/diarios").with(usuarioLogado()))
                .andExpect(status().isOk());
        mvc.perform(json(post(OBRA + "/diarios"), DIARIO).with(usuarioLogado()))
                .andExpect(status().isForbidden());
    }

    @Test
    void usuarioComCriarNaoExclui() throws Exception {
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "CRIAR")).thenReturn(true);
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "EXCLUIR")).thenReturn(false);

        mvc.perform(delete(OBRA + "/diarios/1").with(usuarioLogado()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service, ocorrenciaService, fotoService);
    }

    /**
     * D2 (b): com permissão na obra 5, pedir pela URL dela um diário de outra obra dá
     * 404, não 403, para não revelar que o id existe. O controller repassa o obraId da
     * URL; quem filtra é o service (provado em OcorrenciaServiceIntegracaoTest.rejeitaDiarioDeOutraObra).
     */
    @Test
    void diarioDeOutraObraRetorna404() throws Exception {
        permitir("VISUALIZAR");
        when(service.buscar(OBRA_ID, 99L)).thenThrow(new RecursoNaoEncontradoException("RegistroDiario", 99L));

        mvc.perform(get(OBRA + "/diarios/99").with(usuarioLogado()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        verify(service).buscar(OBRA_ID, 99L);
    }

    // ---------- status HTTP ----------

    @Test
    void postDiarioRetorna201() throws Exception {
        permitir("CRIAR");
        when(service.criar(eq(OBRA_ID), any())).thenReturn(diarioDto());

        mvc.perform(json(post(OBRA + "/diarios"), DIARIO).with(usuarioLogado()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.clima").value("ENSOLARADO"));
    }

    @Test
    void getDiarioInexistenteRetorna404() throws Exception {
        permitir("VISUALIZAR");
        when(service.buscar(OBRA_ID, 404L)).thenThrow(new RecursoNaoEncontradoException("RegistroDiario", 404L));

        mvc.perform(get(OBRA + "/diarios/404").with(usuarioLogado()))
                .andExpect(status().isNotFound());
    }

    @Test
    void postOcorrenciaRetorna201() throws Exception {
        permitir("CRIAR");
        when(ocorrenciaService.adicionar(eq(OBRA_ID), eq(1L), any())).thenReturn(ocorrenciaDto());

        mvc.perform(json(post(OBRA + "/diarios/1/ocorrencias"), OCORRENCIA).with(usuarioLogado()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.autor.nome").value("Maria"));
    }

    @Test
    void postOcorrenciaRapidaEFotoRetornam201() throws Exception {
        permitir("CRIAR");
        when(ocorrenciaService.registrarRapida(eq(OBRA_ID), any())).thenReturn(ocorrenciaDto());
        when(fotoService.anexar(eq(OBRA_ID), eq(7L), any(), isNull()))
                .thenReturn(new FotoDto(30L, 7L, "foto.jpg", null, DEZ_HORAS, "image/jpeg"));

        mvc.perform(json(post(OBRA + "/ocorrencias-rapidas"), RAPIDA_SEM_CLIMA).with(usuarioLogado()))
                .andExpect(status().isCreated());
        mvc.perform(multipart(OBRA + "/ocorrencias/7/fotos").file(foto()).with(usuarioLogado()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(30));
    }

    @Test
    void uploadJpgValidoRetorna201() throws Exception {
        permitir("CRIAR");
        when(fotoService.anexar(eq(OBRA_ID), eq(7L), any(), nullable(String.class))).thenReturn(fotoDto());

        mvc.perform(multipart(OBRA + "/ocorrencias/7/fotos")
                        .file(FotoFixtures.jpg("fachada.jpg"))
                        .with(usuarioLogado()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(30))
                .andExpect(jsonPath("$.nomeArquivo").value("foto.jpg"));
        verify(fotoService).anexar(eq(OBRA_ID), eq(7L), any(), isNull());
    }

    @Test
    void uploadPngValidoRetorna201() throws Exception {
        permitir("CRIAR");
        when(fotoService.anexar(eq(OBRA_ID), eq(7L), any(), nullable(String.class))).thenReturn(fotoDto());

        mvc.perform(multipart(OBRA + "/ocorrencias/7/fotos")
                        .file(FotoFixtures.png("fachada.png"))
                        .with(usuarioLogado()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(30));
        verify(fotoService).anexar(eq(OBRA_ID), eq(7L), any(), isNull());
    }

    @Test
    void rejeitaPdfNoMural() throws Exception {
        permitir("CRIAR");
        when(fotoService.anexar(eq(OBRA_ID), eq(7L), any(), nullable(String.class)))
                .thenThrow(new RegraNegocioException("Fotos: use PNG ou JPG"));

        mvc.perform(multipart(OBRA + "/ocorrencias/7/fotos")
                        .file(FotoFixtures.pdf("invalido.pdf"))
                        .with(usuarioLogado()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem").value("Fotos: use PNG ou JPG"));
    }

    @Test
    void rejeitaArquivoComExtensaoFalsa() throws Exception {
        permitir("CRIAR");
        when(fotoService.anexar(eq(OBRA_ID), eq(7L), any(), nullable(String.class)))
                .thenThrow(new RegraNegocioException("Fotos: use PNG ou JPG"));

        mvc.perform(multipart(OBRA + "/ocorrencias/7/fotos")
                        .file(FotoFixtures.extensaoFalsa("extensao-falsa.jpg"))
                        .with(usuarioLogado()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem").value("Fotos: use PNG ou JPG"));
    }

    @Test
    void rejeitaArquivoAcimaDe10Mb() throws Exception {
        permitir("CRIAR");
        byte[] bytes = FotoFixtures.acimaDe10Mb();
        when(fotoService.anexar(eq(OBRA_ID), eq(7L), any(), nullable(String.class)))
                .thenThrow(new MaxUploadSizeExceededException(ArquivoStorageService.TAMANHO_MAXIMO));

        mvc.perform(multipart(OBRA + "/ocorrencias/7/fotos")
                        .file(new MockMultipartFile("arquivo", "grande.jpg", MediaType.IMAGE_JPEG_VALUE, bytes))
                        .with(usuarioLogado()))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.status").value(413))
                .andExpect(jsonPath("$.mensagem").value("Arquivo excede o limite de 10 MB"));
        verify(fotoService).anexar(eq(OBRA_ID), eq(7L), any(), isNull());
    }

    @Test
    void rejeitaOcorrenciaDeOutraObra() throws Exception {
        permitir("CRIAR");
        when(fotoService.anexar(eq(OBRA_ID), eq(7L), any(), nullable(String.class)))
                .thenThrow(new RecursoNaoEncontradoException("Ocorrencia", 7L));

        mvc.perform(multipart(OBRA + "/ocorrencias/7/fotos")
                        .file(FotoFixtures.jpg("fachada.jpg"))
                        .with(usuarioLogado()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        verify(fotoService).anexar(eq(OBRA_ID), eq(7L), any(), isNull());
    }

    @Test
    void downloadSemPermissaoRetorna403() throws Exception {
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "VISUALIZAR")).thenReturn(false);

        mvc.perform(get(OBRA + "/fotos/30").with(usuarioLogado()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        verifyNoInteractions(service, ocorrenciaService, fotoService);
    }

    @Test
    void downloadRetornaBytesCorretos() throws Exception {
        permitir("VISUALIZAR");
        byte[] bytes = FotoFixtures.jpg();
        when(fotoService.buscar(OBRA_ID, 30L)).thenReturn(
                new FotoDownloadDto(new ByteArrayResource(bytes), MediaType.IMAGE_JPEG, "fachada.jpg"));

        mvc.perform(get(OBRA + "/fotos/30").with(usuarioLogado()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(header().string("Content-Disposition", "inline; filename=\"fachada.jpg\""))
                .andExpect(content().bytes(bytes));
        verify(fotoService).buscar(OBRA_ID, 30L);
    }

    @Test
    void deleteSemTokenRetorna401() throws Exception {
        for (String rota : rotasDeExclusao()) {
            mvc.perform(delete(rota)).andExpect(status().isUnauthorized());
        }
        verifyNoInteractions(service, ocorrenciaService, fotoService);
    }

    @Test
    void deleteSemPermissaoRetorna403() throws Exception {
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "EXCLUIR")).thenReturn(false);

        for (String rota : rotasDeExclusao()) {
            mvc.perform(delete(rota).with(usuarioLogado()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403));
        }
        verifyNoInteractions(service, ocorrenciaService, fotoService);
    }

    @Test
    void postOcorrenciaRapidaSemClimaRetorna422() throws Exception {
        permitir("CRIAR");
        when(ocorrenciaService.registrarRapida(eq(OBRA_ID), any()))
                .thenThrow(new RegraNegocioException("Clima é obrigatório quando não existe diário no dia"));

        mvc.perform(json(post(OBRA + "/ocorrencias-rapidas"), RAPIDA_SEM_CLIMA).with(usuarioLogado()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem").value("Clima é obrigatório quando não existe diário no dia"));
    }

    // ---------- erros padronizados ----------

    /** Todo erro sai no mesmo formato (RNF-09): status, mensagem, campos e timestamp. */
    @Test
    void erroSegueApiError() throws Exception {
        permitir("CRIAR");
        when(ocorrenciaService.registrarRapida(eq(OBRA_ID), any()))
                .thenThrow(new RegraNegocioException("Clima é obrigatório quando não existe diário no dia"));

        mvc.perform(json(post(OBRA + "/ocorrencias-rapidas"), RAPIDA_SEM_CLIMA).with(usuarioLogado()))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.mensagem").value("Clima é obrigatório quando não existe diário no dia"))
                .andExpect(jsonPath("$.campos").isArray())
                .andExpect(jsonPath("$.campos").isEmpty())
                .andExpect(jsonPath("$.timestamp", notNullValue()));
    }

    @Test
    void bodyInvalidoRetorna400ComCampos() throws Exception {
        permitir("CRIAR");

        mvc.perform(json(post(OBRA + "/diarios"), "{}").with(usuarioLogado()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Dados inválidos"))
                .andExpect(jsonPath("$.campos[*].campo", containsInAnyOrder("data", "clima")));
        verifyNoInteractions(service, ocorrenciaService, fotoService);
    }

    // ---------- L36 / ADR-23: lock otimista e DELETE 204 ----------

    /** Outra pessoa salvou depois da leitura: o handler devolve 409 no formato ApiError. */
    @Test
    void putComVersaoDesatualizadaRetorna409() throws Exception {
        permitir("EDITAR");
        when(service.editar(eq(OBRA_ID), eq(1L), any()))
                .thenThrow(new OptimisticLockingFailureException("Versão 0 desatualizada; a atual é 1"));
        when(ocorrenciaService.editar(eq(OBRA_ID), eq(7L), any()))
                .thenThrow(new OptimisticLockingFailureException("Versão 0 desatualizada; a atual é 1"));

        for (var req : List.of(json(put(OBRA + "/diarios/1"), ALTERAR_DIARIO),
                json(put(OBRA + "/ocorrencias/7"), ALTERAR_OCORRENCIA))) {
            mvc.perform(req.with(usuarioLogado()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.mensagem").value("O registro foi alterado por outra operação. Tente novamente."));
        }
    }

    @Test
    void putSemVersaoRetorna400ComCampo() throws Exception {
        permitir("EDITAR");

        mvc.perform(json(put(OBRA + "/diarios/1"), """
                        {"clima":"NUBLADO","descricao":"Concretagem"}
                        """).with(usuarioLogado()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[*].campo", containsInAnyOrder("versao")));
        mvc.perform(json(put(OBRA + "/ocorrencias/7"), OCORRENCIA).with(usuarioLogado()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[*].campo", containsInAnyOrder("versao")));
        verifyNoInteractions(service, ocorrenciaService, fotoService);
    }

    /** Padronização com orçamento e alocações: DELETE bem-sucedido responde 204, sem corpo. */
    @Test
    void deleteRetorna204NasTresRotas() throws Exception {
        permitir("EXCLUIR");

        for (String rota : List.of("/diarios/1", "/ocorrencias/7", "/fotos/30")) {
            mvc.perform(delete(OBRA + rota).with(usuarioLogado()))
                    .andExpect(status().isNoContent());
        }
        verify(service).excluir(OBRA_ID, 1L);
        verify(ocorrenciaService).excluir(OBRA_ID, 7L);
        verify(fotoService).excluir(OBRA_ID, 30L);
    }

    // ---------- apoio ----------

    private void permitir(String acao) {
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", acao)).thenReturn(true);
    }

    private static RequestPostProcessor usuarioLogado() {
        var usuario = new UsuarioAutenticado(1L, "eng");
        return authentication(new UsernamePasswordAuthenticationToken(usuario, null, List.of()));
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder req, String corpo) {
        return req.contentType(MediaType.APPLICATION_JSON).content(corpo);
    }

    private static List<String> rotasDeExclusao() {
        return List.of(OBRA + "/diarios/1", OBRA + "/ocorrencias/7", OBRA + "/fotos/30");
    }

    private static MockMultipartFile foto() {
        return new MockMultipartFile("arquivo", "foto.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[]{1, 2, 3});
    }

    private static FotoDto fotoDto() {
        return new FotoDto(30L, 7L, "foto.jpg", null, DEZ_HORAS, "image/jpeg");
    }

    private static DiarioDto diarioDto() {
        return new DiarioDto(1L, OBRA_ID, DIA, "ENSOLARADO", "Concretagem", List.of(), List.of(), 0L);
    }

    private static OcorrenciaDto ocorrenciaDto() {
        return new OcorrenciaDto(7L, 1L, "LOGISTICA", "Atraso do aço", DEZ_HORAS,
                new MembroDiarioDto(3L, 1L, "Maria"), null, List.of(), 0L);
    }
}
