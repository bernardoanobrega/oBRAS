package br.com.obras.dashboard.service;

import br.com.obras.cronograma.service.CronogramaService;
import br.com.obras.dashboard.domain.NivelAlerta;
import br.com.obras.dashboard.domain.SituacaoGeral;
import br.com.obras.dashboard.domain.TipoAlerta;
import br.com.obras.dashboard.dto.AlertaDetalheDto;
import br.com.obras.dashboard.dto.DashboardDto;
import br.com.obras.dashboard.dto.ObraIndicadoresDto;
import br.com.obras.dashboard.dto.TipoValor;
import br.com.obras.equipamento.dto.AlocacaoEquipamentoDto;
import br.com.obras.equipamento.service.AlocacaoEquipamentoService;
import br.com.obras.estoque.domain.SituacaoSaldo;
import br.com.obras.estoque.dto.SaldoDto;
import br.com.obras.estoque.service.EstoqueService;
import br.com.obras.obra.dto.ObraDto;
import br.com.obras.obra.service.ObraService;
import br.com.obras.orcamento.domain.SaudeFinanceira;
import br.com.obras.orcamento.domain.StatusOrcamento;
import br.com.obras.orcamento.dto.IndicadorSaudeFinanceiraDto;
import br.com.obras.orcamento.dto.ItemOrcadoDto;
import br.com.obras.orcamento.dto.OrcamentoDto;
import br.com.obras.orcamento.service.OrcamentoService;
import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DashboardServiceTest {
    private static final Long OBRA_ESTOURADA = 1L;
    private static final Long OBRA_SEM_PLANOS = 2L;
    private static final LocalDate HOJE = LocalDate.now();

    private ObraService obras;
    private OrcamentoService orcamentos;
    private CronogramaService cronogramas;
    private EstoqueService estoque;
    private AlocacaoEquipamentoService equipamentos;
    private DashboardService service;

    @BeforeEach
    void configurar() {
        obras = mock(ObraService.class);
        orcamentos = mock(OrcamentoService.class);
        cronogramas = mock(CronogramaService.class);
        estoque = mock(EstoqueService.class);
        equipamentos = mock(AlocacaoEquipamentoService.class);
        service = new DashboardService(obras, orcamentos, cronogramas, estoque, equipamentos);

        when(obras.listar()).thenReturn(List.of(obra(OBRA_ESTOURADA, "Residencial"), obra(OBRA_SEM_PLANOS, "Galpão")));
        when(orcamentos.buscarPorObraOpcional(anyLong())).thenReturn(Optional.empty());
        when(orcamentos.buscarPorObraOpcional(OBRA_ESTOURADA)).thenReturn(Optional.of(orcamentoEstourado()));
        when(cronogramas.buscarPorObraOpcional(anyLong())).thenReturn(Optional.empty());
        when(estoque.consultarSaldos(anyLong(), isNull())).thenReturn(List.of());
        when(equipamentos.listarAtivasDaObra(anyLong())).thenReturn(List.of());
    }

    private static ObraDto obra(Long id, String nome) {
        return new ObraDto(id, nome, null, "RESIDENCIAL", "Rua A", HOJE, HOJE.plusYears(1), "EM_ANDAMENTO",
                null, 1L, "Eng", 1L);
    }

    private static OrcamentoDto orcamentoEstourado() {
        var item = new ItemOrcadoDto(10L, "01.01", "Fundação", "m³", BigDecimal.TEN, new BigDecimal("100.00"),
                new BigDecimal("1000.00"), new BigDecimal("1200.00"), new BigDecimal("200.00"),
                new BigDecimal("20.00"), new BigDecimal("120.00"), true, SaudeFinanceira.CRITICA, 1);
        var indicadores = new IndicadorSaudeFinanceiraDto(new BigDecimal("1000.00"), new BigDecimal("1200.00"),
                new BigDecimal("200.00"), new BigDecimal("20.00"), new BigDecimal("120.00"), 1,
                SaudeFinanceira.CRITICA, true);
        return new OrcamentoDto(5L, OBRA_ESTOURADA, StatusOrcamento.CRITICA, HOJE, HOJE, new BigDecimal("90"),
                indicadores, List.of(item), List.of());
    }

    private static SaldoDto saldoEsgotado() {
        return new SaldoDto(7L, 3L, "Cimento", "sc", 4L, BigDecimal.ZERO, BigDecimal.TEN, SituacaoSaldo.ESGOTADO,
                BigDecimal.ONE);
    }

    @Test
    void consolidaIndicadoresDasObrasVisiveisComAlertasCriticosPrimeiro() {
        when(estoque.consultarSaldos(OBRA_SEM_PLANOS, null)).thenReturn(List.of(saldoEsgotado()));
        var devolucaoVencida = new AlocacaoEquipamentoDto(1L, 2L, "BET-01", OBRA_SEM_PLANOS, 1L, HOJE.minusDays(9),
                HOJE.minusDays(1), null, null, null, true, true);
        when(equipamentos.listarAtivasDaObra(OBRA_SEM_PLANOS)).thenReturn(List.of(devolucaoVencida));

        DashboardDto dashboard = service.consolidar();

        assertEquals(2, dashboard.resumo().totalObras());
        assertEquals(new BigDecimal("1000.00"), dashboard.resumo().totalOrcado());
        assertEquals(new BigDecimal("120.00"), dashboard.resumo().percentualExecutado());
        assertEquals(2, dashboard.resumo().alertasCriticos());
        assertEquals(1, dashboard.resumo().alertasAtencao());
        assertEquals(NivelAlerta.CRITICO, dashboard.alertas().get(0).nivel());
        assertEquals(TipoAlerta.DEVOLUCAO_ATRASADA, dashboard.alertas().get(2).tipo());
        assertEquals(SituacaoGeral.CRITICA, dashboard.obras().get(0).situacao());
    }

    @Test
    void deixaIndicadoresNulosQuandoObraNaoTemOrcamentoNemCronograma() {
        DashboardDto dashboard = service.consolidar();

        ObraIndicadoresDto semPlanos = dashboard.obras().get(1);
        assertNull(semPlanos.totalOrcado());
        assertNull(semPlanos.avancoFisico());
        assertEquals(SituacaoGeral.NORMAL, semPlanos.situacao());
    }

    @Test
    void ignoraOrcamentoCancelado() {
        var cancelado = orcamentoEstourado();
        var orcamentoCancelado = new OrcamentoDto(cancelado.id(), cancelado.obraId(), StatusOrcamento.CANCELADO,
                HOJE, HOJE, cancelado.percentualLimiteAlerta(), cancelado.indicadores(), cancelado.itens(),
                List.of());
        when(orcamentos.buscarPorObraOpcional(OBRA_ESTOURADA)).thenReturn(Optional.of(orcamentoCancelado));

        DashboardDto dashboard = service.consolidar();

        assertEquals(0, dashboard.alertas().size());
        assertNull(dashboard.obras().get(0).totalOrcado());
    }

    @Test
    void detalhaAlertaDeOrcamentoComOsItensForaDoPlano() {
        AlertaDetalheDto detalhe = service.detalharAlerta(OBRA_ESTOURADA, TipoAlerta.ORCAMENTO_ESTOURADO);

        assertEquals("Residencial", detalhe.alerta().obraNome());
        assertEquals(new BigDecimal("1200.00"), detalhe.obra().totalRealizado());
        assertEquals("01.01 — Fundação", detalhe.itens().get(0).titulo());
        assertEquals(TipoValor.MOEDA, detalhe.itens().get(0).valores().get(0).tipo());
        assertEquals("120.00", detalhe.itens().get(0).valores().get(2).valor());
    }

    @Test
    void detalhaAlertaDeMaterialComSaldoEMinimo() {
        when(estoque.consultarSaldos(OBRA_SEM_PLANOS, null)).thenReturn(List.of(saldoEsgotado()));

        AlertaDetalheDto detalhe = service.detalharAlerta(OBRA_SEM_PLANOS, TipoAlerta.MATERIAL_ESGOTADO);

        assertEquals("Cimento", detalhe.itens().get(0).titulo());
        assertEquals("sc", detalhe.itens().get(0).valores().get(1).unidade());
    }

    @Test
    void lancaExcecaoQuandoObraNaoEstaEntreAsVisiveis() {
        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.detalharAlerta(99L, TipoAlerta.ORCAMENTO_ESTOURADO));
    }

    @Test
    void lancaExcecaoQuandoAlertaNaoEstaMaisVigente() {
        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.detalharAlerta(OBRA_SEM_PLANOS, TipoAlerta.OBRA_PARALISADA));
    }

    @Test
    void naoConsultaFasesQuandoAlertaNaoEhDePrazo() {
        service.detalharAlerta(OBRA_ESTOURADA, TipoAlerta.ORCAMENTO_ESTOURADO);

        verify(cronogramas, never()).listarFasesAtrasadas(anyLong(), any());
    }
}
