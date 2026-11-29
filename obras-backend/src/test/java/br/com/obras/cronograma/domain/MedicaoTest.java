package br.com.obras.cronograma.domain;

import br.com.obras.cronograma.domain.enums.StatusMedicao;
import br.com.obras.shared.exception.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MedicaoTest {
    private static final Long MESTRE_ID = 7L;
    private static final Long GESTOR_ID = 3L;
    private static final LocalDate HOJE = LocalDate.now();
    private static final BigDecimal QUANTIDADE = new BigDecimal("120.5");

    private Cronograma cronograma;
    private Fase fase;

    @BeforeEach
    void criarFase() {
        cronograma = Cronograma.criar(1L);
        fase = cronograma.adicionarFase("Alvenaria", null, 1, HOJE.minusDays(10), HOJE.plusDays(20));
    }

    private Medicao aferir() {
        return fase.aferirMedicao("Alvenaria de vedação", "m²", QUANTIDADE, HOJE, null, MESTRE_ID);
    }

    @Test
    void aferirMedicaoNasceAguardandoValidacao() {
        Medicao medicao = aferir();

        assertEquals(StatusMedicao.AGUARDANDO_VALIDACAO, medicao.getStatus());
        assertEquals(MESTRE_ID, medicao.getAferidorId());
        assertNull(medicao.getAvaliadorId());
        assertTrue(fase.possuiMedicoes());
    }

    @Test
    void lancaExcecaoQuandoQuantidadeNaoEhPositiva() {
        assertThrows(RegraNegocioException.class,
                () -> fase.aferirMedicao("Alvenaria", "m²", BigDecimal.ZERO, HOJE, null, MESTRE_ID));
    }

    @Test
    void lancaExcecaoQuandoDataDaAfericaoEstaNoFuturo() {
        assertThrows(RegraNegocioException.class,
                () -> fase.aferirMedicao("Alvenaria", "m²", QUANTIDADE, HOJE.plusDays(1), null, MESTRE_ID));
    }

    @Test
    void lancaExcecaoQuandoServicoNaoEhInformado() {
        assertThrows(RegraNegocioException.class,
                () -> fase.aferirMedicao("  ", "m²", QUANTIDADE, HOJE, null, MESTRE_ID));
    }

    @Test
    void lancaExcecaoAoAferirEmFaseCancelada() {
        fase.cancelarFase();

        assertThrows(RegraNegocioException.class, this::aferir);
    }

    @Test
    void aprovarMedicaoPendenteRegistraAvaliador() {
        Medicao medicao = aferir();

        medicao.aprovar(GESTOR_ID);

        assertEquals(StatusMedicao.APROVADA, medicao.getStatus());
        assertEquals(GESTOR_ID, medicao.getAvaliadorId());
        assertEquals(HOJE, medicao.getDataAvaliacao());
    }

    @Test
    void rejeitarMedicaoPendenteGuardaOMotivo() {
        Medicao medicao = aferir();

        medicao.rejeitar(GESTOR_ID, "Quantidade acima do executado");

        assertEquals(StatusMedicao.REJEITADA, medicao.getStatus());
        assertEquals("Quantidade acima do executado", medicao.getMotivoRejeicao());
    }

    @Test
    void lancaExcecaoAoRejeitarSemMotivo() {
        Medicao medicao = aferir();

        assertThrows(RegraNegocioException.class, () -> medicao.rejeitar(GESTOR_ID, " "));
        assertEquals(StatusMedicao.AGUARDANDO_VALIDACAO, medicao.getStatus());
    }

    @Test
    void lancaExcecaoAoAvaliarMedicaoJaAprovada() {
        Medicao medicao = aferir();
        medicao.aprovar(GESTOR_ID);

        assertThrows(RegraNegocioException.class, () -> medicao.aprovar(GESTOR_ID));
        assertThrows(RegraNegocioException.class, () -> medicao.rejeitar(GESTOR_ID, "Erro"));
    }

    @Test
    void lancaExcecaoAoAprovarMedicaoJaRejeitada() {
        Medicao medicao = aferir();
        medicao.rejeitar(GESTOR_ID, "Erro de medição");

        assertThrows(RegraNegocioException.class, () -> medicao.aprovar(GESTOR_ID));
    }

    @Test
    void lancaExcecaoAoRemoverFaseComMedicao() {
        ReflectionTestUtils.setField(fase, "id", 10L);
        aferir();

        assertThrows(RegraNegocioException.class, () -> cronograma.removerFase(fase.getId()));
    }

    @Test
    void listaMedicoesDoCronogramaMaisRecentesPrimeiro() {
        Fase outra = cronograma.adicionarFase("Cobertura", null, 2, HOJE, HOJE.plusDays(30));
        fase.aferirMedicao("Antiga", "m²", QUANTIDADE, HOJE.minusDays(5), null, MESTRE_ID);
        outra.aferirMedicao("Recente", "m²", QUANTIDADE, HOJE, null, MESTRE_ID);

        List<Medicao> medicoes = cronograma.listarMedicoes();

        assertEquals(List.of("Recente", "Antiga"), medicoes.stream().map(Medicao::getDescricaoServico).toList());
    }
}
