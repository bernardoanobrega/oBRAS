package br.com.obras.dashboard.controller;

import br.com.obras.dashboard.domain.TipoAlerta;
import br.com.obras.dashboard.dto.DashboardDto;
import br.com.obras.dashboard.dto.ResumoDashboardDto;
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

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Teste de permissão: o dashboard exige DASHBOARD:VISUALIZAR global. */
@WebMvcTest(controllers = DashboardController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "app.cors.allowed-origins=http://localhost:5173")
class DashboardControllerTest {
    private static final String URL_DASHBOARD = "/api/dashboard";
    private static final String URL_ALERTA = "/api/dashboard/obras/1/alertas/ORCAMENTO_ESTOURADO";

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
    void retorna401SemAutenticacao() throws Exception {
        mvc.perform(get(URL_DASHBOARD)).andExpect(status().isUnauthorized());
    }

    @Test
    void retorna403SemPermissaoGlobalDeVisualizarDashboard() throws Exception {
        when(perm.podeGlobal("DASHBOARD", "VISUALIZAR")).thenReturn(false);

        mvc.perform(get(URL_DASHBOARD).with(usuarioLogado()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        verify(service, never()).consolidar();
    }

    @Test
    void retorna403AoDetalharAlertaSemPermissao() throws Exception {
        when(perm.podeGlobal("DASHBOARD", "VISUALIZAR")).thenReturn(false);

        mvc.perform(get(URL_ALERTA).with(usuarioLogado())).andExpect(status().isForbidden());
        verify(service, never()).detalharAlerta(anyLong(), any());
    }

    @Test
    void retornaDashboardComPermissao() throws Exception {
        when(perm.podeGlobal("DASHBOARD", "VISUALIZAR")).thenReturn(true);
        var resumo = new ResumoDashboardDto(1, 1, BigDecimal.TEN, BigDecimal.ONE, BigDecimal.TEN, 50.0, 0, 0);
        when(service.consolidar()).thenReturn(new DashboardDto(resumo, List.of(), List.of()));

        mvc.perform(get(URL_DASHBOARD).with(usuarioLogado()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resumo.totalObras").value(1));
    }

    @Test
    void retorna400QuandoTipoDeAlertaNaoExiste() throws Exception {
        when(perm.podeGlobal("DASHBOARD", "VISUALIZAR")).thenReturn(true);

        mvc.perform(get("/api/dashboard/obras/1/alertas/INEXISTENTE").with(usuarioLogado()))
                .andExpect(status().isBadRequest());
        verify(service, never()).detalharAlerta(1L, TipoAlerta.ORCAMENTO_ESTOURADO);
    }
}
