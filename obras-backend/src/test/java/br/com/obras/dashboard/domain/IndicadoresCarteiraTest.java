package br.com.obras.dashboard.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class IndicadoresCarteiraTest {

    private static SituacaoObra obra(Long id, String status, String orcado, String realizado, Double avanco) {
        return new SituacaoObra(id, "Obra " + id, status, orcado == null ? null : new BigDecimal(orcado),
                realizado == null ? null : new BigDecimal(realizado), null, null, avanco, null, null, null, 0, 0, 0);
    }

    @Test
    void somaOrcadoERealizadoSoDasObrasAtivasComOrcamento() {
        List<SituacaoObra> obras = List.of(
                obra(1L, "EM_ANDAMENTO", "1000.00", "500.00", 40.0),
                obra(2L, "PLANEJADA", "3000.00", "100.00", 10.0),
                obra(3L, "CONCLUIDA", null, null, null));

        IndicadoresCarteira carteira = IndicadoresCarteira.consolidar(obras, List.of());

        assertEquals(3, carteira.totalObras());
        assertEquals(2, carteira.obrasAtivas());
        assertEquals(new BigDecimal("4000.00"), carteira.totalOrcado());
        assertEquals(new BigDecimal("600.00"), carteira.totalRealizado());
        assertEquals(new BigDecimal("15.00"), carteira.percentualExecutado());
        assertEquals(25.0, carteira.avancoFisicoMedio());
    }

    @Test
    void ignoraObrasCanceladasEConcluidasNosTotaisENaMedia() {
        List<SituacaoObra> obras = List.of(
                obra(1L, "EM_ANDAMENTO", "1000.00", "500.00", 40.0),
                obra(2L, "CANCELADA", "9000.00", "9000.00", 5.0),
                obra(3L, "CONCLUIDA", "2000.00", "2000.00", 100.0));

        IndicadoresCarteira carteira = IndicadoresCarteira.consolidar(obras, List.of());

        assertEquals(3, carteira.totalObras());
        assertEquals(1, carteira.obrasAtivas());
        assertEquals(new BigDecimal("1000.00"), carteira.totalOrcado());
        assertEquals(new BigDecimal("50.00"), carteira.percentualExecutado());
        assertEquals(40.0, carteira.avancoFisicoMedio());
    }

    @Test
    void deixaPercentualEAvancoNulosQuandoNenhumaObraTemOrcamentoNemCronograma() {
        IndicadoresCarteira carteira = IndicadoresCarteira.consolidar(
                List.of(obra(1L, "PLANEJADA", null, null, null)), List.of());

        assertEquals(BigDecimal.ZERO, carteira.totalOrcado());
        assertNull(carteira.percentualExecutado());
        assertNull(carteira.avancoFisicoMedio());
    }

    @Test
    void separaAlertasCriticosDosDeAtencao() {
        List<Alerta> alertas = List.of(
                new Alerta(TipoAlerta.ORCAMENTO_ESTOURADO, 1L, "A", "x"),
                new Alerta(TipoAlerta.FASES_ATRASADAS, 1L, "A", "y"),
                new Alerta(TipoAlerta.OBRA_PARALISADA, 2L, "B", "z"));

        IndicadoresCarteira carteira = IndicadoresCarteira.consolidar(List.of(), alertas);

        assertEquals(1, carteira.alertasCriticos());
        assertEquals(2, carteira.alertasAtencao());
    }
}
