# ADR-22 — Ports em `shared` falam em records, não em entidades

**Status:** Proposto · **Data:** 2026-11-28 · **Autor:** Cauã · **Aprovação:** Thierry [ ] Cauã [x]
**Substitui:** —

## Contexto
`shared` deveria ser a base que todos os módulos usam sem depender de nenhum. Mas `UsuarioConsultaPort` devolvia `usuario.Usuario`, `CargoConsultaPort` devolvia `usuario.Cargo` e `AuditavelConsultaPort` usava `auditoria.Auditavel`: o `shared` importava módulos, e qualquer mudança nessas entidades quebrava quem usa o port.
A causa principal era a relação JPA `AlocacaoObra → Usuario/Cargo`, que exigia a entidade para montar a alocação. O ADR-21 remove essa relação.

## Decisão
- Ports em `shared` recebem e devolvem **tipos simples ou records próprios de `shared`**, nunca entidades JPA.
- Records novos em `shared.port`: `UsuarioResumo(id, nome)`, `CargoResumo(id, nome)`, `AlocacaoResumo(alocacaoId, usuarioId, nome)`.
- `UsuarioConsultaPort`: sai `buscarEntidade`; `listarAtivos()` devolve `UsuarioResumo`; entra `nomes(Set<Long>)` (busca em lote).
- `CargoConsultaPort`: `buscarPorIds` e `listar` devolvem `CargoResumo`.
- Port novo **`ObraEquipePort`** (implementado pelo módulo `obra`): o `diario` confere a obra e obtém alocações (ativas e resumos com nome) sem importar `obra`.
- **Exceção registrada — *shared kernel*:** `auditoria.Auditavel` / `AuditavelConsultaPort` continuam como estão. Toda entidade do sistema compõe um `Auditavel` (`@MapsId`); trocá-lo mexeria em todos os módulos sem ganho real de desacoplamento.

## Alternativas consideradas
- **Manter entidades nos ports:** menos código de conversão, mas o `shared` depende de módulos.
- **Mover `Auditavel` para `shared`:** tiraria a última dependência, mas move uma entidade com tabela própria e mexe em todas as entidades; rejeitada pelo custo.

## Consequências (migrations / API / UI / lotes afetados)
- **Migrations / API / UI:** nenhuma.
- **Código:** `usuario.UsuarioService` e `usuario.CargoConsultaService` (módulo Usuários) só convertem entidade em record; a regra deles não muda.
- **Lotes afetados:** L18–L24 (equipe), L28–L35 (diário), ADR-13 (painel via ports).
