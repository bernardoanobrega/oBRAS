# ADR-23 — Lock otimista na edição do diário e da ocorrência

**Status:** Proposto · **Data:** 2026-11-28 · **Autor:** Cauã · **Aprovação:** Thierry [ ] Cauã [x]
**Substitui:** —

## Contexto
Nenhuma entidade usa `@Version`. Se duas pessoas abrem o mesmo diário (ou ocorrência) e salvam em sequência, a segunda gravação apaga a primeira sem aviso (*lost update*, "a última vence"). O `GlobalExceptionHandler` já traduz `ConcurrencyFailureException` em 409, mas nada a dispara.

## Decisão
- **Migration V11** (`V11__versao_otimista_diario.sql`; uma migration por decisão; a integridade do ADR-15 já está na V5_1): coluna `versao BIGINT NOT NULL DEFAULT 0` em `registro_diario` e `ocorrencia`.
- **Entidades:** `@Version private Long versao;` em `RegistroDiario` e `Ocorrencia`. O Hibernate soma 1 a cada `UPDATE` e acrescenta `WHERE versao = ?`.
- **Contrato:** `versao` sai em `DiarioDto` e `OcorrenciaDto` e **volta obrigatória no `PUT`**: `AlterarDiarioDto.versao` e o novo **`AlterarOcorrenciaDto`** (D1; a criação continua com `NovaOcorrenciaDto`, sem versão). `PUT` sem versão → 400.
- **Service:** compara a versão enviada com a atual; diferente → `OptimisticLockingFailureException` → **409** com a mensagem que o `GlobalExceptionHandler` já usa: "O registro foi alterado por outra operação. Tente novamente." (D2: a mensagem do `shared` não muda). A comparação explícita é necessária porque cada requisição carrega a entidade de novo: sem ela, o Hibernate só detectaria conflitos dentro da mesma transação.
- **Paralisação (D3):** editar só a paralisação muda outra tabela e não aumentaria a versão da ocorrência. Toda edição de ocorrência faz `EntityManager.lock(ocorrencia, PESSIMISTIC_FORCE_INCREMENT)`: aumenta a versão **na hora** (o `OPTIMISTIC_FORCE_INCREMENT` só aumentaria no commit, e a resposta sairia com a versão velha, gerando 409 falso na próxima edição) e trava a linha até o fim da transação. Um `@Lock` em consulta do repositório foi testado e **não** incrementava a entidade já carregada (`LockOtimistaIntegracaoTest.editarSoAParalisacaoTambemMudaAVersao`).
- **Front (L37/L38):** guarda a versão lida, envia no `PUT` e, no 409, avisa e recarrega.

## Alternativas consideradas
- **Juntar com a migration de integridade do ADR-15:** mistura dois assuntos (integridade entre obras; concorrência). Rejeitada pelo Cauã: uma migration por decisão. A V10 local de integridade foi descartada em 2026-11-28, porque a V5_1 do Thierry já implementa o ADR-15.
- **Lock pessimista (`SELECT ... FOR UPDATE`):** exige manter a transação aberta enquanto o usuário edita; inviável numa API stateless.
- **Aceitar "a última vence":** simples, mas perde dados silenciosamente.

## Consequências (migrations / API / UI / lotes afetados)
- **Migrations:** **V11**. Nasceu como V10 no L36, mas a `develop` já tinha a `V10__criar_equipamento_e_alocacao_equipamento.sql` (módulo de equipamentos); renomeada para V11 em 2026-11-29, antes de ir para a `develop`. A **V12** fica reservada para o cronograma (PR #20, combinado com o Lucas). Banco local que já rodou a antiga V10 do diário precisa ser recriado (ou `flyway repair` + ajuste do histórico), porque a V10 passa a ser a de equipamentos.
- **API:** `versao` nos DTOs de saída e obrigatória no `PUT` (mudança de contrato; o front precisa acompanhar).
- **Testes:** `LockOtimistaIntegracaoTest` (banco real: duas edições a partir da mesma leitura, versão devolvida = versão do banco, só paralisação muda a versão, V11 dá 0 às linhas existentes), `DiarioServiceTest` (versão velha não grava) e `DiarioControllerTest` (409 em `ApiError`; `PUT` sem versão → 400).
- **Lotes afetados:** L36 (implementação no backend), L37/L38 (front).
