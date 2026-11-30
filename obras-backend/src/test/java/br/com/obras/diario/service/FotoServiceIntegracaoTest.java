package br.com.obras.diario.service;

import br.com.obras.auditoria.service.AuditoriaService;
import br.com.obras.diario.FotoFixtures;
import br.com.obras.diario.domain.CategoriaOcorrencia;
import br.com.obras.diario.domain.Clima;
import br.com.obras.diario.dto.NovaOcorrenciaDto;
import br.com.obras.diario.dto.NovoDiarioDto;
import br.com.obras.diario.mapper.DiarioMapper;
import br.com.obras.obra.mapper.EquipeMembroMapper;
import br.com.obras.obra.mapper.ObraMapper;
import br.com.obras.obra.service.EquipeDados;
import br.com.obras.obra.service.ObraEquipeAdapter;
import br.com.obras.obra.service.ObraService;
import br.com.obras.shared.PortsDoBancoDeTeste;
import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.security.AutorizacaoPort;
import br.com.obras.shared.security.UsuarioAutenticado;
import br.com.obras.shared.storage.ArquivoStorageService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({PortsDoBancoDeTeste.class, EquipeDados.class, ObraEquipeAdapter.class,
        DiarioService.class, OcorrenciaService.class, FotoService.class, DiarioMapper.class, AuditoriaService.class, ObraService.class,
        ObraMapper.class, EquipeMembroMapper.class, ArquivoStorageService.class})
class FotoServiceIntegracaoTest {
    private static final LocalDate DIA = LocalDate.of(2026, 11, 18);
    private static final LocalDateTime DEZ_HORAS = DIA.atTime(10, 0);
    static final Path STORAGE = criarDiretorio();

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void storage(DynamicPropertyRegistry registry) {
        registry.add("app.storage.base-path", STORAGE::toString);
    }

    @Autowired private DiarioService service;
    @Autowired private OcorrenciaService ocorrenciaService;
    @Autowired private FotoService fotoService;
    @Autowired private ArquivoStorageService storage;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EntityManager em;
    @Autowired private PlatformTransactionManager transacoes;
    @MockBean private AutorizacaoPort autorizacao;

    private long usuario;
    private long obraA;
    private long obraB;

    @BeforeEach
    void setup() throws IOException {
        limparStorage();
        usuario = usuario("Maria");
        obraA = obra();
        obraB = obra();
        alocacao(obraA, usuario);
        alocacao(obraB, usuario);
        autenticar();
    }

    @AfterEach
    void limparContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void uploadInvalidoFalha() throws Exception {
        long ocorrencia = ocorrencia(obraA, diario(obraA));

        RegraNegocioException pdf = assertThrows(RegraNegocioException.class,
                () -> fotoService.anexar(obraA, ocorrencia, FotoFixtures.pdf("invalido.pdf"), null));
        RegraNegocioException extensaoFalsa = assertThrows(RegraNegocioException.class,
                () -> fotoService.anexar(obraA, ocorrencia,
                        FotoFixtures.extensaoFalsa("extensao-falsa.jpg"), null));
        em.flush();

        assertAll(
                () -> assertEquals("Fotos: use PNG ou JPG", pdf.getMessage()),
                () -> assertEquals("Fotos: use PNG ou JPG", extensaoFalsa.getMessage(),
                        "mensagem das fotos, não a dos documentos (que aceita PDF)"),
                () -> assertEquals(0L, contar("SELECT count(*) FROM registro_fotografico")),
                () -> assertTrue(arquivos().isEmpty(), "nenhum dos dois chega ao disco")
        );
    }

    @Test
    void uploadValidoGravaEBuscaBytes() throws Exception {
        long ocorrencia = ocorrencia(obraA, diario(obraA));
        byte[] bytes = FotoFixtures.jpg();

        var foto = fotoService.anexar(obraA, ocorrencia,
                FotoFixtures.multipart("fachada.jpg", "image/jpeg", bytes), "Fachada leste");
        em.flush();
        var download = fotoService.buscar(obraA, foto.id());

        assertAll(
                () -> assertTrue(foto.nomeArquivo().endsWith(".jpg")),
                () -> assertEquals("Fachada leste", foto.legenda()),
                () -> assertEquals(MediaType.IMAGE_JPEG, download.mediaType()),
                () -> assertEquals("image/jpeg", foto.contentType(), "metadado do L35"),
                () -> assertArrayEquals(bytes, download.resource().getContentAsByteArray()),
                () -> assertEquals(1, arquivos().size())
        );
    }

    /**
     * Arquivo órfão: o anexarFoto termina sem erro, mas a transação é desfeita depois
     * (como uma falha no commit). Sem a transação do teste, para o rollback ser o real:
     * o gancho afterCompletion precisa apagar o arquivo, e a ficha não pode ficar no banco.
     */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void arquivoEDescartadoSeATransacaoForDesfeitaDepois() throws Exception {
        long ocorrencia = ocorrencia(obraA, diario(obraA));
        TransactionTemplate transacao = new TransactionTemplate(transacoes);

        long fotoId = transacao.execute(status -> {
            long id = fotoService.anexar(obraA, ocorrencia, FotoFixtures.jpg("fachada.jpg"), null).id();
            assertEquals(1, contarArquivos(), "o arquivo foi gravado no disco");
            status.setRollbackOnly(); // a transação falha depois que o método já retornou
            return id;
        });

        assertAll(
                () -> assertEquals(0L, contar("SELECT count(*) FROM registro_fotografico WHERE id = ?", fotoId)),
                () -> assertTrue(arquivos().isEmpty(), "rollback apagou o arquivo: nada órfão no disco")
        );
    }

    /** L35, item 5: a criação da foto é auditada, pelo usuário autenticado. */
    @Test
    void uploadAuditaCriacao() throws Exception {
        long ocorrencia = ocorrencia(obraA, diario(obraA));

        var foto = fotoService.anexar(obraA, ocorrencia, FotoFixtures.png("planta.png"), null);
        em.flush();

        assertAll(
                () -> assertEquals("image/png", foto.contentType()),
                () -> assertEquals(List.of("CRIACAO"), jdbc.queryForList(
                        "SELECT acao FROM registro_auditoria WHERE auditavel_id = ?", String.class, foto.id())),
                () -> assertEquals(List.of(usuario), jdbc.queryForList(
                        "SELECT usuario_id FROM registro_auditoria WHERE auditavel_id = ?", Long.class, foto.id()))
        );
    }

    @Test
    void rejeitaOcorrenciaDeOutraObraNoService() throws Exception {
        long ocorrenciaB = ocorrencia(obraB, diario(obraB));

        assertThrows(RecursoNaoEncontradoException.class,
                () -> fotoService.anexar(obraA, ocorrenciaB, FotoFixtures.jpg("fachada.jpg"), null));

        assertAll(
                () -> assertEquals(0L, contar("SELECT count(*) FROM registro_fotografico")),
                () -> assertTrue(arquivos().isEmpty(), "nenhum arquivo é gravado para ocorrência de outra obra")
        );
    }

    private void autenticar() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new UsuarioAutenticado(usuario, "maria"), null, List.of()));
    }

    private long diario(long obra) {
        return service.criar(obra, new NovoDiarioDto(DIA, Clima.ENSOLARADO, "Diário", Set.of())).id();
    }

    private long ocorrencia(long obra, long diario) {
        return ocorrenciaService.adicionar(obra, diario,
                new NovaOcorrenciaDto(CategoriaOcorrencia.OUTRO, "Com foto", DEZ_HORAS, null)).id();
    }

    private long usuario(String nome) {
        return id("""
                INSERT INTO usuario (nome, situacao, login, senha_hash)
                VALUES (?, 'ATIVO', ? || gen_random_uuid(), 'hash') RETURNING id
                """, nome, nome);
    }

    private long obra() {
        long auditavel = id("INSERT INTO auditavel DEFAULT VALUES RETURNING id");
        return id("""
                INSERT INTO obra (nome, tipologia, endereco, inicio_previsto, fim_previsto,
                                  status, responsavel_id, auditavel_id)
                VALUES ('Obra', 'RESIDENCIAL', 'Rua X', DATE '2026-01-01', DATE '2026-12-31',
                        'EM_ANDAMENTO', ?, ?)
                RETURNING id
                """, usuario, auditavel);
    }

    private void alocacao(long obra, long usuarioId) {
        id("""
                INSERT INTO alocacao_obra (obra_id, usuario_id, data_inicio)
                VALUES (?, ?, DATE '2026-01-01') RETURNING id
                """, obra, usuarioId);
    }

    private long id(String sql, Object... parametros) {
        return jdbc.queryForObject(sql, Long.class, parametros);
    }

    private long contar(String sql, Object... parametros) {
        return jdbc.queryForObject(sql, Long.class, parametros);
    }

    private int contarArquivos() {
        try {
            return arquivos().size();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private List<Path> arquivos() throws IOException {
        try (var fluxo = Files.walk(STORAGE)) {
            return fluxo.filter(Files::isRegularFile).toList();
        }
    }

    private void limparStorage() throws IOException {
        try (var fluxo = Files.walk(STORAGE)) {
            for (Path caminho : fluxo.sorted(Comparator.reverseOrder()).toList()) {
                if (!caminho.equals(STORAGE)) Files.deleteIfExists(caminho);
            }
        }
    }

    private static Path criarDiretorio() {
        try {
            return Files.createTempDirectory("obras-fotos-service-");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
