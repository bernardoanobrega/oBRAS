package br.com.obras.diario.domain;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Monta o detalhe JSON dos registros de auditoria do diário (ADR-25): a lista dos campos
 * que a operação mudou, por exemplo {@code {"campos":["clima","equipePresente"]}}.
 * Os nomes são fixos no código, então não há texto do usuário a escapar.
 */
final class DetalheAuditoria {
    private DetalheAuditoria() {}

    static String campos(List<String> alterados) {
        return alterados.stream()
            .map(campo -> "\"" + campo + "\"")
            .collect(Collectors.joining(",", "{\"campos\":[", "]}"));
    }
}
