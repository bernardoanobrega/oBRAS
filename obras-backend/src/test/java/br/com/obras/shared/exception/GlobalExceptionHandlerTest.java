package br.com.obras.shared.exception;

import br.com.obras.dashboard.controller.DashboardController;
import br.com.obras.dashboard.service.DashboardService;
import br.com.obras.shared.security.JwtService;
import br.com.obras.shared.security.PermissaoEvaluator;
import br.com.obras.shared.security.SecurityConfig;
import br.com.obras.shared.security.UsuarioAutenticado;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Erros de roteamento seguem o formato padrão { status, mensagem, campos, timestamp }, sem virar 500. */
@WebMvcTest(controllers = DashboardController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "app.cors.allowed-origins=http://localhost:5173")
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mvc;

    @MockBean
    private DashboardService service;

    @MockBean(name = "perm")
    private PermissaoEvaluator perm;

    @MockBean
    private JwtService jwtService;

    private static RequestPostProcessor usuarioLogado() {
        var usuario = new UsuarioAutenticado(1L, "admin");
        return authentication(new UsernamePasswordAuthenticationToken(usuario, null, List.of()));
    }

    @Test
    void retorna404NoFormatoPadraoQuandoRotaNaoExiste() throws Exception {
        mvc.perform(get("/api/rota-que-nao-existe").with(usuarioLogado()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Endereço não encontrado"));
    }

    @Test
    void retorna405QuandoMetodoNaoEhSuportadoNaRota() throws Exception {
        mvc.perform(delete("/api/dashboard").with(usuarioLogado()))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void continuaExigindoAutenticacaoAntesDeResponderRotaInexistente() throws Exception {
        mvc.perform(get("/api/rota-que-nao-existe")).andExpect(status().isUnauthorized());
    }
}
