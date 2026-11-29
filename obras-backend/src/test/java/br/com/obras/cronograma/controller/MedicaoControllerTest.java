package br.com.obras.cronograma.controller;

import br.com.obras.cronograma.service.CronogramaService;
import br.com.obras.shared.security.JwtService;
import br.com.obras.shared.security.PermissaoEvaluator;
import br.com.obras.shared.security.SecurityConfig;
import br.com.obras.shared.security.UsuarioAutenticado;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Permissões das medições: aferir exige CRONOGRAMA:CRIAR e aprovar/rejeitar exige CRONOGRAMA:APROVAR. */
@WebMvcTest(controllers = CronogramaController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "app.cors.allowed-origins=http://localhost:5173")
class MedicaoControllerTest {
    private static final Long OBRA_ID = 4L;
    private static final String URL_MEDICOES = "/api/obras/4/cronograma/medicoes";
    private static final String URL_AFERIR = "/api/obras/4/cronograma/fases/9/medicoes";
    private static final String MEDICAO_VALIDA = """
            {"descricaoServico":"Alvenaria","unidade":"m²","quantidadeExecutada":12.5,"dataAfericao":"%s"}
            """.formatted(LocalDate.now());

    @Autowired
    private MockMvc mvc;

    @MockBean
    private CronogramaService service;

    @MockBean(name = "perm")
    private PermissaoEvaluator perm;

    @MockBean
    private JwtService jwtService;

    private static RequestPostProcessor usuarioLogado() {
        var usuario = new UsuarioAutenticado(1L, "mestre");
        return authentication(new UsernamePasswordAuthenticationToken(usuario, null, List.of()));
    }

    @Test
    void retorna401SemAutenticacao() throws Exception {
        mvc.perform(get(URL_MEDICOES)).andExpect(status().isUnauthorized());
    }

    @Test
    void retorna403AoListarSemPermissaoDeVisualizar() throws Exception {
        when(perm.pode(OBRA_ID, "CRONOGRAMA", "VISUALIZAR")).thenReturn(false);

        mvc.perform(get(URL_MEDICOES).with(usuarioLogado())).andExpect(status().isForbidden());
        verify(service, never()).listarMedicoes(anyLong(), any());
    }

    @Test
    void retorna403AoAferirSemPermissaoDeCriar() throws Exception {
        when(perm.pode(OBRA_ID, "CRONOGRAMA", "CRIAR")).thenReturn(false);

        mvc.perform(post(URL_AFERIR).with(usuarioLogado())
                        .contentType(MediaType.APPLICATION_JSON).content(MEDICAO_VALIDA))
                .andExpect(status().isForbidden());
        verify(service, never()).aferirMedicao(anyLong(), anyLong(), any(), anyLong());
    }

    @Test
    void retorna403AoAprovarSemPermissaoDeAprovar() throws Exception {
        when(perm.pode(OBRA_ID, "CRONOGRAMA", "APROVAR")).thenReturn(false);

        mvc.perform(patch(URL_MEDICOES + "/1/aprovar").with(usuarioLogado()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        verify(service, never()).aprovarMedicao(anyLong(), anyLong(), anyLong());
    }

    @Test
    void retorna403AoRejeitarSemPermissaoDeAprovar() throws Exception {
        when(perm.pode(OBRA_ID, "CRONOGRAMA", "APROVAR")).thenReturn(false);

        mvc.perform(patch(URL_MEDICOES + "/1/rejeitar").with(usuarioLogado())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Errada\"}"))
                .andExpect(status().isForbidden());
        verify(service, never()).rejeitarMedicao(anyLong(), anyLong(), any(), anyLong());
    }

    @Test
    void retorna400AoAferirSemQuantidade() throws Exception {
        when(perm.pode(OBRA_ID, "CRONOGRAMA", "CRIAR")).thenReturn(true);

        mvc.perform(post(URL_AFERIR).with(usuarioLogado()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"descricaoServico\":\"Alvenaria\",\"unidade\":\"m²\",\"dataAfericao\":\"2026-01-10\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("quantidadeExecutada"));
    }

    @Test
    void retorna400AoRejeitarSemMotivo() throws Exception {
        when(perm.pode(OBRA_ID, "CRONOGRAMA", "APROVAR")).thenReturn(true);

        mvc.perform(patch(URL_MEDICOES + "/1/rejeitar").with(usuarioLogado())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"\"}"))
                .andExpect(status().isBadRequest());
        verify(service, never()).rejeitarMedicao(anyLong(), anyLong(), any(), anyLong());
    }
}
