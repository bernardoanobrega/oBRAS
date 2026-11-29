package br.com.obras.diario;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers(disabledWithoutDocker = true)
class V5_1IntegridadeObraMigrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    private String schema;
    private long usuarioId;
    private long obraId;
    private long alocacaoId;

    @Test
    void versaoV51Aplicada() throws SQLException {
        setup("5.1");
        assertTrue(versoesAplicadas().contains("5.1"));
    }

    @Test
    void migrationV51AplicaSobreV4ComDados() throws SQLException {
        schema = freshSchema();
        migrate("4");
        try (Connection c = connection()) {
            usuarioId = insertUsuario(c, "v51base");
            obraId = insertObra(c, usuarioId, "Obra V4");
            alocacaoId = insertAlocacao(c, obraId, usuarioId);
            long diarioId = inserirDiario(obraId, "2026-11-18", "ENSOLARADO");
            inserirEquipe(diarioId, alocacaoId);
            long ocorrenciaId = inserirOcorrencia(diarioId, alocacaoId);
            inserirParalisacao(ocorrenciaId);
            inserirFoto(ocorrenciaId);
        }
        assertEquals(List.of("1", "2", "3", "3.1", "4"), versoesAplicadas());

        migrate("5.1");
        assertTrue(versoesAplicadas().containsAll(List.of("5", "5.1")));

        try (Connection c = connection()) {
            assertAll(
                () -> assertEquals(1, contar(c, "registro_diario")),
                () -> assertEquals(1, contar(c, "registro_diario_equipe")),
                () -> assertEquals(1, contar(c, "ocorrencia")),
                () -> assertEquals(1, contar(c, "paralisacao")),
                () -> assertEquals(1, contar(c, "registro_fotografico"))
            );
        }
    }

    @Test
    void constraintsAlteradasExistem() throws SQLException {
        setup("5.1");
        assertAll(
            () -> assertEquals("a", fkDeleteAction("fk_reg_diario_equipe_alocacao")),
            () -> assertEquals("a", fkDeleteAction("fk_ocorrencia_alocacao")),
            () -> assertEquals("c", fkDeleteAction("fk_ocorrencia_registro_diario")),
            () -> assertEquals("c", fkDeleteAction("fk_reg_fotografico_ocorrencia")),
            () -> assertTrue(fkDeferrada("fk_reg_diario_equipe_alocacao")),
            () -> assertTrue(fkDeferrada("fk_ocorrencia_alocacao")),
            () -> assertTrue(triggerExiste("trg_validar_alocacao_mesma_obra_diario_equipe", "registro_diario_equipe")),
            () -> assertTrue(triggerExiste("trg_validar_alocacao_mesma_obra_ocorrencia", "ocorrencia"))
        );
    }

    @Test
    void triggerRejeitaAlocacaoDeOutraObra() throws SQLException {
        setup("5.1");
        long outraObraId;
        long outraAlocacaoId;
        try (Connection c = connection()) {
            long outroUsuarioId = insertUsuario(c, "v51outra");
            outraObraId = insertObra(c, outroUsuarioId, "Obra B");
            outraAlocacaoId = insertAlocacao(c, outraObraId, outroUsuarioId);
        }
        long diarioId = inserirDiario(obraId, "2026-11-18", "ENSOLARADO");

        assertViolacao("""
            INSERT INTO registro_diario_equipe (registro_diario_id, alocacao_obra_id)
            VALUES (%d, %d)
            """.formatted(diarioId, outraAlocacaoId), "ck_alocacao_mesma_obra_diario");

        assertViolacao("""
            INSERT INTO ocorrencia (id, registro_diario_id, alocacao_obra_id,
                                    data_hora, categoria, descricao)
            VALUES (%d, %d, %d, TIMESTAMP '2026-11-18 10:00:00', 'OUTRO', 'Autor de outra obra')
            """.formatted(insertAuditavel(), diarioId, outraAlocacaoId), "ck_alocacao_mesma_obra_diario");
    }

    @Test
    void triggerAceitaAlocacaoEncerradaDaMesmaObra() throws SQLException {
        setup("5.1");
        long diarioId = inserirDiario(obraId, "2026-11-18", "ENSOLARADO");
        long encerradaId;
        try (Connection c = connection()) {
            long outroUsuarioId = insertUsuario(c, "v51encerrada");
            encerradaId = insertAlocacaoEncerrada(c, obraId, outroUsuarioId);
        }
        inserirEquipe(diarioId, encerradaId);
        assertTrue(inserirOcorrencia(diarioId, encerradaId) > 0);
    }

    @Test
    void apagarObraCascateiaDiarioOcorrenciaParalisacaoEFoto() throws SQLException {
        setup("5.1");
        long diarioId = inserirDiario(obraId, "2026-11-18", "ENSOLARADO");
        inserirEquipe(diarioId, alocacaoId);
        long ocorrenciaId = inserirOcorrencia(diarioId, alocacaoId);
        inserirParalisacao(ocorrenciaId);
        inserirFoto(ocorrenciaId);

        try (Connection c = connection()) {
            c.setAutoCommit(false);
            try (Statement st = c.createStatement()) {
                st.executeUpdate("DELETE FROM obra WHERE id = " + obraId);
            }
            c.commit();
            assertAll(
                () -> assertEquals(0, contar(c, "registro_diario")),
                () -> assertEquals(0, contar(c, "registro_diario_equipe")),
                () -> assertEquals(0, contar(c, "ocorrencia")),
                () -> assertEquals(0, contar(c, "paralisacao")),
                () -> assertEquals(0, contar(c, "registro_fotografico")),
                () -> assertEquals(0, contar(c, "alocacao_obra")),
                () -> assertTrue(contar(c, "auditavel") >= 4, "histórico sobrevive")
            );
        }
    }

    private void setup(String target) throws SQLException {
        schema = freshSchema();
        migrate(target);
        try (Connection c = connection()) {
            usuarioId = insertUsuario(c, "v51setup");
            obraId = insertObra(c, usuarioId, "Obra V5.1");
            alocacaoId = insertAlocacao(c, obraId, usuarioId);
        }
    }

    private void migrate(String target) {
        var config = Flyway.configure()
            .dataSource(jdbcUrl(schema), POSTGRES.getUsername(), POSTGRES.getPassword())
            .locations("classpath:db/migration")
            .schemas(schema)
            .defaultSchema(schema);
        if (target != null) config.target(MigrationVersion.fromVersion(target));
        config.load().migrate();
    }

    private String freshSchema() throws SQLException {
        String nome = "v51_" + UUID.randomUUID().toString().replace("-", "");
        try (Connection c = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             Statement st = c.createStatement()) {
            st.executeUpdate("CREATE SCHEMA " + nome);
        }
        return nome;
    }

    private Connection connection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl(schema), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    private String jdbcUrl(String nomeSchema) {
        String base = POSTGRES.getJdbcUrl();
        return base + (base.contains("?") ? "&" : "?") + "currentSchema=" + nomeSchema;
    }

    private long insertAuditavel() throws SQLException {
        try (Connection c = connection();
             PreparedStatement ps = c.prepareStatement("INSERT INTO auditavel DEFAULT VALUES RETURNING id");
             ResultSet rs = ps.executeQuery()) {
            assertTrue(rs.next());
            return rs.getLong(1);
        }
    }

    private long insertUsuario(Connection c, String prefixo) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("""
            INSERT INTO usuario (nome, situacao, login, senha_hash)
            VALUES (?, 'ATIVO', ?, 'hash') RETURNING id
            """)) {
            ps.setString(1, "Usuario " + prefixo);
            ps.setString(2, prefixo + "-" + UUID.randomUUID());
            try (ResultSet rs = ps.executeQuery()) { assertTrue(rs.next()); return rs.getLong(1); }
        }
    }

    private long insertObra(Connection c, long responsavelId, String nome) throws SQLException {
        long auditavelId = insertAuditavel();
        try (PreparedStatement ps = c.prepareStatement("""
            INSERT INTO obra (nome, tipologia, endereco, inicio_previsto, fim_previsto,
                              status, responsavel_id, auditavel_id)
            VALUES (?, 'RESIDENCIAL', 'Rua X', DATE '2026-01-01', DATE '2026-12-31',
                    'EM_ANDAMENTO', ?, ?) RETURNING id
            """)) {
            ps.setString(1, nome);
            ps.setLong(2, responsavelId);
            ps.setLong(3, auditavelId);
            try (ResultSet rs = ps.executeQuery()) { assertTrue(rs.next()); return rs.getLong(1); }
        }
    }

    private long insertAlocacao(Connection c, long obraId, long usuarioId) throws SQLException {
        return insertAlocacao(c, obraId, usuarioId, null);
    }

    private long insertAlocacaoEncerrada(Connection c, long obraId, long usuarioId) throws SQLException {
        return insertAlocacao(c, obraId, usuarioId, "DATE '2026-01-02'");
    }

    private long insertAlocacao(Connection c, long obraId, long usuarioId, String fim) throws SQLException {
        String sql = "INSERT INTO alocacao_obra (obra_id, usuario_id, data_inicio, data_fim) " +
                     "VALUES (?, ?, DATE '2026-01-01', " + (fim == null ? "NULL" : fim) + ") RETURNING id";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, obraId);
            ps.setLong(2, usuarioId);
            try (ResultSet rs = ps.executeQuery()) { assertTrue(rs.next()); return rs.getLong(1); }
        }
    }

    private long inserirDiario(long obraId, String data, String clima) throws SQLException {
        long id = insertAuditavel();
        try (Connection c = connection();
             PreparedStatement ps = c.prepareStatement("""
                 INSERT INTO registro_diario (id, obra_id, data, clima, descricao)
                 VALUES (?, ?, ?::date, ?, 'Descrição do diário')
                 """)) {
            ps.setLong(1, id); ps.setLong(2, obraId); ps.setString(3, data); ps.setString(4, clima);
            ps.executeUpdate();
        }
        return id;
    }

    private void inserirEquipe(long diarioId, long alocacaoId) throws SQLException {
        executar("""
            INSERT INTO registro_diario_equipe (registro_diario_id, alocacao_obra_id)
            VALUES (%d, %d)
            """.formatted(diarioId, alocacaoId));
    }

    private long inserirOcorrencia(long diarioId, long alocacaoId) throws SQLException {
        long id = insertAuditavel();
        try (Connection c = connection();
             PreparedStatement ps = c.prepareStatement("""
                 INSERT INTO ocorrencia (id, registro_diario_id, alocacao_obra_id,
                                         data_hora, categoria, descricao)
                 VALUES (?, ?, ?, TIMESTAMP '2026-11-18 10:00:00', 'OUTRO', 'Ocorrência do diário')
                 """)) {
            ps.setLong(1, id); ps.setLong(2, diarioId); ps.setLong(3, alocacaoId); ps.executeUpdate();
        }
        return id;
    }

    private void inserirParalisacao(long ocorrenciaId) throws SQLException {
        executar("""
            INSERT INTO paralisacao (id, inicio_paralisacao, fim_paralisacao)
            VALUES (%d, TIMESTAMP '2026-11-18 10:00:00', TIMESTAMP '2026-11-18 11:00:00')
            """.formatted(ocorrenciaId));
    }

    private void inserirFoto(long ocorrenciaId) throws SQLException {
        long id = insertAuditavel();
        try (Connection c = connection();
             PreparedStatement ps = c.prepareStatement("""
                 INSERT INTO registro_fotografico (id, ocorrencia_id, arquivo, legenda)
                 VALUES (?, ?, 'foto.png', 'Fachada leste')
                 """)) {
            ps.setLong(1, id); ps.setLong(2, ocorrenciaId); ps.executeUpdate();
        }
    }

    private void executar(String sql) throws SQLException {
        try (Connection c = connection(); Statement st = c.createStatement()) { st.executeUpdate(sql); }
    }

    private void assertViolacao(String sql, String trecho) throws SQLException {
        SQLException erro = assertThrows(SQLException.class, () -> executar(sql));
        String mensagem = erro.getMessage() == null ? "" : erro.getMessage().toLowerCase(Locale.ROOT);
        assertTrue(mensagem.contains(trecho.toLowerCase(Locale.ROOT)), "Mensagem: " + mensagem);
    }

    private long contar(Connection c, String tabela) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT count(*) FROM " + tabela)) {
            assertTrue(rs.next()); return rs.getLong(1);
        }
    }

    private String fkDeleteAction(String nome) throws SQLException {
        try (Connection c = connection();
             PreparedStatement ps = c.prepareStatement("""
                 SELECT c.confdeltype FROM pg_constraint c
                 JOIN pg_class t ON t.oid = c.conrelid
                 JOIN pg_namespace n ON n.oid = t.relnamespace
                 WHERE n.nspname = ? AND c.conname = ? AND c.contype = 'f'
                 """)) {
            ps.setString(1, schema); ps.setString(2, nome);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getString(1) : null; }
        }
    }

    private boolean fkDeferrada(String nome) throws SQLException {
        try (Connection c = connection();
             PreparedStatement ps = c.prepareStatement("""
                 SELECT c.condeferrable AND c.condeferred FROM pg_constraint c
                 JOIN pg_class t ON t.oid = c.conrelid
                 JOIN pg_namespace n ON n.oid = t.relnamespace
                 WHERE n.nspname = ? AND c.conname = ? AND c.contype = 'f'
                 """)) {
            ps.setString(1, schema); ps.setString(2, nome);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() && rs.getBoolean(1); }
        }
    }

    private boolean triggerExiste(String nome, String tabela) throws SQLException {
        try (Connection c = connection();
             PreparedStatement ps = c.prepareStatement("""
                 SELECT 1 FROM pg_trigger tg
                 JOIN pg_class c ON c.oid = tg.tgrelid
                 JOIN pg_namespace n ON n.oid = c.relnamespace
                 WHERE n.nspname = ? AND c.relname = ? AND tg.tgname = ? AND NOT tg.tgisinternal
                 """)) {
            ps.setString(1, schema); ps.setString(2, tabela); ps.setString(3, nome);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    private List<String> versoesAplicadas() throws SQLException {
        try (Connection c = connection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                "SELECT version FROM flyway_schema_history WHERE success ORDER BY installed_rank")) {
            List<String> versoes = new ArrayList<>();
            while (rs.next()) versoes.add(rs.getString(1));
            return versoes;
        }
    }
}
