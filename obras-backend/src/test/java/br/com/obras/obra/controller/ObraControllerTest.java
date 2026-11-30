package br.com.obras.obra.controller;

import br.com.obras.obra.dto.AtualizarObraDto;
import br.com.obras.obra.dto.NovaObraDto;
import br.com.obras.obra.dto.ObraDto;
import br.com.obras.obra.service.ObraService;
import br.com.obras.shared.exception.GlobalExceptionHandler;
import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.security.JwtService;
import br.com.obras.shared.security.PermissaoEvaluator;
import br.com.obras.shared.security.SecurityConfig;
import br.com.obras.shared.security.UsuarioAutenticado;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ObraController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = "app.cors.allowed-origins=http://localhost:5173")
class ObraControllerTest {
    private static final String BASE = "/api/obras";
    private static final Long OBRA_ID = 7L;
    private static final String ATUALIZAR = """
            {"nome":"Residencial Aurora","descricao":"Atualizada",
             "tipologia":"RESIDENCIAL","endereco":"Rua Central, 10",
             "inicioPrevisto":"2026-01-01","fimPrevisto":"2026-12-31",
             "art":"ART-10","responsavelId":null,"status":null}
            """;
    private static final String RESPONSAVEL = "{\"usuarioId\":10}";

    @Autowired private MockMvc mvc;
    @MockBean private ObraService service;
    @MockBean(name = "perm") private PermissaoEvaluator perm;
    @MockBean private JwtService jwtService;

    @Test
    void postCriaObraRetorna201() throws Exception {
        when(perm.podeGlobal("DETALHES_OBRA", "CRIAR")).thenReturn(true);
        when(service.criar(any(NovaObraDto.class))).thenReturn(dto());

        mvc.perform(post(BASE).with(usuarioLogado())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"nome":"Residencial Aurora","descricao":"Bloco A",
                     "tipologia":"RESIDENCIAL","endereco":"Rua Central, 10",
                     "inicioPrevisto":"2026-01-01","fimPrevisto":"2026-12-31",
                     "art":"ART-10","responsavelId":null}
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(OBRA_ID))
            .andExpect(jsonPath("$.nome").value("Residencial Aurora"));
    }

    @Test
    void postSemNomeRetorna400ComCampo() throws Exception {
        when(perm.podeGlobal("DETALHES_OBRA", "CRIAR")).thenReturn(true);

        mvc.perform(post(BASE).with(usuarioLogado())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"nome":"","tipologia":"RESIDENCIAL","endereco":"Rua Central",
                     "inicioPrevisto":"2026-01-01","fimPrevisto":"2026-12-31"}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.campos[0].campo").value("nome"));
        verifyNoInteractions(service);
    }

    @Test
    void getListaFiltradaRetornaSomenteObraDoUsuario() throws Exception {
        when(service.listar()).thenReturn(List.of(dto()));
        when(perm.pode(8L, "DETALHES_OBRA", "VISUALIZAR")).thenReturn(false);

        mvc.perform(get(BASE).with(usuarioLogado(10L, "ana")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(OBRA_ID))
            .andExpect(jsonPath("$[1]").doesNotExist());

        mvc.perform(get(BASE + "/8").with(usuarioLogado(20L, "joao")))
            .andExpect(status().isForbidden());
        verify(service, never()).buscar(8L);
    }

    @Test
    void getInexistenteRetorna404() throws Exception {
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "VISUALIZAR")).thenReturn(true);
        when(service.buscar(OBRA_ID)).thenThrow(new RecursoNaoEncontradoException("Obra", OBRA_ID));
        mvc.perform(get(BASE + "/" + OBRA_ID).with(usuarioLogado()))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void putAtualizaRetorna200() throws Exception {
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "EDITAR")).thenReturn(true);
        when(service.atualizar(eq(OBRA_ID), any(AtualizarObraDto.class))).thenReturn(dto());
        mvc.perform(put(BASE + "/" + OBRA_ID).with(usuarioLogado())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"nome":"Residencial Aurora","descricao":"Atualizada",
                     "tipologia":"RESIDENCIAL","endereco":"Rua Central, 10",
                     "inicioPrevisto":"2026-01-01","fimPrevisto":"2026-12-31",
                     "art":"ART-10","responsavelId":null,"status":null}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("Residencial Aurora"));
    }

    @Test
    void putComStatusRetorna400() throws Exception {
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "EDITAR")).thenReturn(true);

        mvc.perform(put(BASE + "/" + OBRA_ID).with(usuarioLogado())
                .contentType(MediaType.APPLICATION_JSON)
                .content(ATUALIZAR.replace("\"status\":null", "\"status\":\"EM_ANDAMENTO\"")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.campos[0].campo").value("status"));
        verifyNoInteractions(service);
    }

    @Test
    void putComResponsavelRetorna400() throws Exception {
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "EDITAR")).thenReturn(true);

        mvc.perform(put(BASE + "/" + OBRA_ID).with(usuarioLogado())
                .contentType(MediaType.APPLICATION_JSON)
                .content(ATUALIZAR.replace("\"responsavelId\":null", "\"responsavelId\":10")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.campos[0].campo").value("responsavelId"));
        verifyNoInteractions(service);
    }

    @Test
    void semTokenRecebe401() throws Exception {
        mvc.perform(get(BASE)).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void semPermissaoRetorna403() throws Exception {
        when(perm.podeGlobal("DETALHES_OBRA", "CRIAR")).thenReturn(false);
        mvc.perform(post(BASE).with(usuarioLogado())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"nome":"Residencial Aurora","tipologia":"RESIDENCIAL","endereco":"Rua Central",
                     "inicioPrevisto":"2026-01-01","fimPrevisto":"2026-12-31"}
                    """))
            .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void usuarioSemPermissaoRecebe403() throws Exception {
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "VISUALIZAR")).thenReturn(false);

        mvc.perform(get(BASE + "/" + OBRA_ID).with(usuarioLogado()))
            .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void usuarioAlocadoNaoAcessaOutraObra() throws Exception {
        when(perm.pode(8L, "DETALHES_OBRA", "VISUALIZAR")).thenReturn(true);
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "VISUALIZAR")).thenReturn(false);

        mvc.perform(get(BASE + "/" + OBRA_ID).with(usuarioLogado()))
            .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void transicaoSemPermissaoRetorna403() throws Exception {
        mvc.perform(post(BASE + "/" + OBRA_ID + "/iniciar").with(usuarioLogado()))
            .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void definirResponsavelRetorna200() throws Exception {
        permitirEdicao();
        when(service.definirResponsavel(OBRA_ID, 10L)).thenReturn(dto());

        mvc.perform(put(BASE + "/" + OBRA_ID + "/responsavel").with(usuarioLogado())
                .contentType(MediaType.APPLICATION_JSON).content(RESPONSAVEL))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(OBRA_ID));
    }

    @Test
    void definirResponsavelInativoRetorna422() throws Exception {
        permitirEdicao();
        when(service.definirResponsavel(OBRA_ID, 10L))
            .thenThrow(new RegraNegocioException("Responsável deve ser um usuário ativo"));

        mvc.perform(put(BASE + "/" + OBRA_ID + "/responsavel").with(usuarioLogado())
                .contentType(MediaType.APPLICATION_JSON).content(RESPONSAVEL))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void iniciarRetorna200() throws Exception {
        permitirEdicao();
        when(service.iniciar(OBRA_ID)).thenReturn(dto());

        mvc.perform(post(BASE + "/" + OBRA_ID + "/iniciar").with(usuarioLogado()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(OBRA_ID));
    }

    @Test
    void iniciarSemResponsavelRetorna422() throws Exception {
        permitirEdicao();
        when(service.iniciar(OBRA_ID))
            .thenThrow(new RegraNegocioException("A obra exige um responsável para ser iniciada"));

        mvc.perform(post(BASE + "/" + OBRA_ID + "/iniciar").with(usuarioLogado()))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void concluirRetorna200() throws Exception {
        permitirEdicao();
        when(service.concluir(OBRA_ID)).thenReturn(dto());

        mvc.perform(post(BASE + "/" + OBRA_ID + "/concluir").with(usuarioLogado()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(OBRA_ID));
    }

    @Test
    void concluirDePlanejadaRetorna422() throws Exception {
        permitirEdicao();
        when(service.concluir(OBRA_ID))
            .thenThrow(new RegraNegocioException("Transição de status inválida"));

        mvc.perform(post(BASE + "/" + OBRA_ID + "/concluir").with(usuarioLogado()))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    void cancelarRetorna200() throws Exception {
        permitirEdicao();
        when(service.cancelar(OBRA_ID)).thenReturn(dto());

        mvc.perform(post(BASE + "/" + OBRA_ID + "/cancelar").with(usuarioLogado()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(OBRA_ID));
    }

    @Test
    void cancelarDeConcluidaRetorna422() throws Exception {
        permitirEdicao();
        when(service.cancelar(OBRA_ID))
            .thenThrow(new RegraNegocioException("Obra concluída ou cancelada não pode ser alterada"));

        mvc.perform(post(BASE + "/" + OBRA_ID + "/cancelar").with(usuarioLogado()))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.status").value(422));
    }

    @ParameterizedTest(name = "{0} sem EDITAR → 403")
    @MethodSource("rotasDeEdicao")
    void edicaoSemPermissaoRetorna403(String nome, MockHttpServletRequestBuilder requisicao) throws Exception {
        mvc.perform(requisicao.with(usuarioLogado()))
            .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void equipeSemPermissaoRetorna403() throws Exception {
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "VISUALIZAR")).thenReturn(false);

        mvc.perform(get(BASE + "/" + OBRA_ID + "/equipe").with(usuarioLogado()))
            .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    static Stream<Arguments> rotasDeEdicao() {
        return Stream.of(
            Arguments.of("PUT /obras/{obraId}",
                put(BASE + "/" + OBRA_ID).contentType(MediaType.APPLICATION_JSON).content(ATUALIZAR)),
            Arguments.of("PUT /responsavel",
                put(BASE + "/" + OBRA_ID + "/responsavel").contentType(MediaType.APPLICATION_JSON).content(RESPONSAVEL)),
            Arguments.of("POST /paralisar", post(BASE + "/" + OBRA_ID + "/paralisar")),
            Arguments.of("POST /retomar", post(BASE + "/" + OBRA_ID + "/retomar")),
            Arguments.of("POST /concluir", post(BASE + "/" + OBRA_ID + "/concluir")),
            Arguments.of("POST /cancelar", post(BASE + "/" + OBRA_ID + "/cancelar"))
        );
    }

    @Test
    void erroSegueFormatoApiError() throws Exception {
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "VISUALIZAR")).thenReturn(true);
        when(service.buscar(OBRA_ID)).thenThrow(new RecursoNaoEncontradoException("Obra", OBRA_ID));
        mvc.perform(get(BASE + "/" + OBRA_ID).with(usuarioLogado()))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.mensagem").isNotEmpty())
            .andExpect(jsonPath("$.campos").isArray())
            .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    private void permitirEdicao() {
        when(perm.pode(OBRA_ID, "DETALHES_OBRA", "EDITAR")).thenReturn(true);
    }

    private static ObraDto dto() {
        return new ObraDto(OBRA_ID, "Residencial Aurora", "Bloco A", "RESIDENCIAL",
            "Rua Central, 10", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31),
            "PLANEJADA", "ART-10", null, null, null);
    }

    private static RequestPostProcessor usuarioLogado() {
        return usuarioLogado(10L, "ana");
    }

    private static RequestPostProcessor usuarioLogado(Long id, String nome) {
        return authentication(new UsernamePasswordAuthenticationToken(
            new UsuarioAutenticado(id, nome), null, List.of()));
    }
}
