# L01 — Premissas e ADRs fechados

**Fase:** 0 · **Commit:** `docs(plano): fechar premissas e adrs`  
**Status:** Concluído  
**Depende de:** nada · **RF/UC:** todos · **ADR:** ADR-01 a ADR-20

**Fonte canônica:** [`docs/plano/L01-premissas-adrs.md`](../L01-premissas-adrs.md)

## 1. Objetivo

Transformar a seção 11 do `PLANO.md` em decisões explícitas, com dono, impacto e status. Nenhum código neste lote.

## 2. Escopo

**Inclui:** premissas adotadas, pendências que não bloqueiam Fases 1–4, status de cada ADR, critério para reabrir decisão.  
**Não inclui:** implementação, migration, API, UI, diagramas (L03/L04) e documento de UCs (L05).

## 3. Contrato do artefato

- Tabela `ADR | Status | Motivo`.
- Tabela `premissa | risco | validação`.
- Lista de pendências com fase de resolução.
- Marcar ADR-01 a ADR-20 como `Aceito`, com notas de fechamento para ADR-03/04/06.

## 4. Testes primeiro (revisão)

- [x] Toda premissa da seção 11 aparece com status.
- [x] Toda pendência tem fase ou critério de fechamento.
- [x] Nenhuma decisão contradiz ADR existente.
- [x] RF-67 e clima por ocorrência têm critério formal de mudança.

## 5. Implementação

1. Extrair seção 11 para tabelas.
2. Classificar cada pendência: bloqueia ou não bloqueia Fases 1–4.
3. Registrar dono e data de revisão.
4. Atualizar `PLANO.md` apenas se houver decisão nova.

## 6. Invariantes

| Regra | Camada | Verificação |
|---|---|---|
| Decisão fechada não pode ser reaberta sem ADR | documentação | revisão |
| Pendência não bloqueante não trava Fase 1–4 | documentação | checklist |

## 7. Segurança

Não aplicável. Nenhum segredo ou dado real deve ser incluído.

## 8. Migração e rollback

Não aplicável. Alteração apenas documental.

## 9. Critérios de aceite

- [x] ADRs com status e impacto.
- [x] Premissas com risco e validação.
- [x] Pendências classificadas.
- [x] `PLANO.md` e docs alinhados.

## 10. Verificação e evidência

Revisão cruzada com `PLANO.md` §3, §10 e §11 em 2026-11-28; tabela preenchida no documento canônico.
