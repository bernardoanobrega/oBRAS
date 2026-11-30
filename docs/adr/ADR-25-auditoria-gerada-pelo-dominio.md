# ADR-25 — Auditoria gerada pela entidade e um service por agregado no diário

**Status:** Proposto · **Data:** 2026-11-30 · **Autor:** Cauã · **Aprovação:** Thierry [ ] Cauã [x]
**Substitui:** as confirmações "L28 / exclusão lógica" (2026-11-24), "L32 / contrato do service" (2026-11-25) e "L34 / controllers" (2026-11-26) do README, nos pontos de auditoria e de divisão de service/controller.

## Contexto
A análise de qualidade de 30/11 achou dois problemas no módulo:
1. **Duas formas de auditar.** Na `Obra`, a entidade gera o próprio `RegistroAuditoria`, com detalhe (status anterior e novo, responsável anterior e novo), e o service só grava. No diário, o service chamava `auditoria.registrar(auditavel, EDICAO, null)`, sem detalhe: a edição de obra dizia o que mudou, a de diário não.
2. **`DiarioService` com responsabilidades demais** (408 linhas, 10 dependências): diário, ocorrência, paralisação e foto no mesmo arquivo. Qualquer mudança em foto mexia no mesmo service do diário (viola o princípio da responsabilidade única, SRP).

## Decisão
- **Auditoria no padrão da `Obra`:** toda alteração e exclusão do diário passa por um método da entidade que devolve o `RegistroAuditoria`; o service só chama `auditoria.registrar(registro)`.
  - `RegistroDiario.editar(...)` e `Ocorrencia.editar(...)` gravam no detalhe os campos que mudaram, por exemplo `{"campos":["clima","equipePresente"]}`; na ocorrência entra também `"paralisacao"`.
  - `RegistroDiario.excluir(...)`, `Ocorrencia.excluir(...)` e `RegistroFotografico.excluir(...)` marcam o `Auditavel` e devolvem o registro `EXCLUSAO`. Sai o `excluirLogico()` do diário.
- **Um service e um controller por agregado:** `DiarioService` (diário), `OcorrenciaService` (ocorrência, paralisação e ocorrência rápida) e `FotoService` (fotos); `DiarioController`, `OcorrenciaController` e `FotoController`, todos finos. **As URLs não mudam**, então o front não muda.
  - O que um service precisa do outro é package-private (`DiarioService.obterOuCriarDoDia`, `DiarioService.obterDiario`, `OcorrenciaService.obter`): fica visível só no pacote `diario.service`.
  - A regra do lock otimista (ADR-23) virou a classe `VersaoOtimista`, usada pelo diário e pela ocorrência.
- `AuditoriaService.registrar(Auditavel, acao, detalhe)` e `excluir(Auditavel)` continuam existindo para outros módulos (equipamento usa).

## Alternativas consideradas
- **Manter o padrão do diário (service audita, sem detalhe):** menos código, mas a auditoria do diário continua sem dizer o que mudou, e o módulo fica com dois jeitos.
- **Gravar no detalhe o valor anterior e o novo de cada campo:** mais completo, mas a descrição e a equipe podem ser longas e conter texto do usuário (precisaria escapar JSON). Fica só a lista de campos, como `"parametros"` na obra.
- **Dividir só o service e manter um controller:** possível, mas o controller dependeria de três services; um controller por service segue o resto do projeto.

## Consequências (migrations / API / UI / lotes afetados)
- **Migrations / API / UI:** nenhuma. Os registros antigos continuam com detalhe `null`; só os novos ganham a lista de campos.
- **Código:** `diario.domain` (entidades e `DetalheAuditoria`), `diario.service` (três services e `VersaoOtimista`), `diario.controller` (três controllers).
- **Testes:** `DiarioServiceTest` dividido em `DiarioServiceTest`, `OcorrenciaServiceTest` e `FotoServiceTest`; os testes de integração passam a importar os três services. O `PreAuthorizeCoberturaTest` (`seguranca`) classifica `OcorrenciaController` e `FotoController` como auditados.
- **Lotes afetados:** L28, L29, L31–L36 (diário). Feito sem lote novo, na branch `refactor/qualidade-modulo-obra`.
