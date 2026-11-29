package br.com.obras.cronograma.repository;

import br.com.obras.cronograma.domain.Cronograma;
import br.com.obras.cronograma.domain.Fase;
import br.com.obras.cronograma.domain.Medicao;
import br.com.obras.cronograma.domain.enums.StatusMedicao;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Valida a migration V13 (medição) e o mapeamento JPA contra um Postgres real (ddl-auto: validate). */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
class MedicaoRepositoryTest {
    private static final LocalDate HOJE = LocalDate.now();

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private CronogramaRepository cronogramas;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbc;

    private Long obraId;
    private Long usuarioId;

    @BeforeEach
    void inserirObraEUsuario() {
        usuarioId = jdbc.queryForObject("INSERT INTO usuario (nome, situacao, login, senha_hash) "
                + "VALUES ('Mestre', 'ATIVO', 'mestre', 'hash') RETURNING id", Long.class);
        Long auditavelId = jdbc.queryForObject(
                "INSERT INTO auditavel (excluido) VALUES (false) RETURNING id", Long.class);
        obraId = jdbc.queryForObject("INSERT INTO obra (nome, tipologia, endereco, inicio_previsto, fim_previsto, "
                + "status, responsavel_id, auditavel_id) VALUES ('Obra', 'RESIDENCIAL', 'Rua A', DATE '2026-01-01', "
                + "DATE '2026-12-31', 'PLANEJADA', ?, ?) RETURNING id", Long.class, usuarioId, auditavelId);
    }

    @Test
    void persisteMedicaoAprovadaComAvaliador() {
        Cronograma cronograma = Cronograma.criar(obraId);
        Fase fase = cronograma.adicionarFase("Alvenaria", null, 1, HOJE.minusDays(5), HOJE.plusDays(5));
        Medicao medicao = fase.aferirMedicao("Alvenaria", "m²", new BigDecimal("12.500"), HOJE, null, usuarioId);
        medicao.aprovar(usuarioId);
        cronogramas.saveAndFlush(cronograma);
        entityManager.clear();

        List<Medicao> medicoes = cronogramas.findByObraId(obraId).orElseThrow().listarMedicoes();

        assertEquals(1, medicoes.size());
        assertEquals(StatusMedicao.APROVADA, medicoes.get(0).getStatus());
        assertEquals(new BigDecimal("12.500"), medicoes.get(0).getQuantidadeExecutada());
    }

    @Test
    void bancoRecusaMedicaoRejeitadaSemMotivo() {
        Cronograma cronograma = Cronograma.criar(obraId);
        cronograma.adicionarFase("Alvenaria", null, 1, HOJE.minusDays(5), HOJE.plusDays(5));
        cronogramas.saveAndFlush(cronograma);
        Long faseId = jdbc.queryForObject("SELECT id FROM fase", Long.class);

        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
                "INSERT INTO medicao (fase_id, descricao_servico, unidade, quantidade_executada, data_afericao, "
                        + "aferidor_id, status, avaliador_id, data_avaliacao) "
                        + "VALUES (?, 'Alvenaria', 'm²', 1, CURRENT_DATE, ?, 'REJEITADA', ?, CURRENT_DATE)",
                faseId, usuarioId, usuarioId));
    }
}
