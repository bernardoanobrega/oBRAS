package br.com.obras.dashboard.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SituacaoObraTest {
    private static final BigDecimal ORCADO = new BigDecimal("1000.00");

    private static SituacaoObra obra(String status, String saude, Integer desvioDias, Integer fasesAtrasadas,
                                     int esgotados, int abaixoMinimo, int devolucoesAtrasadas) {
        return new SituacaoObra(1L, "Residencial", status, ORCADO, BigDecimal.ZERO, BigDecimal.ZERO, saude,
                null, null, desvioDias, fasesAtrasadas, esgotados, abaixoMinimo, devolucoesAtrasadas);
    }

    private static List<TipoAlerta> tipos(SituacaoObra obra) {
        return obra.avaliarAlertas().stream().map(Alerta::tipo).toList();
    }

    @Test
    void naoGeraAlertaQuandoObraEstaEmDia() {
        SituacaoObra obra = obra("EM_ANDAMENTO", "SAUDAVEL", 0, 0, 0, 0, 0);

        assertTrue(obra.avaliarAlertas().isEmpty());
        assertEquals(SituacaoGeral.NORMAL, obra.classificar());
    }

    @Test
    void geraAlertaCriticoQuandoRealizadoPassaDoOrcado() {
        SituacaoObra obra = obra("EM_ANDAMENTO", "CRITICA", null, null, 0, 0, 0);

        assertEquals(List.of(TipoAlerta.ORCAMENTO_ESTOURADO), tipos(obra));
        assertEquals(SituacaoGeral.CRITICA, obra.classificar());
    }

    @Test
    void geraAlertaDeAtencaoQuandoOrcamentoAtingeLimite() {
        SituacaoObra obra = obra("EM_ANDAMENTO", "ATENCAO", null, null, 0, 0, 0);

        assertEquals(List.of(TipoAlerta.ORCAMENTO_EM_ATENCAO), tipos(obra));
        assertEquals(SituacaoGeral.ATENCAO, obra.classificar());
    }

    @Test
    void geraPrazoEmAtrasoQuandoDesvioPassaDaTolerancia() {
        SituacaoObra obra = obra("EM_ANDAMENTO", null, SituacaoObra.TOLERANCIA_ATRASO_DIAS + 1, 2, 0, 0, 0);

        assertEquals(List.of(TipoAlerta.PRAZO_EM_ATRASO), tipos(obra));
    }

    @Test
    void geraFasesAtrasadasQuandoDesvioEstaDentroDaTolerancia() {
        SituacaoObra obra = obra("EM_ANDAMENTO", null, SituacaoObra.TOLERANCIA_ATRASO_DIAS, 1, 0, 0, 0);

        assertEquals(List.of(TipoAlerta.FASES_ATRASADAS), tipos(obra));
    }

    @Test
    void geraAlertasDeEstoqueEquipamentoEParalisacao() {
        SituacaoObra obra = obra("PARALISADA", null, null, null, 1, 2, 1);

        assertEquals(List.of(TipoAlerta.MATERIAL_ESGOTADO, TipoAlerta.MATERIAL_ABAIXO_MINIMO,
                TipoAlerta.DEVOLUCAO_ATRASADA, TipoAlerta.OBRA_PARALISADA), tipos(obra));
        assertEquals(SituacaoGeral.CRITICA, obra.classificar());
    }

    @Test
    void naoGeraAlertaQuandoObraEstaEncerrada() {
        SituacaoObra concluida = obra("CONCLUIDA", "CRITICA", 30, 3, 1, 1, 1);
        SituacaoObra cancelada = obra("CANCELADA", "CRITICA", 30, 3, 1, 1, 1);

        assertTrue(concluida.avaliarAlertas().isEmpty());
        assertTrue(cancelada.avaliarAlertas().isEmpty());
    }

    @Test
    void naoGeraAlertaDeOrcamentoNemPrazoQuandoObraNaoTemEssesPlanos() {
        SituacaoObra obra = new SituacaoObra(1L, "Sem planos", "PLANEJADA", null, null, null, null, null, null,
                null, null, 0, 0, 0);

        assertTrue(obra.avaliarAlertas().isEmpty());
    }
}
