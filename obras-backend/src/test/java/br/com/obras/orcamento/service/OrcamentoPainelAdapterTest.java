package br.com.obras.orcamento.service;

import br.com.obras.orcamento.domain.SaudeFinanceira;
import br.com.obras.orcamento.domain.StatusOrcamento;
import br.com.obras.orcamento.dto.IndicadorSaudeFinanceiraDto;
import br.com.obras.orcamento.dto.OrcamentoDto;
import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import br.com.obras.shared.port.OrcamentoPainelPort.Resumo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrcamentoPainelAdapterTest {
    private static final long OBRA_ID = 7L;
    private static final LocalDate HOJE = LocalDate.of(2026, 11, 26);

    @Mock private OrcamentoService orcamentos;

    private OrcamentoPainelAdapter adapter;

    @BeforeEach
    void setup() {
        adapter = new OrcamentoPainelAdapter(orcamentos);
    }

    @Test
    void resumoDaObraRetornaIndicadoresReais() {
        OrcamentoDto dto = new OrcamentoDto(1L, OBRA_ID, StatusOrcamento.SAUDAVEL, HOJE, HOJE,
            bd("41.60"),
            new IndicadorSaudeFinanceiraDto(bd("12500000.00"), bd("5200000.00"), bd("0.00"),
                bd("0.00"), bd("41.60"), 0, SaudeFinanceira.SAUDAVEL, false),
            List.of(), List.of());
        when(orcamentos.buscarPorObra(OBRA_ID)).thenReturn(dto);

        Resumo resumo = adapter.resumoDaObra(OBRA_ID).orElseThrow();

        assertAll(
            () -> assertTrue(bd("12500000.00").compareTo(resumo.orcamentoTotal()) == 0),
            () -> assertTrue(bd("5200000.00").compareTo(resumo.executado()) == 0),
            () -> assertTrue(bd("41.60").compareTo(resumo.limiteAlerta()) == 0)
        );
    }

    @Test
    void resumoDaObraSemOrcamentoRetornaVazio() {
        when(orcamentos.buscarPorObra(OBRA_ID))
            .thenThrow(new RecursoNaoEncontradoException("Orçamento da obra", OBRA_ID));

        Optional<Resumo> resumo = adapter.resumoDaObra(OBRA_ID);

        assertTrue(resumo.isEmpty());
    }

    private static BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }
}
