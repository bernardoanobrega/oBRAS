package br.com.obras.shared.port;

import java.math.BigDecimal;
import java.util.Optional;

public interface OrcamentoPainelPort {
    Optional<Resumo> resumoDaObra(Long obraId);

    record Resumo(BigDecimal orcamentoTotal, BigDecimal executado, BigDecimal limiteAlerta) {}
}
