# ADR-26 — Tempo atual sempre pelo `Clock` injetado

**Status:** Proposto · **Data:** 2026-11-30 · **Autor:** Cauã · **Aprovação:** Thierry [ ] Cauã [x]
**Substitui:** —

## Contexto
O projeto tem um `Clock` fixo em `America/Sao_Paulo` (`ObrasApplication`), mas só o `PainelObraService` o usava. `ObraService`, `AlocacaoObraService`, `Ocorrencia`, `RegistroFotografico` e `RegistroAuditoria` chamavam `LocalDate.now()` / `LocalDateTime.now()`, que usam o fuso **da máquina**.

Isso é um bug, não só estilo: num servidor ou container em UTC, a partir das 21h no horário de Brasília o "agora" já é o dia seguinte. Uma ocorrência rápida sem horário é então recusada ("A ocorrência deve ser do mesmo dia do diário", ADR-18), e as alocações encerradas ao concluir a obra ganham a data de amanhã. Além disso, testes com `now()` não conseguem fixar o dia.

## Decisão
- **Services do módulo injetam o `Clock`** e pegam o "agora" por `LocalDate.now(clock)` / `LocalDateTime.now(clock)`: `ObraService`, `AlocacaoObraService`, `DiarioService`, `OcorrenciaService`, `FotoService` e `AuditoriaService`.
- **Entidades recebem o "agora" por parâmetro**, como já recebem o `usuarioId` (mesmo padrão de `PedidoCompra.cancelar(autor, agora)` em compras): `Obra.iniciar/paralisar/retomar/concluir/cancelar/definirResponsavel/atualizarParametros`, `Ocorrencia.criar/editar/excluir`, `RegistroFotografico.criar/excluir`, `RegistroDiario.editar/excluir`, `Auditavel.registrar` e `RegistroAuditoria.de`.
- **Testes usam `Clock.fixed(...)`**: a data esperada é uma constante (`HOJE`, `AGORA`), não `LocalDate.now()`.

## Alternativas consideradas
- **Fixar o fuso da JVM** (`-Duser.timezone=America/Sao_Paulo` ou `TZ` no container): corrige o fuso, mas depende de configurar cada ambiente e não resolve a testabilidade.
- **`@CreationTimestamp` do Hibernate na auditoria:** usa o relógio da JVM e só preenche no `INSERT`, então a entidade não sabe o momento antes de gravar.
- **Um objeto `Autoria(usuarioId, momento)`** no lugar de dois parâmetros: mais enxuto, mas é um conceito novo; preferimos seguir o padrão que compras já usa.

## Consequências (migrations / API / UI / lotes afetados)
- **Migrations / API / UI:** nenhuma.
- **Código:** assinaturas das entidades listadas ganham `LocalDateTime agora`; construtores dos services ganham `Clock`.
- **Outros módulos:** `AuditoriaService` (usado por equipamento) passa a carimbar o registro pelo `Clock`, sem mudar a assinatura pública.
- **Lotes afetados:** L11–L13 (obra), L18–L20 (equipe), L28–L36 (diário), L41 (painel, que já usava `Clock`).
