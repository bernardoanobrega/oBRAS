package br.com.obras.cronograma.service;

import br.com.obras.cronograma.domain.Cronograma;
import br.com.obras.cronograma.domain.Fase;
import br.com.obras.cronograma.domain.Medicao;
import br.com.obras.cronograma.domain.enums.StatusMedicao;
import br.com.obras.cronograma.dto.CronogramaDto;
import br.com.obras.cronograma.dto.MedicaoDto;
import br.com.obras.cronograma.dto.NovaMedicaoDto;
import br.com.obras.cronograma.dto.RejeitarMedicaoDto;
import br.com.obras.cronograma.repository.CronogramaRepository;
import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import br.com.obras.shared.security.AutorizacaoPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CronogramaServiceTest {
    private static final Long OBRA_ID = 3L;
    private static final Long FASE_ID = 11L;
    private static final Long MESTRE_ID = 7L;
    private static final Long GESTOR_ID = 2L;
    private static final LocalDate HOJE = LocalDate.now();

    private CronogramaRepository cronogramas;
    private CronogramaService service;
    private Cronograma cronograma;
    private Fase fase;

    @BeforeEach
    void configurar() {
        cronogramas = mock(CronogramaRepository.class);
        service = new CronogramaService(cronogramas, mock(AutorizacaoPort.class));
        cronograma = Cronograma.criar(OBRA_ID);
        fase = cronograma.adicionarFase("Alvenaria", null, 1, HOJE.minusDays(10), HOJE.plusDays(20));
        ReflectionTestUtils.setField(fase, "id", FASE_ID);
        when(cronogramas.findByObraId(OBRA_ID)).thenReturn(Optional.of(cronograma));
    }

    private Medicao medicaoComId(Long id, String servico) {
        Medicao medicao = fase.aferirMedicao(servico, "m²", BigDecimal.TEN, HOJE, null, MESTRE_ID);
        ReflectionTestUtils.setField(medicao, "id", id);
        return medicao;
    }

    @Test
    void buscaCronogramaOpcionalDaObraQuandoExiste() {
        Optional<CronogramaDto> encontrado = service.buscarPorObraOpcional(OBRA_ID);

        assertEquals(OBRA_ID, encontrado.orElseThrow().obraId());
    }

    @Test
    void devolveVazioQuandoObraNaoTemCronograma() {
        when(cronogramas.findByObraId(99L)).thenReturn(Optional.empty());

        assertTrue(service.buscarPorObraOpcional(99L).isEmpty());
    }

    @Test
    void aferirMedicaoRegistraOMestreComoAferidor() {
        var dto = new NovaMedicaoDto("Alvenaria de vedação", "m²", new BigDecimal("42.5"), HOJE, "Bloco 1");

        MedicaoDto medicao = service.aferirMedicao(OBRA_ID, FASE_ID, dto, MESTRE_ID);

        assertEquals(StatusMedicao.AGUARDANDO_VALIDACAO, medicao.status());
        assertEquals(MESTRE_ID, medicao.aferidorId());
        assertEquals("F-01", medicao.faseCodigo());
    }

    @Test
    void listaSoAsMedicoesDoStatusInformado() {
        medicaoComId(1L, "Pendente");
        medicaoComId(2L, "Aprovada").aprovar(GESTOR_ID);

        List<MedicaoDto> pendentes = service.listarMedicoes(OBRA_ID, StatusMedicao.AGUARDANDO_VALIDACAO);
        List<MedicaoDto> todas = service.listarMedicoes(OBRA_ID, null);

        assertEquals(List.of("Pendente"), pendentes.stream().map(MedicaoDto::descricaoServico).toList());
        assertEquals(2, todas.size());
    }

    @Test
    void aprovarMedicaoRegistraOGestor() {
        medicaoComId(5L, "Alvenaria");

        MedicaoDto aprovada = service.aprovarMedicao(OBRA_ID, 5L, GESTOR_ID);

        assertEquals(StatusMedicao.APROVADA, aprovada.status());
        assertEquals(GESTOR_ID, aprovada.avaliadorId());
    }

    @Test
    void rejeitarMedicaoGuardaOMotivo() {
        medicaoComId(5L, "Alvenaria");

        MedicaoDto rejeitada = service.rejeitarMedicao(OBRA_ID, 5L, new RejeitarMedicaoDto("Medida errada"),
                GESTOR_ID);

        assertEquals(StatusMedicao.REJEITADA, rejeitada.status());
        assertEquals("Medida errada", rejeitada.motivoRejeicao());
    }

    @Test
    void lancaExcecaoQuandoMedicaoNaoPertenceAObra() {
        assertThrows(RecursoNaoEncontradoException.class, () -> service.aprovarMedicao(OBRA_ID, 404L, GESTOR_ID));
    }
}
