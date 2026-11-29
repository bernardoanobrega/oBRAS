# ADR-21 — Entre módulos, entidades se referenciam só por id

**Status:** Proposto · **Data:** 2026-11-28 · **Autor:** Cauã · **Aprovação:** Thierry [ ] Cauã [x]
**Substitui:** —

## Contexto
Entidades JPA de um módulo apontavam para entidades de outro módulo:
- `obra.AlocacaoObra` → `usuario.Usuario` (`@ManyToOne`) e `usuario.Cargo` (`@ManyToMany`);
- `diario.RegistroDiario` → `obra.Obra` (`@ManyToOne`) e `obra.AlocacaoObra` (equipe presente, `@ManyToMany`);
- `diario.Ocorrencia` → `obra.AlocacaoObra` (autor, `@ManyToOne`).

Isso amarra os modelos: uma mudança na entidade de um módulo quebra os outros, os ports em `shared` precisam expor entidades (ADR-22) e os pacotes `obra` e `diario` formavam um ciclo.
Uma primeira proposta permitia relações JPA "dentro do mesmo dono". O critério foi rejeitado: donos de código mudam com a manutenção, e uma regra de arquitetura precisa ser objetiva e verificável pelo código.

## Decisão
- **A fronteira é o pacote raiz do módulo** (`br.com.obras.<modulo>`). Dentro do mesmo pacote raiz, relações JPA são livres (ex.: `Ocorrencia → RegistroDiario`).
- **Entre pacotes raiz diferentes, a entidade guarda só o id** (`Long`), mapeado na mesma coluna. Coleções de ids usam `@ElementCollection` sobre a mesma tabela de junção.
- Dados de outro módulo (nomes, cargos, alocações) são obtidos **em lote** por ports em `shared` que devolvem records (ADR-22), nunca uma consulta por item.
- **A integridade continua no banco**: as FKs, `ON DELETE` e os triggers da V5_1 (ADR-15) não mudam.
- **Exceção:** `auditoria.Auditavel`, composto por todas as entidades (`@MapsId`), é *shared kernel* (ADR-22).

Aplicação nesta mudança (sem migration):
| Entidade | Antes | Depois |
|---|---|---|
| `AlocacaoObra` | `Usuario usuario`, `Set<Cargo> cargos` | `Long usuarioId`, `Set<Long> cargoIds` |
| `RegistroDiario` | `Obra obra`, `Set<AlocacaoObra> equipePresente` | `Long obraId`, `Set<Long> equipePresenteIds` |
| `Ocorrencia` | `AlocacaoObra alocacaoObra` | `Long alocacaoObraId` |

## Alternativas consideradas
- **Fronteira por dono ou por "contexto de negócio" listado no ADR:** depende de pessoas ou de uma lista a manter; rejeitada pelo Cauã.
- **Manter as relações JPA:** mais simples e um `join fetch` traz tudo, mas mantém o acoplamento e o ciclo.

## Consequências (migrations / API / UI / lotes afetados)
- **Migrations:** nenhuma. As colunas e tabelas de junção são as mesmas.
- **API / UI:** nenhuma mudança no JSON; os testes de contrato exato (painel, equipe) protegem isso.
- **Desempenho:** o `join fetch` do usuário vira uma busca em lote por ids (uma consulta a mais por tela, sem N+1).
- **Código:** `diario` deixa de importar `obra`; usa o `ObraEquipePort` (ADR-22). Consultas JPQL passam a usar `d.obraId`, `a.usuarioId`.
- **Lotes afetados:** L18–L24 (equipe, Thierry), L28–L35 (diário). Confirmações do L28 (igualdade de `AlocacaoObra` para o `Set` da equipe) e do L30 (`join fetch a.usuario`) ficam superadas.
- **Verificação futura:** a regra pode virar teste com ArchUnit ("nenhuma entidade referencia entidade de outro pacote raiz").
