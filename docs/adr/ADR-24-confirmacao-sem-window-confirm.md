# ADR-24 — Confirmações pelo ConfirmDialog compartilhado, sem `window.confirm`
Status: Proposto
Data: 2026-11-30 · Autor: Cauã · Aprovação: Thierry [ ] Cauã [x]
Substitui: —

## Contexto
As ações que pedem confirmação (cancelar cronograma, cancelar ou remover fase, cancelar orçamento, concluir ou cancelar obra, encerrar alocação, desativar usuário etc.) usavam o `window.confirm` do navegador. Em 30/11 havia 12 usos em 9 arquivos. Esse diálogo:
- não segue a identidade do oBRAS: mostra "localhost:5173 diz" e ignora o tema escuro, o alto contraste e o A+/A-;
- tem sempre os botões "OK" e "Cancelar". Em "Cancelar a fase?" ou "Cancelar este orçamento?", o botão **Cancelar** significa "não cancelar", um convite ao erro em ação irreversível;
- não diferencia ação destrutiva de ação comum;
- não aparece nos testes de tela, e o E2E precisava de `page.on('dialog')`.

## Decisão
- Toda confirmação passa pelo **`ConfirmDialog`** (`shared/components/ui/ConfirmDialog.jsx`), aberto pelo hook **`useConfirmar()`** (`shared/components/feedback/Confirmacao.jsx`). O `ConfirmacaoProvider` fica uma vez só, em `src/app/App.jsx`.
- `confirmar({ titulo, mensagem, textoConfirmar, perigo })` devolve uma `Promise<boolean>`: `true` se confirmou; `false` se voltou, apertou Esc ou clicou fora.
- O botão de confirmar leva **o verbo da ação** ("Cancelar fase", "Encerrar alocação"). O de desistir é **"Voltar"**. Não existe botão "OK" nem "Cancelar" com sentido de "desistir".
- Ação irreversível ou destrutiva usa `perigo: true` (botão vermelho, variante `perigo` do `Button`).
- **Não usar `window.confirm`** (nem `alert`/`prompt`) em código novo.

## Alternativas consideradas
- **Cada tela com seu próprio modal e `useState`**: rejeitada; repete o mesmo código em 9 arquivos e cada tela acabaria com um texto e um visual diferentes.
- **Biblioteca de diálogos (ex.: SweetAlert)**: rejeitada; mais uma dependência e um visual que não segue os tokens do tema, quando o `Modal` do projeto já tem foco preso, Esc e layout mobile.
- **Manter o `window.confirm`**: rejeitada pelos problemas do contexto.

## Consequências (migrations / API / UI / lotes afetados)
- **Migrations / API:** nenhuma.
- **UI:** etapa A (branch `painel-obra`) migra o módulo Detalhe de Obra (`ObraAcoesMenu`, `EquipeObraPage`) e acrescenta as confirmações de exclusão do diário. A etapa B (branch `ajustes-finais`, 2026-11-30) migra os demais: cronograma (`PainelCronograma`: cancelar cronograma, cancelar e remover fase; `MedicoesCronograma`: aprovar medição), orçamento (`PainelOrcamento`: remover item e cancelar orçamento; `CustosItemModal`: remover lançamento), compras (`ComprasPage`: cancelar pedido; `FornecedoresPage`: desativar fornecedor), equipamentos (`EquipamentosPage`: desativar) e usuários (`UsuariosPage`: desativar). Depois da etapa B não resta `window.confirm` no front. "Aprovar medição" não é perigosa (botão verde); as demais são.
- **Testes:** funções que confirmam recebem `confirmar` assíncrono por parâmetro. O E2E clica no botão do diálogo, em vez de `page.on('dialog')`.
