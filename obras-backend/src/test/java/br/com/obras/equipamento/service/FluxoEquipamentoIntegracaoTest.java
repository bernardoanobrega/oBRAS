package br.com.obras.equipamento.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import br.com.obras.auditoria.service.AuditoriaService;
import br.com.obras.equipamento.domain.StatusEquipamento;
import br.com.obras.equipamento.domain.TipoEquipamento;
import br.com.obras.equipamento.dto.AlocacaoEquipamentoDto;
import br.com.obras.equipamento.dto.AlocarEquipamentoDto;
import br.com.obras.equipamento.dto.DevolverEquipamentoDto;
import br.com.obras.equipamento.dto.EquipamentoCriacaoDto;
import br.com.obras.equipamento.dto.ProrrogarAlocacaoDto;
import br.com.obras.equipamento.dto.TransferirEquipamentoDto;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.port.ObraPort;
import br.com.obras.shared.port.ObraResumo;
import br.com.obras.shared.port.UsuarioPort;
import br.com.obras.shared.port.UsuarioResumo;
import br.com.obras.shared.security.CurrentUser;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Integração dos services com o banco real e o AuditoriaService de verdade: confere o mapeamento com
 * id compartilhado, a ordem de gravação na transferência e o JSON dos registros de auditoria (jsonb).
 * Ports de obra e usuário são simulados; as chaves estrangeiras para obra e usuário são suspensas
 * na transação do teste. O usuário autenticado é simulado em {@code CurrentUser.id()}.
 */
@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Import({EquipamentoService.class, AlocacaoEquipamentoService.class, AuditoriaService.class})
class FluxoEquipamentoIntegracaoTest {

    private static final Long OBRA_A = 100L;
    private static final Long OBRA_B = 200L;
    private static final Long RESPONSAVEL = 5L;
    private static final Long USUARIO_LOGADO = 1L;
    private static final int REGISTROS_ESPERADOS_NO_CICLO = 10;

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @MockBean
    private ObraPort obraPort;

    @MockBean
    private UsuarioPort usuarioPort;

    private final EquipamentoService equipamentoService;
    private final AlocacaoEquipamentoService alocacaoService;
    private final TestEntityManager entityManager;
    private final JdbcTemplate jdbc;
    private MockedStatic<CurrentUser> usuarioAtual;

    @Autowired
    FluxoEquipamentoIntegracaoTest(EquipamentoService equipamentoService,
            AlocacaoEquipamentoService alocacaoService, TestEntityManager entityManager, JdbcTemplate jdbc) {
        this.equipamentoService = equipamentoService;
        this.alocacaoService = alocacaoService;
        this.entityManager = entityManager;
        this.jdbc = jdbc;
    }

    @BeforeEach
    void prepararCenario() {
        usuarioAtual = mockStatic(CurrentUser.class);
        usuarioAtual.when(CurrentUser::id).thenReturn(USUARIO_LOGADO);
        entityManager.getEntityManager()
                .createNativeQuery("SET LOCAL session_replication_role = replica")
                .executeUpdate();
        when(obraPort.buscarResumo(OBRA_A)).thenReturn(Optional.of(new ObraResumo(OBRA_A, "Obra A", false)));
        when(obraPort.buscarResumo(OBRA_B)).thenReturn(Optional.of(new ObraResumo(OBRA_B, "Obra B", false)));
        when(usuarioPort.buscarResumo(RESPONSAVEL))
        .thenReturn(Optional.of(new UsuarioResumo(RESPONSAVEL, "Maria")));
    }

    @AfterEach
    void encerrarCenario() {
        usuarioAtual.close();
    }

    private LocalDate daquiADias(long dias) {
        return LocalDate.now().plusDays(dias);
    }

    private void gravarELimpar() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("Percorre o ciclo completo do equipamento e registra cada mudança na auditoria")
    void percorreCicloCompletoERegistraAuditoria() {
        Long equipamentoId = equipamentoService.cadastrar(
                new EquipamentoCriacaoDto("PAT-001", "Betoneira 400L", TipoEquipamento.MAQUINA)).id();
        gravarELimpar();

        alocacaoService.alocar(OBRA_A, equipamentoId,
                new AlocarEquipamentoDto(RESPONSAVEL, daquiADias(7), "Fundação"));
        gravarELimpar();

        AlocacaoEquipamentoDto transferida = alocacaoService.transferir(OBRA_A, equipamentoId,
                new TransferirEquipamentoDto(OBRA_B, RESPONSAVEL, daquiADias(14), null));
        gravarELimpar();

        alocacaoService.prorrogar(OBRA_B, transferida.id(), new ProrrogarAlocacaoDto(daquiADias(30)));
        gravarELimpar();

        alocacaoService.devolver(OBRA_B, equipamentoId, new DevolverEquipamentoDto("Sem avarias"));
        gravarELimpar();

        equipamentoService.desativar(equipamentoId);
        gravarELimpar();
        equipamentoService.reativar(equipamentoId);
        gravarELimpar();

        List<AlocacaoEquipamentoDto> historico = alocacaoService.listarHistorico(equipamentoId);
        assertThat(equipamentoService.buscar(equipamentoId).status()).isEqualTo(StatusEquipamento.DISPONIVEL);
        assertThat(historico).hasSize(2);
        assertThat(historico).extracting(AlocacaoEquipamentoDto::obraId).containsExactly(OBRA_B, OBRA_A);
        assertThat(historico).noneMatch(AlocacaoEquipamentoDto::estaAtiva);
        assertThat(alocacaoService.listarAtivasDaObra(OBRA_B)).isEmpty();

        assertThat(contar("select count(*) from registro_auditoria")).isEqualTo(REGISTROS_ESPERADOS_NO_CICLO);
        assertThat(contar("select count(*) from registro_auditoria where detalhe is null")).isZero();
        assertThat(contar("select count(*) from registro_auditoria where usuario_id <> " + USUARIO_LOGADO)).isZero();
    }

    @Test
    @DisplayName("Mantém o equipamento alocado com uma única alocação ativa após a transferência")
    void mantemUnicaAlocacaoAtivaAposTransferencia() {
        Long equipamentoId = equipamentoService.cadastrar(
                new EquipamentoCriacaoDto("PAT-002", "Furadeira de impacto", TipoEquipamento.FERRAMENTA)).id();
        alocacaoService.alocar(OBRA_A, equipamentoId, new AlocarEquipamentoDto(RESPONSAVEL, daquiADias(7), null));
        gravarELimpar();

        alocacaoService.transferir(OBRA_A, equipamentoId,
                new TransferirEquipamentoDto(OBRA_B, RESPONSAVEL, daquiADias(14), null));
        gravarELimpar();

        assertThat(equipamentoService.buscar(equipamentoId).status()).isEqualTo(StatusEquipamento.ALOCADO);
        assertThat(alocacaoService.listarAtivasDaObra(OBRA_A)).isEmpty();
        assertThat(alocacaoService.listarAtivasDaObra(OBRA_B)).hasSize(1);
        assertThat(contar("select count(*) from alocacao_equipamento where data_fim is null")).isEqualTo(1);
    }

    @Test
    @DisplayName("Rejeita código de patrimônio duplicado usando o banco real")
    void rejeitaCodigoPatrimonioDuplicadoNoBancoReal() {
        equipamentoService.cadastrar(new EquipamentoCriacaoDto("PAT-003", "Andaime", TipoEquipamento.OUTRO));
        gravarELimpar();

        assertThatThrownBy(() -> equipamentoService.cadastrar(
                new EquipamentoCriacaoDto("PAT-003", "Andaime fachadeiro", TipoEquipamento.OUTRO)))
                .isInstanceOf(RegraNegocioException.class);
    }

    private int contar(String sql) {
        Integer total = jdbc.queryForObject(sql, Integer.class);
        return total == null ? 0 : total;
    }
}