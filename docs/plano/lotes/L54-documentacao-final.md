# L54 — Documentação final do módulo

**Fase:** 6 · **Commit:** `docs(obra): atualizar documentacao final`
**Status:** Em revisão
**Depende de:** L53 · **RF/UC:** todos do módulo · **ADR:** ADR-01 a ADR-10

## 1. Objetivo

Fechar a documentação do módulo Detalhe de Obra com estado real, decisões, rotas, permissões e pendências.

## 2. Escopo

**Inclui:** README do backend/frontend; matriz de permissões; contratos de API; migrations; ADRs; pendências; instruções de execução e teste.
**Não inclui:** documentação de módulos externos.

## 3. Contrato do artefato

- Atualizar `obras-backend/README.md`: módulos implementados e migrations.
- Atualizar `obras-frontend/README.md`: rotas e features.
- Publicar matriz de permissões.
- Publicar contratos de API do módulo.
- Listar pendências reais sem prometer Fase 5.
- Atualizar `PLANO.md` com o que foi entregue.

## 4. Testes primeiro (revisão)

- [x] README não diz que `obra` é só adapter.
- [x] Migrations listadas corretamente.
- [x] Rotas documentadas.
- [x] Permissões documentadas.
- [x] Pendências sem módulos externos.
- [x] Comandos de teste corretos.

## 5. Implementação

1. Atualizar READMEs.
2. Publicar docs de API/permissões.
3. Revisar links internos.
4. Conferir comandos.

## 6. Invariantes

| Regra | Camada | Teste |
|---|---|---|
| Documentação reflete código | docs | revisão |
| Sem promessa de Fase 5 | docs | revisão |
| Comandos corretos | docs | execução |

## 7. Segurança

Não documentar segredos, tokens ou credenciais reais.

## 8. Migração e rollback

Sem migration. Rollback: reverter docs.

## 9. Critérios de aceite

- [x] READMEs atualizados.
- [x] API/permissões documentadas.
- [x] Pendências listadas.
- [x] Links e comandos válidos.

## 10. Verificação e evidência

Revisão final + execução dos comandos documentados. Evidência: links e diff.

## 11. Estado verificado

- `obras-backend/README.md`: módulos, `V3`/`V3_1`, `V4` único (diário/ocorrências/paralisiações/fotos), `V5_1` integridade, rotas de diário/foto/painel e links internos atualizados.
- `obras-frontend/README.md`: rotas e features do painel/diário, modais com `useFocusTrap`, KPI nulo, validação de upload e execução do E2E atualizados.
- `obras-backend/docs/api/contratos-detalhe-obra.md`: contratos F3/F4 publicados, incluindo `arquivo`/`legenda`, mapeamento de erros e painel nulo.
- `docs/seguranca/permissoes-detalhe-obra.md`: matriz canônica revisada nas rotas de diário/ocorrência/foto.
- `docs/plano/lotes/L52-e2e-usabilidade.md`: suíte real com 8 testes verdes, dependências instaladas com aprovação e evidência registrada; status `Em revisão`.
- `docs/plano/lotes/L53-acessibilidade.md`: testes SSR e DOM de labels/aria/foco/teclado verdes; status `Em revisão`.
- `PLANO.md` publicado na raiz a partir da versão canônica em `../PLANO.md`; `CONTEXTO-PROXIMA-SESSAO.md` segue pendente.
- Sem credenciais reais documentadas; E2E lê `E2E_LOGIN`/`E2E_SENHA` do ambiente. Sem promessa de Fase 5.
- Evidência registrada: E2E de fluxo `8 passed (23.1s)`; suíte E2E completa = 10 testes; regressão anterior `mvn -q test` exit 0, `npm test -- --run` 34 arquivos/252 testes, `npm run build` exit 0, `git diff --check` exit 0. Contagem estática recontada: 36 arquivos/271 testes unitários.
- Pendências reais: auditoria dos donos, log da suíte E2E completa, screenshots manuais em `docs/evidencias/l50/` e triagem de `npm audit` (`8 vulnerabilities: 5 moderate, 1 high, 2 critical`; `--omit=dev`: 2 moderate). Lote está `Em revisão`.
