package br.com.obras.diario.service;

import br.com.obras.auditoria.service.AuditoriaService;
import br.com.obras.diario.domain.CategoriaOcorrencia;
import br.com.obras.diario.domain.Clima;
import br.com.obras.diario.dto.AlterarDiarioDto;
import br.com.obras.diario.dto.AlterarOcorrenciaDto;
import br.com.obras.diario.dto.DiarioDto;
import br.com.obras.diario.dto.NovaOcorrenciaDto;
import br.com.obras.diario.dto.NovoDiarioDto;
import br.com.obras.diario.dto.OcorrenciaDto;
import br.com.obras.diario.dto.ParalisacaoDto;
import br.com.obras.diario.mapper.DiarioMapper;
import br.com.obras.obra.mapper.EquipeMembroMapper;
import br.com.obras.obra.mapper.ObraMapper;
import br.com.obras.obra.service.EquipeDados;
import br.com.obras.obra.service.ObraEquipeAdapter;
import br.com.obras.obra.service.ObraService;
import br.com.obras.shared.PortsDoBancoDeTeste;
import br.com.obras.shared.security.AutorizacaoPort;
import br.com.obras.shared.security.UsuarioAutenticado;
import br.com.obras.shared.storage.ArquivoStorageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ADR-23 / L36: lock otimista na edição do diário e da ocorrência, com banco real.
 *
 * <p>A classe roda <b>sem</b> a transação do teste: cada chamada ao service é uma
 * transação confirmada, como uma requisição HTTP. O cenário é o do "lost update":
 * A e B leem a mesma versão; B salva primeiro; quando A salva, a edição dele precisa
 * ser recusada (409), e não apagar a de B. Cada teste usa uma obra nova.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({PortsDoBancoDeTeste.class, EquipeDados.class, ObraEquipeAdapter.class, DiarioService.class,
        OcorrenciaService.class, FotoService.class,
        DiarioMapper.class, AuditoriaService.class, ObraService.class, ObraMapper.class, EquipeMembroMapper.class})
@Testcontainers(disabledWithoutDocker = true)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class LockOtimistaIntegracaoTest {
    private static final LocalDate DIA = LocalDate.of(2026, 11, 18);
    private static final LocalDateTime DEZ_HORAS = DIA.atTime(10, 0);

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired private DiarioService service;
    @Autowired private OcorrenciaService ocorrenciaService;
    @Autowired private JdbcTemplate jdbc;
    @MockBean private ArquivoStorageService storage;
    @MockBean private AutorizacaoPort autorizacao;

    private long usuario;
    private long obra;

    @BeforeEach
    void setup() {
        usuario = contar("""
                INSERT INTO usuario (nome, situacao, login, senha_hash)
                VALUES ('Maria', 'ATIVO', 'maria' || gen_random_uuid(), 'hash') RETURNING id
                """);
        long auditavel = contar("INSERT INTO auditavel DEFAULT VALUES RETURNING id");
        obra = contar("""
                INSERT INTO obra (nome, tipologia, endereco, inicio_previsto, fim_previsto,
                                  status, responsavel_id, auditavel_id)
                VALUES ('Obra', 'RESIDENCIAL', 'Rua X', DATE '2026-01-01', DATE '2026-12-31',
                        'EM_ANDAMENTO', ?, ?)
                RETURNING id
                """, usuario, auditavel);
        contar("""
                INSERT INTO alocacao_obra (obra_id, usuario_id, data_inicio)
                VALUES (?, ?, DATE '2026-01-01') RETURNING id
                """, obra, usuario);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new UsuarioAutenticado(usuario, "maria"), null, List.of()));
    }

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    // ---------- diário ----------

    @Test
    void diarioNovoComecaNaVersaoZero() {
        DiarioDto criado = service.criar(obra, new NovoDiarioDto(DIA, Clima.ENSOLARADO, "Manhã", Set.of()));

        assertAll(
                () -> assertEquals(0L, criado.versao()),
                () -> assertEquals(0L, versaoNoBanco("registro_diario", criado.id()))
        );
    }

    /** V11: linha gravada sem informar a versão (como os diários que já existiam) começa em 0. */
    @Test
    void migrationV11DaVersaoZeroAsLinhasExistentes() {
        long auditavel = contar("INSERT INTO auditavel DEFAULT VALUES RETURNING id");
        jdbc.update("INSERT INTO registro_diario (id, obra_id, data, clima) VALUES (?, ?, DATE '2026-11-19', 'NUBLADO')",
                auditavel, obra);

        assertAll(
                () -> assertEquals(0L, versaoNoBanco("registro_diario", auditavel)),
                () -> assertEquals("NO", jdbc.queryForObject("""
                        SELECT is_nullable FROM information_schema.columns
                        WHERE table_name = 'ocorrencia' AND column_name = 'versao'
                        """, String.class), "versao é NOT NULL também na ocorrência")
        );
    }

    @Test
    void edicaoDoDiarioComVersaoDesatualizadaEhRecusadaENaoApagaAOutra() {
        DiarioDto lidoPorAmbos = service.criar(obra, new NovoDiarioDto(DIA, Clima.ENSOLARADO, "Manhã", Set.of()));

        DiarioDto deB = service.editar(obra, lidoPorAmbos.id(),
                new AlterarDiarioDto(Clima.CHUVA_FORTE, "Edição de B", Set.of(), lidoPorAmbos.versao()));
        assertThrows(OptimisticLockingFailureException.class, () -> service.editar(obra, lidoPorAmbos.id(),
                new AlterarDiarioDto(Clima.NUBLADO, "Edição de A", Set.of(), lidoPorAmbos.versao())));

        DiarioDto atual = service.buscar(obra, lidoPorAmbos.id());
        assertAll(
                () -> assertEquals("Edição de B", atual.descricao(), "a edição de B não foi apagada"),
                () -> assertEquals("CHUVA_FORTE", atual.clima()),
                () -> assertTrue(deB.versao() > lidoPorAmbos.versao(), "salvar aumenta a versão"),
                () -> assertEquals(deB.versao(), atual.versao())
        );
    }

    @Test
    void versaoDevolvidaNaEdicaoDoDiarioEhADoBanco() {
        DiarioDto criado = service.criar(obra, new NovoDiarioDto(DIA, Clima.ENSOLARADO, "Manhã", Set.of()));

        DiarioDto editado = service.editar(obra, criado.id(),
                new AlterarDiarioDto(Clima.NUBLADO, "Tarde", Set.of(), criado.versao()));

        assertEquals(versaoNoBanco("registro_diario", criado.id()), editado.versao(),
                "com a versão devolvida, a próxima edição da mesma tela não leva 409 falso");
        service.editar(obra, criado.id(), new AlterarDiarioDto(Clima.NUBLADO, "Noite", Set.of(), editado.versao()));
    }

    // ---------- ocorrência ----------

    @Test
    void edicaoDaOcorrenciaComVersaoDesatualizadaEhRecusadaENaoApagaAOutra() {
        OcorrenciaDto lidaPorAmbos = ocorrencia(null);

        ocorrenciaService.editar(obra, lidaPorAmbos.id(), alterar("Edição de B", null, lidaPorAmbos.versao()));
        assertThrows(OptimisticLockingFailureException.class, () -> ocorrenciaService.editar(obra,
                lidaPorAmbos.id(), alterar("Edição de A", null, lidaPorAmbos.versao())));

        assertEquals("Edição de B", jdbc.queryForObject(
                "SELECT descricao FROM ocorrencia WHERE id = ?", String.class, lidaPorAmbos.id()));
    }

    /** D3: mudar só a paralisação (outra tabela) também muda a versão da ocorrência. */
    @Test
    void editarSoAParalisacaoTambemMudaAVersao() {
        ParalisacaoDto manha = new ParalisacaoDto(DEZ_HORAS, DEZ_HORAS.plusHours(2));
        OcorrenciaDto criada = ocorrencia(manha);

        OcorrenciaDto editada = ocorrenciaService.editar(obra, criada.id(),
                alterar("Chuva", new ParalisacaoDto(DEZ_HORAS, DEZ_HORAS.plusHours(5)), criada.versao()));

        assertAll(
                () -> assertNotEquals(criada.versao(), editada.versao(), "versão mudou"),
                () -> assertEquals(versaoNoBanco("ocorrencia", criada.id()), editada.versao(),
                        "a versão devolvida é a do banco, não uma que só mudaria no commit"),
                () -> assertThrows(OptimisticLockingFailureException.class, () -> ocorrenciaService.editar(
                        obra, criada.id(), alterar("Chuva", manha, criada.versao())),
                        "quem leu antes da mudança de paralisação leva 409")
        );
    }

    // ---------- apoio ----------

    private OcorrenciaDto ocorrencia(ParalisacaoDto paralisacao) {
        long diario = service.criar(obra, new NovoDiarioDto(DIA, Clima.CHUVA_FORTE, "Dia", Set.of())).id();
        return ocorrenciaService.adicionar(obra, diario,
                new NovaOcorrenciaDto(CategoriaOcorrencia.INTEMPERIE, "Chuva", DEZ_HORAS, paralisacao));
    }

    private static AlterarOcorrenciaDto alterar(String descricao, ParalisacaoDto paralisacao, Long versao) {
        return new AlterarOcorrenciaDto(CategoriaOcorrencia.INTEMPERIE, descricao, DEZ_HORAS, paralisacao, versao);
    }

    private long versaoNoBanco(String tabela, long id) {
        return contar("SELECT versao FROM " + tabela + " WHERE id = ?", id);
    }

    private long contar(String sql, Object... parametros) {
        return jdbc.queryForObject(sql, Long.class, parametros);
    }
}
