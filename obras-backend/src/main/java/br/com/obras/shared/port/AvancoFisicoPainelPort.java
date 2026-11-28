package br.com.obras.shared.port;

import java.math.BigDecimal;
import java.util.Optional;

public interface AvancoFisicoPainelPort {
    Optional<Resumo> resumoDaObra(Long obraId);

    record Resumo(BigDecimal avancoRealizado, BigDecimal avancoPrevisto, BigDecimal spi) {}
}
