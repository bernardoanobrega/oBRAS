# L50 — Testes de contrato e responsividade da Fase 4

**Fase:** 4 · **Commit:** `test(painel): cobrir contrato e responsividade`
**Status:** Concluído
**Depende de:** L41–L49 · **RF/UC:** RF-73; UC04, UC05, UC21 · **ADR:** ADR-09, ADR-10

## 1. Objetivo

Fechar a Fase 4 com testes de contrato entre backend e frontend, permissões e responsividade.

## 2. Escopo

**Inclui:** contrato do `/painel`; testes de UI para dados reais, nulos, permissões, mobile/tablet; smoke de rotas.
**Não inclui:** E2E completo (L52), módulos externos.

## 3. Contrato de teste

- Fixture de `/painel` com dados reais e nulos.
- Testes de componente com loading/erro/vazio.
- Testes de viewport mobile/tablet.
- Testes de rota protegida.
- Conferência de campos do DTO.

## 4. Testes primeiro (RED)

- `contratoPainelBateComFrontend`.
- `painelRenderizaDadosReais`.
- `painelRenderizaNulos`.
- `painelRespeitaPermissao`.
- `layoutMobileSemOverflow`.
- `layoutTabletSemSidebarFixa`.
- `rotasProtegidasRedirecionam`.

## 5. Implementação

1. Criar fixtures de contrato.
2. Rodar testes de componente.
3. Ajustar CSS responsivo.
4. Corrigir divergências DTO↔UI.

## 6. Invariantes

| Regra | Camada | Teste |
|---|---|---|
| Contrato único | backend/frontend | contrato |
| Permissão refletida | UI | teste |
| Sem overflow mobile | UI | teste |
| Rotas protegidas | router | teste |

## 7. Segurança

Cobrir 401/403 e redirecionamento de login.

## 8. Migração e rollback

Sem migration.

## 9. Critérios de aceite

- [x] Contrato coberto.
- [x] Responsividade coberta — `obras-frontend/e2e/l50-responsividade.spec.js` (2 testes); E2E real 10/10 com `E2E_LOGIN`/`E2E_SENHA`.
- [x] Permissões cobertas.
- [x] Gates finais verdes: backend 508 testes/0 falhas/0 errors/10 skipped (JDK21), frontend 36 arquivos/281 testes/0 falhas, `npm run build` OK.

## 10. Verificação e evidência

Comandos dos três gates: `mvn test`, `npm test -- --run`, `npm run build`. Gates finais: backend 508 testes, 0 falhas, 0 errors, 10 skipped (JDK21); frontend 36 arquivos/281 testes, 0 falhas; `npm run build` OK. E2E real: 10/10 com `E2E_LOGIN`/`E2E_SENHA`. Espec responsiva: `obras-frontend/e2e/l50-responsividade.spec.js`. Evidência responsiva: `docs/evidencias/l50/mobile-resumo.png` e `docs/evidencias/l50/tablet-resumo.png`.

**Auditoria do dono (Cauã, 2026-11-29):** lote implementado pelo Thierry e marcado `Concluído` por ele; auditado contra o contrato. Fixture de `/painel` com dados reais e nulos, estados de loading/erro/vazio, viewports e rotas protegidas cobertos; o `contratoPainelPopuladoTemChavesExatas` foi atualizado em 2026-11-29 com o campo `versao` da ocorrência (ADR-23). Os números de gate acima são de quando o lote foi fechado; em 2026-11-29: backend 530/0 falhas, front 304.
