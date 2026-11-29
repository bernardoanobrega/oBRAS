package br.com.obras.obra.controller;

import br.com.obras.shared.port.CargoResumo;
import br.com.obras.shared.exception.GlobalExceptionHandler;
import br.com.obras.shared.port.CargoConsultaPort;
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
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.stream.Stream;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CargoController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@TestPropertySource(properties = "app.cors.allowed-origins=http://localhost:5173")
class CargoControllerTest {
    private static final String BASE = "/api/cargos";

    @Autowired private MockMvc mvc;
    @MockBean private CargoConsultaPort cargos;
    @MockBean(name = "perm") private PermissaoEvaluator perm;
    @MockBean private JwtService jwtService;

    @Test
    void getCargoRetornaCargos() throws Exception {
        permissao();
        when(cargos.listar()).thenReturn(List.of(new CargoResumo(20L, "Engenheiro")));

        mvc.perform(get(BASE).with(usuarioLogado()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(20))
                .andExpect(jsonPath("$[0].nome").value("Engenheiro"));
    }

    @Test
    void getCargoAceitaPermissaoCriar() throws Exception {
        when(perm.podeGlobal("DETALHES_OBRA", "CRIAR")).thenReturn(true);
        when(perm.podeEmAlgumaObra("DETALHES_OBRA", "CRIAR")).thenReturn(true);
        when(cargos.listar()).thenReturn(List.of());

        mvc.perform(get(BASE).with(usuarioLogado()))
                .andExpect(status().isOk());
    }

    @Test
    void getCargoBloqueiaSemPermissao() throws Exception {
        mvc.perform(get(BASE).with(usuarioLogado()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(cargos);
    }

    @Test
    void getCargoPermitidoSoComCriarEmAlgumaObra() throws Exception {
        // quem só aloca (CRIAR) precisa ler os cargos para escolher no modal
        when(perm.podeEmAlgumaObra("DETALHES_OBRA", "CRIAR")).thenReturn(true);
        when(cargos.listar()).thenReturn(List.of());

        mvc.perform(get(BASE).with(usuarioLogado()))
                .andExpect(status().isOk());
    }

    @Test
    void criarNaoLiberaAlterarCargos() throws Exception {
        // CRIAR não implica EDITAR: só a leitura foi liberada
        when(perm.podeGlobal("DETALHES_OBRA", "CRIAR")).thenReturn(true);
        when(perm.podeEmAlgumaObra("DETALHES_OBRA", "CRIAR")).thenReturn(true);

        mvc.perform(put(BASE + "/20").with(usuarioLogado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void postCargoNaoImplementado() throws Exception {
        permissao();

        mvc.perform(post(BASE).with(usuarioLogado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());
    }

    @Test
    void postCargoBloqueiaSemPermissao() throws Exception {
        mvc.perform(post(BASE).with(usuarioLogado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void putCargoNaoImplementado() throws Exception {
        permissao();

        mvc.perform(put(BASE + "/20").with(usuarioLogado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());
    }

    @Test
    void putCargoBloqueiaSemPermissao() throws Exception {
        mvc.perform(put(BASE + "/20").with(usuarioLogado())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteCargoNaoImplementado() throws Exception {
        permissao();

        mvc.perform(delete(BASE + "/20").with(usuarioLogado()))
                .andExpect(status().isOk());
    }

    @Test
    void deleteCargoBloqueiaSemPermissao() throws Exception {
        mvc.perform(delete(BASE + "/20").with(usuarioLogado()))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "{0} sem token → 401")
    @MethodSource("rotas")
    void semTokenRetorna401EmTodasAsRotas(String nome, MockHttpServletRequestBuilder requisicao) throws Exception {
        mvc.perform(requisicao).andExpect(status().isUnauthorized());
        verifyNoInteractions(cargos);
    }

    static Stream<Arguments> rotas() {
        return Stream.of(
            Arguments.of("GET /cargos", get(BASE)),
            Arguments.of("POST /cargos", post(BASE).contentType(MediaType.APPLICATION_JSON).content("{}")),
            Arguments.of("PUT /cargos/{id}", put(BASE + "/20").contentType(MediaType.APPLICATION_JSON).content("{}")),
            Arguments.of("DELETE /cargos/{id}", delete(BASE + "/20"))
        );
    }

    private void permissao() {
        when(perm.podeGlobal("DETALHES_OBRA", "EDITAR")).thenReturn(true);
        when(perm.podeEmAlgumaObra("DETALHES_OBRA", "EDITAR")).thenReturn(true);
    }

    private static RequestPostProcessor usuarioLogado() {
        return authentication(new UsernamePasswordAuthenticationToken(
                new UsuarioAutenticado(10L, "ana"), null, List.of()));
    }
}
