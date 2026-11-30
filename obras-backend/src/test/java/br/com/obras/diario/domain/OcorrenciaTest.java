package br.com.obras.diario.domain;

import br.com.obras.auditoria.domain.AcaoAuditoria;
import br.com.obras.auditoria.domain.Auditavel;
import br.com.obras.auditoria.domain.RegistroAuditoria;
import br.com.obras.shared.exception.RegraNegocioException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OcorrenciaTest {
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 11, 24, 9, 30);

    private final RegistroDiario diario = mock(RegistroDiario.class);
    private final Long autor = 7L; // id da alocação (ADR-21)

    {
        when(diario.getData()).thenReturn(AGORA.toLocalDate()); // diário do dia 24/11
    }

    @Test
    void criaOcorrenciaComDiarioECategoria() {
        Ocorrencia o = Ocorrencia.criar(
            Auditavel.novo(), diario, autor, AGORA, CategoriaOcorrencia.LOGISTICA, "Atraso do concreto", AGORA
        );

        assertAll(
            () -> assertSame(diario, o.getRegistroDiario()),
            () -> assertEquals(autor, o.getAlocacaoObraId()),
            () -> assertEquals(CategoriaOcorrencia.LOGISTICA, o.getCategoria()),
            () -> assertEquals("Atraso do concreto", o.getDescricao()),
            () -> assertEquals(AGORA, o.getDataHora()),
            () -> assertNull(o.getParalisacao()),
            () -> assertTrue(o.getFotos().isEmpty())
        );
    }

    @Test
    void usaAgoraQuandoDataHoraNaoInformada() {
        Ocorrencia o = Ocorrencia.criar(
            Auditavel.novo(), diario, autor, null, CategoriaOcorrencia.OUTRO, "Sem hora", AGORA
        );
        assertEquals(AGORA, o.getDataHora(), "o agora vem do Clock, por parâmetro (ADR-26)");
    }

    @Test
    void rejeitaOcorrenciaSemDiario() {
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
            Ocorrencia.criar(Auditavel.novo(), null, autor, AGORA, CategoriaOcorrencia.OUTRO, "Texto", AGORA)
        );
        assertEquals("Ocorrência precisa estar vinculada a um diário", e.getMessage());
    }

    @Test
    void rejeitaOcorrenciaSemAutor() {
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
            Ocorrencia.criar(Auditavel.novo(), diario, null, AGORA, CategoriaOcorrencia.OUTRO, "Texto", AGORA)
        );
        assertEquals("Autor da ocorrência é obrigatório", e.getMessage());
    }

    @Test
    void rejeitaOcorrenciaSemCategoria() {
        RegraNegocioException e = assertThrows(RegraNegocioException.class, () ->
            Ocorrencia.criar(Auditavel.novo(), diario, autor, AGORA, null, "Texto", AGORA)
        );
        assertEquals("Categoria da ocorrência é obrigatória", e.getMessage());
    }

    @Test
    void editarSubstituiCategoriaEDescricao() {
        Ocorrencia o = novaOcorrencia();

        o.editar(null, CategoriaOcorrencia.SEGURANCA, "Andaime sem guarda-corpo", false, 1L, AGORA);

        assertAll(
            () -> assertEquals(CategoriaOcorrencia.SEGURANCA, o.getCategoria()),
            () -> assertEquals("Andaime sem guarda-corpo", o.getDescricao()),
            () -> assertEquals(AGORA, o.getDataHora())
        );
    }

    @Test
    void editarRejeitaCategoriaNulaEMantemEstado() {
        Ocorrencia o = novaOcorrencia();

        assertThrows(RegraNegocioException.class, () -> o.editar(null, null, "Outra descrição", false, 1L, AGORA));

        assertAll(
            () -> assertEquals(CategoriaOcorrencia.LOGISTICA, o.getCategoria()),
            () -> assertEquals("Atraso do concreto", o.getDescricao())
        );
    }

    @Test
    void editarRejeitaDescricaoVaziaEMantemEstado() {
        Ocorrencia o = novaOcorrencia();

        assertThrows(RegraNegocioException.class, () ->
            o.editar(AGORA.plusHours(1), CategoriaOcorrencia.OUTRO, "  ", false, 1L, AGORA)
        );

        assertAll(
            () -> assertEquals(CategoriaOcorrencia.LOGISTICA, o.getCategoria()),
            () -> assertEquals("Atraso do concreto", o.getDescricao()),
            () -> assertEquals(AGORA, o.getDataHora())
        );
    }

    private Ocorrencia novaOcorrencia() {
        return Ocorrencia.criar(
            Auditavel.novo(), diario, autor, AGORA, CategoriaOcorrencia.LOGISTICA, "Atraso do concreto", AGORA
        );
    }

    @Test
    void rejeitaOcorrenciaSemDescricao() {
        assertAll(
            () -> assertThrows(RegraNegocioException.class, () ->
                Ocorrencia.criar(Auditavel.novo(), diario, autor, AGORA, CategoriaOcorrencia.OUTRO, null, AGORA)),
            () -> assertThrows(RegraNegocioException.class, () ->
                Ocorrencia.criar(Auditavel.novo(), diario, autor, AGORA, CategoriaOcorrencia.OUTRO, "   ", AGORA))
        );
    }

    // ---------- ADR-18: ocorrência no mesmo dia do diário ----------

    @Test
    void rejeitaOcorrenciaDeOutroDia() {
        RegraNegocioException erro = assertThrows(RegraNegocioException.class, () -> Ocorrencia.criar(
            Auditavel.novo(), diario, autor, AGORA.plusDays(1), CategoriaOcorrencia.OUTRO, "Dia seguinte", AGORA
        ));
        assertEquals("A ocorrência deve ser do mesmo dia do diário", erro.getMessage());
    }

    @Test
    void aceitaQualquerHorarioDoMesmoDia() {
        assertAll(
            () -> assertDoesNotThrow(() -> Ocorrencia.criar(Auditavel.novo(), diario, autor,
                AGORA.toLocalDate().atStartOfDay(), CategoriaOcorrencia.OUTRO, "Meia-noite", AGORA)),
            () -> assertDoesNotThrow(() -> Ocorrencia.criar(Auditavel.novo(), diario, autor,
                AGORA.toLocalDate().atTime(23, 59, 59), CategoriaOcorrencia.OUTRO, "Fim do dia", AGORA))
        );
    }

    @Test
    void semDataHoraEmDiarioDeDiaPassadoERecusada() {
        when(diario.getData()).thenReturn(AGORA.toLocalDate().minusDays(3));

        assertThrows(RegraNegocioException.class, () -> Ocorrencia.criar(
            Auditavel.novo(), diario, autor, null, CategoriaOcorrencia.OUTRO, "Registro atrasado sem horário", AGORA
        ), "sem horário vale agora, que é de outro dia: quem registra atrasado informa o horário");
    }

    @Test
    void editarRejeitaDataDeOutroDiaEMantemEstado() {
        Ocorrencia o = novaOcorrencia();

        assertThrows(RegraNegocioException.class, () ->
            o.editar(AGORA.minusDays(1), CategoriaOcorrencia.SEGURANCA, "Mudou de dia", false, 1L, AGORA)
        );

        assertAll(
            () -> assertEquals(AGORA, o.getDataHora()),
            () -> assertEquals(CategoriaOcorrencia.LOGISTICA, o.getCategoria())
        );
    }

    // ---------- ADR-25: a entidade gera o registro de auditoria ----------

    @Test
    void editarGeraAuditoriaComCamposAlterados() {
        Ocorrencia o = novaOcorrencia();

        RegistroAuditoria r = o.editar(null, CategoriaOcorrencia.SEGURANCA, "Atraso do concreto", true, 55L, AGORA);

        assertAll(
            () -> assertEquals(AcaoAuditoria.EDICAO, r.getAcao()),
            () -> assertEquals(55L, r.getUsuarioId()),
            () -> assertEquals(AGORA, r.getDataHora()),
            () -> assertEquals("{\"campos\":[\"categoria\",\"paralisacao\"]}", r.getDetalhe())
        );
    }

    @Test
    void excluirMarcaAuditavelEGeraRegistroDeExclusao() {
        Ocorrencia o = novaOcorrencia();

        RegistroAuditoria r = o.excluir(55L, AGORA);

        assertAll(
            () -> assertTrue(o.getAuditavel().isExcluido()),
            () -> assertEquals(AcaoAuditoria.EXCLUSAO, r.getAcao()),
            () -> assertEquals(AGORA, r.getDataHora())
        );
    }
}
