# Casos de uso do Detalhe de Obra

**Lote:** L05 · **ADR:** ADR-03, ADR-13
**Fontes:** `PLANO.md` Apêndice A e [`matriz-detalhe-obra.md`](./matriz-detalhe-obra.md). Escopo: UC04, UC05, UC21 e UC22 (criado no L05 para RF-73).

## UC04 — Cadastrar e configurar obras

**Ator:** Gestor da Obra, Administrador.
**Pré-condição:** usuário autenticado com `DETALHES_OBRA:CRIAR` (global) para criar, ou `EDITAR` na obra para alterar; responsável informado é usuário ativo (ADR-05).
**Fluxo principal:**
1. Usuário informa dados da obra e responsável técnico opcional.
2. Sistema cria a obra `PLANEJADA`, auditável por composição (ADR-04).
3. Usuário abre obra existente, altera parâmetros operacionais e salva.
4. Sistema registra auditoria da alteração.

**Alternativos:**
- Permissão negada: sem `CRIAR` global ou sem `EDITAR` na obra → 403; obra sem acesso não aparece na lista.
- Responsável inativo → 422; ausência é aceita (ADR-05) e ART fica como texto na obra (ADR-20).

**Pós-condição:** obra persistida/atualizada, com auditoria registrada.
**RFs:** RF-14, RF-15. **ADRs:** ADR-04, ADR-05, ADR-11, ADR-20.

## UC05 — Gerenciar equipe e responsável técnico

**Ator:** Gestor da Obra, Administrador.
**Pré-condição:** obra ativa; permissão `CRIAR` ou `EDITAR` na obra; usuários candidatos ativos.
**Fluxo principal:**
1. Usuário abre a equipe da obra.
2. Sistema lista alocações com cargos e nome dos usuários (ADR-17).
3. Usuário aloca membro com cargos, altera cargos ou encerra alocação.
4. Usuário define ou altera o responsável técnico ativo; a ART é texto na obra (ADR-20).

**Alternativos:**
- Permissão negada → 403; sem vínculo com a obra, a equipe não é exibida (ADR-12).
- Usuário inativo ou alocação ativa duplicada → 422; obra concluída/cancelada encerra alocações em cascata.

**Pós-condição:** equipe e responsável atualizados; `AlocacaoObra` não é auditável (decisão 2026-11-28).
**RFs:** RF-16, RF-17, RF-18, RF-19. **ADRs:** ADR-05, ADR-12, ADR-20.

## UC21 — Registrar diário e ocorrências

**Ator:** Mestre de Obras.
**Pré-condição:** obra ativa, alocação ativa e permissão de escrita na obra; diário do dia pode não existir.
**Fluxo principal:**
1. Usuário abre o diário do dia e informa o clima (um por dia, ADR-01).
2. Usuário registra ocorrência e anexa fotos à ocorrência (ADR-02).
3. Usuário registra paralisação na ocorrência, com categoria herdada.
4. Sistema mantém o histórico cronológico com exclusão lógica auditada.

**Alternativos:**
- Permissão negada → 403.
- Sem diário: ocorrência rápida exige clima e cria o diário do dia; em corrida, vincula ao diário já criado (ADR-19).
- Categoria ausente na ocorrência rápida vira `OUTRO` (ADR-14); `dataHora` fora do dia → 422 (ADR-18).
- Paralisação não muda o status da obra (ADR-08).

**Pós-condição:** diário, ocorrência, fotos e paralisação persistidos com auditoria; status da obra inalterado.
**RFs:** RF-64, RF-65, RF-66, RF-67, RF-68. **ADRs:** ADR-01, ADR-02, ADR-06, ADR-08, ADR-14, ADR-15, ADR-17, ADR-18, ADR-19.

## UC22 — Visualizar Painel da Obra

**Ator:** qualquer usuário com `DETALHES_OBRA:VISUALIZAR` na obra.
**Pré-condição:** obra ativa e permissão de visualização na obra (RNF-03, ADR-12).
**Fluxo principal:**
1. Usuário abre a obra e solicita o painel.
2. Sistema agrega dados dos módulos por services públicos ou ports (ADR-13).
3. Painel exibe os KPIs da obra com a fonte de cada indicador.

**Alternativos:**
- Permissão negada → 403; obra sem acesso não aparece na lista.
- Sem diário: KPIs do diário aparecem sem dados; a leitura não cria diário.
- KPI sem fonte real: exibido com `fonte: SIMULADO`, não tratado como dado real.

**Pós-condição:** painel exibido; nenhum dado é criado ou alterado.
**RFs:** RF-73, RNF-03. **ADRs:** ADR-12, ADR-13.
