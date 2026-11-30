package br.com.obras.diario.service;

import org.springframework.dao.OptimisticLockingFailureException;

import java.util.Objects;

/**
 * Lock otimista (ADR-23): a versão enviada é a que o cliente leu. Se outra pessoa
 * salvou depois disso, a edição é recusada e o GlobalExceptionHandler responde 409.
 * A comparação explícita é necessária porque cada requisição carrega a entidade de
 * novo: o @Version sozinho só pegaria conflitos dentro da mesma transação.
 */
final class VersaoOtimista {
    private VersaoOtimista() {}

    static void exigirAtual(Long atual, Long enviada) {
        if (!Objects.equals(atual, enviada)) {
            throw new OptimisticLockingFailureException(
                "Versão " + enviada + " desatualizada; a atual é " + atual);
        }
    }
}
