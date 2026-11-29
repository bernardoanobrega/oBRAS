# L44 — Frontend: integrar shell, router, http e permissão

**Fase:** 4 · **Commit:** `feat(painel): integrar detalhe ao app`  
**Status:** Concluído  
**Depende de:** L43 · **RF/UC:** RF-70, RF-73; UC04, UC05, UC21 · **ADR:** ADR-09  
**Contexto completo da próxima sessão:** [`CONTEXTO-PROXIMA-SESSAO.md`](CONTEXTO-PROXIMA-SESSAO.md)

## 1. Objetivo

Integrar `DetalheObraPage` ao `AppShell`, router e `usePermissao`, deixando a tela visível em `/obras/:obraId/resumo`.

**Decisão da fatia:** L44 será executado junto com L43 como fatia visual. Nesta fatia, L44 cobre **shell/router/permissão**; `http.js` e 401 ficam para L45, quando existir endpoint de painel. Não criar chamada fake.

## 2. Escopo

**Inclui:** rota de detalhe existente, uso de `AppShell`/`ObraLayout`, `usePermissao(obraId)`, remoção de navegação própria do mock, ações condicionadas por permissão, cortes visuais de L46 antecipados.  
**Não inclui:** dados reais (L45), endpoint de painel, `http` real, 401/403 de API, ações persistidas (L47).

## 3. Contrato UI

- Rota: `/obras/:obraId/resumo` (path existente).
- `router.jsx` importa `DetalheObraPage` e renderiza em `resumo`.
- `IndexObra` continua redirecionando para `resumo`.
- Nenhum sidebar/topbar próprio.
- Página dentro de `AppShell` + `ObraLayout`.
- Ações condicionadas por `usePermissao(obraId)`:
  - `Editar Parâmetros` exige `DETALHES_OBRA:EDITAR`.
  - `Nova Ocorrência` exige `DETALHES_OBRA:CRIAR`.
  - Sem permissão: ocultar, não apenas desabilitar.
- 401/403 de API ficam para L45; a rota já tem guard `DETALHES_OBRA:VISUALIZAR`.
- Tabs do `ObraLayout` continuam funcionando.
- Manter rótulo `Resumo` nesta fatia (menor mudança); título interno `Detalhe de Obra`.

## 4. Testes primeiro (RED)

- `rotaDetalheRenderizaDentroDoAppShell`.
- `naoRenderizaSidebarPropria`.
- `usaUsePermissaoComObraId`.
- `acaoSemPermissaoNaoAparece`.
- `acaoComPermissaoAparece`.
- `tabsDoObraLayoutFuncionam`.

**Sem dependências novas inicialmente:** usar `react-dom/server` + `MemoryRouter`/`Routes`; mockar `usePermissao`. `401DisparaEventoDeSessao` fica para L45, quando houver chamada real.

## 5. Implementação

1. Importar `DetalheObraPage` no `router.jsx` e trocar `ResumoObraPage` na rota `resumo`.
2. Garantir que a página não renderiza `Sidebar`/`Topbar`/`MENU`.
3. Usar `usePermissao(obraId)` na página e passar `pode` aos componentes.
4. Ocultar ações sem permissão.
5. Manter mock; não chamar `http`.
6. Rodar testes e build.

### Arquivos alvo

- `src/app/router.jsx`: trocar import/render da rota `resumo`.
- `src/features/obras/pages/DetalheObraPage.jsx`: usar `useParams` + `usePermissao`.
- `src/features/obras/pages/ResumoObraPage.jsx`: remover ou reexportar temporariamente.
- `src/app/nav.js`: não obrigatório; só alterar rótulo se o time decidir.
- `src/features/obras/pages/ObraLayout.jsx`: não alterar, salvo duplicação visual real.

## 6. Invariantes

| Regra | Camada | Teste |
|---|---|---|
| Segurança no backend | UI | 403 quando houver API (L45) |
| Sem layout duplicado | UI | revisão/teste |
| Rota protegida | router | teste |
| Permissão por obra | UI | teste com `usePermissao` mockado |
| 401 trata sessão | http | adiado para L45 |

## 7. Segurança

Não confiar em permissão do frontend; ações continuam protegidas no backend.

## 8. Migração e rollback

Sem migration. Rollback: remover rota e restaurar navegação mock.

## 9. Critérios de aceite

- [x] `/obras/:obraId/resumo` renderiza `DetalheObraPage` dentro do `AppShell`.
- [x] Sem layout duplicado (`Sidebar`/`Topbar`/`MENU` próprios removidos).
- [x] Permissões por obra aplicadas; ações sem permissão ocultas.
- [x] `IndexObra` continua redirecionando para `resumo`.
- [x] Tabs do `ObraLayout` continuam funcionando.
- [x] Nenhuma chamada de API real nesta fatia. *(valia para esta etapa; o L45 trocou o mock pela API de propósito)*
- [x] Build/test verdes.

## 10. Verificação e evidência

```bash
cd /home/costa/Estudos/ENG-SOFT/oBRAS/obras-frontend
npm test
npm run build
```

Evidência: testes de rota/permissão, build e rota aberta em dev.  
Contexto completo e decisões abertas: [`CONTEXTO-PROXIMA-SESSAO.md`](CONTEXTO-PROXIMA-SESSAO.md).

## 11. Auditoria (2026-11-28, Cauã)

Lote implementado pelo Thierry e auditado pelo dono. Restrições de etapa (mock, sem `http`) foram substituídas de propósito pelo L45.

**Conferido:** `router.jsx` aponta `resumo` para `DetalheObraPage`, protegida por `DETALHES_OBRA:VISUALIZAR`; `IndexObra` redireciona para `resumo`; página dentro de `AppShell` + `ObraLayout`, sem menu próprio; abas filtradas por permissão da obra; ações por `<Can obraId>` no `ObraAcoesMenu` (L47). Os 6 testes do contrato existem com os nomes do lote.

**Decisões:**
- **D1 — sem "plano B" no `ObraHeader`:** quando a página não passava ações, ele desenhava "Editar Parâmetros"/"Nova Ocorrência" sem `onClick` (código morto, a página sempre passa o `ObraAcoesMenu`). Removido junto com a prop `pode`; teste `ObraHeader renderiza dados e só as ações recebidas`.
- **D2 — um `h1` por página:** o resumo tinha três `h1` (título do `AppShell`, "Obra #1" do `ObraLayout` e o invisível da página). `ObraLayout` e o título invisível do detalhe viraram `h2`; teste `umTituloPrincipalPorPagina`. **Pendente fora do L44:** `DiarioPage` (L37) e `ObrasPage` (L17) ainda têm `h1` próprio além do `AppShell`.
- **Decisão do Cauã na revisão manual — "Nova Ocorrência" do painel:** deixou de ser link para a aba Diário; agora abre a ocorrência rápida (L33) no próprio painel e recarrega o painel ao salvar (`ObraAcoesMenu` do L47 + `DetalheObraPage`). Teste `novaOcorrenciaAbreFormularioNoPainel` (L50).

**Observações:** o título das abas mostra "Obra #1" e não o nome da obra (exigiria buscar a obra no `ObraLayout`; melhoria futura). `401DisparaEventoDeSessao` foi adiado pelo lote para o L45.

**Evidência:** `npm test` 286/286 e `npm run build` verde, em 2026-11-28.
