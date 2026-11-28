# Plano de Implementação — Módulo Detalhe de Obra (oBRAS)

**Versão:** 3  
**Status:** plano executável; premissas e pendências formalizadas na L01 (`docs/plano/L01-premissas-adrs.md`); ADR-11 na seção 3  
**Fonte canônica de requisitos:** `oBRAS - Documento de Requisitos.docx` (mais atualizado)  
**Documento de casos de uso:** remapeado em `docs/requisitos/casos-uso-detalhe-obra.md`; 22 UCs canônicas, 4 UCs do módulo detalhadas  
**Base de código:** `/home/costa/Estudos/ENG-SOFT/oBRAS`

---

## 1. Objetivo

Implementar o módulo **Detalhe de Obra** cobrindo:

- dados da obra e ciclo de vida;
- equipe, cargos e responsável técnico;
- canteiros;
- diário de campo com ocorrências, paralisações, clima e fotos;
- painel geral da obra (RF-73);
- auditoria das entidades exigidas;
- permissões por obra desde a primeira fase.

Medições, revisões de projeto e avanço físico dependem de outros módulos e entram na Fase 5. Medições não têm modelo atual e começam a ser modeladas na Fase 0.

---

## 2. Estado atual do repositório

### 2.1 Backend

- `V1__usuarios_cargos_permissoes.sql`: usuários, cargos, permissões e seeds.
- `V2__obras.sql`: `obra`, `canteiro`, `alocacao_obra`, `alocacao_obra_cargo`.
  - `obra.responsavel_id` está `NOT NULL` (`V2__obras.sql:15`).
  - `alocacao_obra` já tem índice único parcial de alocação ativa (`V2__obras.sql:48`).
- `ContextoAlocacaoAdapter`: já consulta cargos da alocação ativa via JDBC.
- `AutorizacaoService`: permissões efetivas = cargos da alocação ativa + exceções individuais.
- `ArquivoStorageService`: valida PDF/PNG/JPG por assinatura real e limite de 10 MB.
- `ObraController`/`ObraService`: API de leitura de obra e equipe implementada (`d6a85c2`); ainda sem CRUD nem transições.
- `README.md` desatualizado: diz que `obra` tem “só o adapter” e que as próximas migrations são “V3 auditoria/diário, V9 documentos”; o plano usa V3 auditoria, V4 diário e V6+ documentos.

### 2.2 Frontend

- Router, guards, `usePermissao`, `http.js`, AppShell e layout responsivo já existem.
- `ObrasPage`, `EquipeObraPage` e `DiarioPage` ainda são `EmConstrucao`.
- `DetalheObraPage` já está no repositório com mock (`41c5144`), integrado ao router/AppShell em `obras/:obraId/resumo`; `ResumoObraPage` é alias temporário.
- Mock já declara os cortes do ADR-01/ADR-02/ADR-07/ADR-10; falta verificar comportamento e dados, não comentários.

### 2.3 Modelagem existente

- Diagrama de classes do painel: `Obra`, `AlocacaoObra`, `Auditavel`, `RegistroDiario`, `Ocorrencia`, `Paralisacao`, `RegistroFotografico`, `RegistroAuditoria`.
- Diagrama de estados de `Obra` e `AlocacaoObra`.
- Diagrama de sequência de concluir/cancelar.
- Diagrama de atividades do registro diário.
- Esquema relacional completo em `mapeamento-objeto-relacional.sql`, incluindo diário, ocorrências, fotos, orçamento, cronograma, estoque, equipamentos e documentos.

---

## 3. Decisões fechadas

### ADR-01 — Clima único por dia (decisão 1A)

- `RegistroDiario` mantém **uma** `CondicaoClimatica` por dia.
- Remover do mockup: turno manhã/tarde, temperatura e sincronização meteorológica.
- Não haverá API externa de clima.
- Enum mantido: `ENSOLARADO`, `NUBLADO`, `CHUVA_FRACA`, `CHUVA_FORTE`.
- “Chuva Moderada” não existe no enum; a UI usará apenas os quatro valores existentes.
- RF-67 será interpretado como clima do dia associado ao registro que contém as ocorrências. Se o stakeholder exigir clima por ocorrência, será necessária mudança formal de requisito e modelo.

### ADR-02 — Foto sempre vinculada a ocorrência

- Não existe foto avulsa na obra.
- O botão “Anexar Registro Fotográfico” cria uma **ocorrência rápida**:
  - categoria `OUTRO`;
  - descrição obrigatória (pode usar a legenda como base);
  - autor = usuário autenticado;
  - data/hora = agora;
  - registro diário do dia.
- Se não existir diário do dia, o formulário pede o clima e cria o diário junto.
- `ocorrencia.registro_diario_id` passa a `NOT NULL`.
- `registro_fotografico.ocorrencia_id` passa a `NOT NULL`.
- `Obra.adicionarFoto()` será removido do modelo ou transformado em fachada de aplicação; o domínio não cria foto sem ocorrência.
- Upload do mural aceita somente JPG e PNG, mesmo que o storage aceite PDF.
- Mural exibe somente fotos de ocorrências.

### ADR-03 — Documento de Requisitos é a fonte canônica de UCs

- O documento de requisitos usa 22 UCs; o documento de casos de uso detalha 4 UCs do módulo.
- Não é offset uniforme: são listas com granularidade diferente.
- A lista canônica será a do documento de requisitos.
- O documento de casos de uso foi remapeado para as 22 UCs canônicas.
- Toda implementação deve citar RF e UC canônicos.
- Mapa RF→UC proposto no Apêndice A.

### ADR-04 — `Obra` passa a ser auditável

- `Obra` terá trilha em `RegistroAuditoria`.
- Implementação recomendada: composição com `Auditavel` via `obra.auditavel_id` (FK única), para não reescrever a PK de `obra` nem as FKs existentes.
- Alternativa JOINED (PK compartilhada) fica registrada, mas tem migração mais pesada.
- `RegistroAuditoria` recebe `detalhe JSONB` opcional para registrar mudanças de status, responsável e parâmetros.
- Ações auditadas: `CRIACAO`, `EDICAO` (inclui transições de status e troca de responsável), `EXCLUSAO` (não usada para obra, pois obra nunca é apagada).
- `Obra` nunca é excluída fisicamente.

### ADR-05 — Responsável técnico opcional em `PLANEJADA`

- `obra.responsavel_id` passa a aceitar `NULL`.
- `iniciar()` exige responsável definido e usuário ativo.
- RF-18 depende de RF-14, então o responsável é definido depois do cadastro.
- Migration nova; não editar `V2__obras.sql` já aplicada.

### ADR-06 — RN-07 garantida no banco

- Unicidade: um `RegistroDiario` não excluído por `(obra_id, data)`.
- `registro_diario` terá coluna espelho `excluido`, sincronizada com `auditavel.excluido`.
- Índice único parcial:
  ```sql
  CREATE UNIQUE INDEX uk_registro_diario_obra_data_ativo
      ON registro_diario (obra_id, data)
      WHERE NOT excluido;
  ```
- A sincronização será feita por trigger em `auditavel` ou pelo serviço na mesma transação. A trigger é preferível para evitar divergência.
- O serviço também valida e traduz violação de constraint para mensagem “Já existe registro para o dia”.

### ADR-07 — Mão de obra sem controle de ponto

- “Mão de obra” = usuários alocados ativos na obra.
- “Presentes hoje” = `equipePresente` do diário do dia, quando existir.
- “Vs. ontem” = comparação com o diário anterior, quando existir.
- Cortar: próprios/terceirizados, check-in, horário de entrada e operários fora do sistema.
- Sem diário hoje, o painel mostra alocados ativos e indica ausência de diário.

### ADR-08 — Paralisação não altera status automaticamente

- Registrar `Paralisacao` é evento do diário; não chama `paralisar()`.
- `paralisar()` e `retomar()` continuam decisões de gestão.
- A tela pode sugerir a transição, mas não executa sozinha.
- Categoria é obrigatória em toda ocorrência, inclusive paralisação.
- Atualizar `registrarParalisacao` para receber categoria e corrigir o diagrama de atividades.

### ADR-09 — Permissões e mobile desde as primeiras fases

- Permissões por obra entram na Fase 1 e valem para todos os endpoints.
- Mobile-first entra na Fase 3, junto com o diário.
- Não deixar permissão nem responsividade para a Fase 6.

### ADR-10 — Cortes de escopo do mockup

Cortar ou adiar:

- temperatura e sincronização meteorológica;
- clima por turno;
- check-in e divisão próprios/terceirizados;
- coluna “Frente de trabalho” e CREA na equipe;
- foto avulsa;
- “Exportar Relatório Consolidado” (não há RF; só voltar se virar requisito);
- layout exclusivamente desktop.

### ADR-11 — Criação de obra exige permissão global

- Criar obra é exceção explícita ao ADR-09: `POST /api/obras` não tem `obraId`, então a autorização é `@PreAuthorize("@perm.podeGlobal('DETALHES_OBRA', 'CRIAR')")`, não `@perm.pode(...)`.
- Criador não recebe alocação ativa nem acesso automático. Ver a obra criada exige alocação ativa ou `DETALHES_OBRA:VISUALIZAR` global/individual.
- Motivo técnico: `permissoesEfetivas(usuarioId, obraId)` só resolve cargos de alocação ativa quando `obraId` existe. Antes da criação não há `obraId`; logo cargo não autoriza criação.
- Padrão provisório: admin (bootstrap com todas as permissões individuais) cria; outros usuários recebem `DETALHES_OBRA:CRIAR` individual. Sem migration nova.
- `@perm.podeGlobal` já existe em `PermissaoEvaluator`.
- Consequência de UI: após `201`, só navegar ao detalhe se o usuário puder visualizar; caso contrário, tratar `403` explicitamente.
- Reabertura: se o negócio exigir criação por cargo, abrir ADR novo para permissão global por cargo, referenciando este ADR. Pendência residual em F6/L51.

---

## 4. Regras de negócio consolidadas

### 4.1 Obra

- `PLANEJADA → EM_ANDAMENTO` somente com responsável técnico definido e ativo.
- `EM_ANDAMENTO → PARALISADA`.
- `PARALISADA → EM_ANDAMENTO`.
- `EM_ANDAMENTO → CONCLUIDA`.
- `PLANEJADA`, `EM_ANDAMENTO` ou `PARALISADA → CANCELADA`.
- `CONCLUIDA` e `CANCELADA` são finais.
- Concluir ou cancelar encerra todas as alocações ativas com `dataFim = hoje`.
- Paralisar **não** encerra alocações.
- Obra nunca é apagada fisicamente.
- Mudanças de status, responsável e parâmetros geram auditoria.

### 4.2 Alocação

- Usuário só pode ter uma alocação ativa por obra.
- `cargos` não pode ser vazio.
- Alocar define `dataInicio = hoje`.
- Encerrar define `dataFim = hoje`.
- Alocação encerrada não volta a ativa; nova alocação é criada.
- Responsável técnico é fonte única em `Obra.responsavel`; não duplicar como cargo obrigatório.
- Responsável deve ser usuário ativo. Não é obrigatório estar alocado nesta versão.

### 4.3 Diário e ocorrências

- Um diário não excluído por obra e data.
- Diário contém clima único do dia, descrição, equipe presente, ocorrências e fotos.
- Equipe presente vem das alocações ativas.
- Ocorrência sempre pertence a um diário.
- Ocorrência tem categoria, descrição, data/hora e autor.
- Paralisação é ocorrência com início e fim; categoria obrigatória.
- Foto sempre pertence a uma ocorrência.
- Exclusão de diário, ocorrência e foto é lógica.
- Criação, edição e exclusão geram `RegistroAuditoria`.

### 4.4 Arquivos

- RNF-10: PDF, PNG e JPG; máximo 10 MB.
- Fotos do mural/diário: somente JPG e PNG.
- Validar assinatura real do arquivo, não só extensão.
- Download exige permissão na obra.

### 4.5 Acesso

- Toda rota exige usuário autenticado.
- Permissão por obra via `@PreAuthorize("@perm.pode(#obraId, 'DETALHES_OBRA', 'ACAO')")`.
- Criação de obra via `@PreAuthorize("@perm.podeGlobal('DETALHES_OBRA', 'CRIAR')")`; exceção ao ADR-09 porque não existe `obraId` antes da criação (ADR-11).
- Lista de obras:
  - permissão global `DETALHES_OBRA:VISUALIZAR` → todas as obras;
  - caso contrário → obras com alocação ativa do usuário.
- A segurança real é do backend; esconder botão no frontend é apenas conforto.

---

## 5. Modelo e migrations

### 5.1 V3 — Auditoria, `Obra` auditável e responsável opcional

Objetivo:

- criar `auditavel`;
- criar `registro_auditoria` com `detalhe JSONB` opcional;
- adicionar `obra.auditavel_id` único e `NOT NULL` após backfill;
- criar um `Auditavel` para cada obra existente;
- remover `NOT NULL` de `obra.responsavel_id`;
- manter `Obra` sem exclusão física.

Pontos de implementação:

- backfill 1:1 entre `obra` e `auditavel`;
- não usar `obra.id` como `auditavel.id` nesta versão; usar `auditavel_id` para preservar FKs;
- atualizar diagrama de classes para representar composição ou herança, conforme implementação final;
- se a equipe exigir JOINED puro, abrir ADR específico e planejar migração de PK.

### 5.2 V4 — Diário, ocorrências, paralisações e fotos

Criar:

- `registro_diario` com `id REFERENCES auditavel(id)`, `obra_id`, `data`, `clima`, `descricao`, `excluido` espelho;
- índice único parcial `uk_registro_diario_obra_data_ativo`;
- `registro_diario_equipe` (N:N com `alocacao_obra`);
- `ocorrencia` com `registro_diario_id NOT NULL`;
- `paralisacao` com `id REFERENCES ocorrencia(id)`, início e fim;
- `registro_fotografico` com `ocorrencia_id NOT NULL`, arquivo, legenda, data de envio;
- índices por obra/data, ocorrência e foto.

Regras de schema:

- `registro_diario.excluido` espelha `auditavel.excluido`;
- `ocorrencia.registro_diario_id NOT NULL`;
- `registro_fotografico.ocorrencia_id NOT NULL`;
- `paralisacao.fim >= inicio` quando fim existir;
- `clima` limitado ao enum de quatro valores.

### 5.3 V5 — Medições (modelagem nova)

Proposta inicial, a fechar na Fase 0:

- `medicao`: obra, usuário que aferiu, data de referência, status, aprovador, data de aprovação, justificativa;
- `item_medicao`: vínculo com `item_orcado` quando existir, descrição, unidade, quantidade;
- status: `AGUARDANDO_VALIDACAO`, `APROVADA`, `REJEITADA`;
- Mestre registra; Gestor aprova ou rejeita;
- aprovação deve ter âncora financeira no orçamento.

### 5.4 V6+ — Documentos e cronograma

- Revisões de projeto já estão modeladas em `Documento`/`VersaoDocumento`; falta implementação.
- Avanço físico já está modelado em `AvancoFisico`; falta implementação.
- Estoque por canteiro (RF-48) exigirá evolução do modelo atual de `saldo_estoque`, que hoje só tem `obra_id`.

---

## 6. API planejada

### 6.1 Obra e canteiro

| Método | Rota | Permissão | Observação |
|---|---|---|---|
| GET | `/api/obras` | `DETALHES_OBRA:VISUALIZAR` | filtra por alocação ativa ou permissão global |
| POST | `/api/obras` | `DETALHES_OBRA:CRIAR` (global) | sem `obraId`; `responsavelId` opcional (ADR-11) |
| GET | `/api/obras/{obraId}` | `DETALHES_OBRA:VISUALIZAR` | cabeçalho |
| PUT | `/api/obras/{obraId}` | `DETALHES_OBRA:EDITAR` | RF-15 |
| PUT | `/api/obras/{obraId}/responsavel` | `DETALHES_OBRA:EDITAR` | RF-18/19 |
| POST | `/api/obras/{obraId}/iniciar` | `DETALHES_OBRA:EDITAR` | exige responsável |
| POST | `/api/obras/{obraId}/paralisar` | `DETALHES_OBRA:EDITAR` | mantém alocações |
| POST | `/api/obras/{obraId}/retomar` | `DETALHES_OBRA:EDITAR` | |
| POST | `/api/obras/{obraId}/concluir` | `DETALHES_OBRA:EDITAR` | encerra alocações |
| POST | `/api/obras/{obraId}/cancelar` | `DETALHES_OBRA:EDITAR` | encerra alocações |
| GET | `/api/obras/{obraId}/canteiros` | `DETALHES_OBRA:VISUALIZAR` | |
| POST | `/api/obras/{obraId}/canteiros` | `DETALHES_OBRA:CRIAR` | |
| PUT | `/api/obras/{obraId}/canteiros/{id}` | `DETALHES_OBRA:EDITAR` | |
| DELETE | `/api/obras/{obraId}/canteiros/{id}` | `DETALHES_OBRA:EXCLUIR` | bloquear se houver equipamento alocado |

### 6.2 Equipe

| Método | Rota | Permissão |
|---|---|---|
| GET | `/api/obras/{obraId}/alocacoes` | `DETALHES_OBRA:VISUALIZAR` |
| POST | `/api/obras/{obraId}/alocacoes` | `DETALHES_OBRA:CRIAR` |
| PUT | `/api/obras/{obraId}/alocacoes/{id}/cargos` | `DETALHES_OBRA:EDITAR` |
| DELETE | `/api/obras/{obraId}/alocacoes/{id}` | `DETALHES_OBRA:EDITAR` |

Payload de criação:

```json
{
  "usuarioId": 10,
  "cargoIds": [1, 2]
}
```

### 6.3 Diário, ocorrências e fotos

| Método | Rota | Permissão |
|---|---|---|
| GET | `/api/obras/{obraId}/diarios` | `DETALHES_OBRA:VISUALIZAR` |
| POST | `/api/obras/{obraId}/diarios` | `DETALHES_OBRA:CRIAR` |
| GET | `/api/obras/{obraId}/diarios/{diarioId}` | `DETALHES_OBRA:VISUALIZAR` |
| PUT | `/api/obras/{obraId}/diarios/{diarioId}` | `DETALHES_OBRA:EDITAR` |
| DELETE | `/api/obras/{obraId}/diarios/{diarioId}` | `DETALHES_OBRA:EXCLUIR` |
| POST | `/api/obras/{obraId}/diarios/{diarioId}/ocorrencias` | `DETALHES_OBRA:CRIAR` |
| PUT | `/api/obras/{obraId}/ocorrencias/{ocorrenciaId}` | `DETALHES_OBRA:EDITAR` |
| DELETE | `/api/obras/{obraId}/ocorrencias/{ocorrenciaId}` | `DETALHES_OBRA:EXCLUIR` |
| POST | `/api/obras/{obraId}/ocorrencias-rapidas` | `DETALHES_OBRA:CRIAR` |
| POST | `/api/obras/{obraId}/ocorrencias/{ocorrenciaId}/fotos` | `DETALHES_OBRA:CRIAR` |
| GET | `/api/obras/{obraId}/fotos/{fotoId}` | `DETALHES_OBRA:VISUALIZAR` |
| DELETE | `/api/obras/{obraId}/fotos/{fotoId}` | `DETALHES_OBRA:EXCLUIR` |

Payload de diário:

```json
{
  "data": "2026-11-11",
  "clima": "ENSOLARADO",
  "descricao": "Concretagem da laje do 4º pavimento",
  "equipePresenteIds": [1, 2, 3]
}
```

Payload de ocorrência rápida:

```json
{
  "data": "2026-11-11",
  "clima": "ENSOLARADO",
  "categoria": "OUTRO",
  "descricao": "Registro fotográfico da fachada leste",
  "legenda": "Fachada leste"
}
```

Regra: se já existir diário do dia, `clima` é ignorado; se não existir, `clima` é obrigatório.

### 6.4 Painel

| Método | Rota | Permissão |
|---|---|---|
| GET | `/api/obras/{obraId}/painel` | `DETALHES_OBRA:VISUALIZAR` |

Resposta mínima:

```json
{
  "obra": {},
  "clima": { "data": "2026-11-11", "condicao": "ENSOLARADO" },
  "kpis": {
    "avancoRealizado": null,
    "avancoPrevisto": null,
    "spi": null,
    "orcamentoTotal": null,
    "executado": null,
    "limiteAlerta": null,
    "fonte": "SIMULADO"
  },
  "equipe": [],
  "maoDeObra": { "alocados": 4, "presentesHoje": 3, "vsOntem": 1, "fonte": "DIARIO" },
  "ocorrencias": [],
  "fotos": []
}
```

KPIs de orçamento usam `percentual_limite_alerta` quando o módulo existir. Limite de desvio de cronograma/SPI continua pendente; até lá, painel mostra dado simulado e marca `fonte: SIMULADO`.

---

## 7. Fases de execução

### Fase 0 — Decisões e modelagem

- Fechar premissas da seção 11.
- Escolher e documentar a lista canônica de 22 UCs.
- Modelar medições.
- Atualizar diagramas:
  - `Obra` auditável;
  - remover `Obra.adicionarFoto`;
  - `RegistroDiario 1 → 0..* Ocorrencia`;
  - `Ocorrencia → RegistroFotografico` com foto obrigatória;
  - paralisação com categoria;
  - clima único/dia;
  - estados de obra com responsável opcional em `PLANEJADA`.
- Atualizar documento de casos de uso ou criar matriz de rastreabilidade.

**Entregável:** ADRs aprovados, diagramas atualizados, modelo de medição inicial.

### Fase 1 — Obra e canteiro sobre V2

- Entidade `Obra`, enums, máquina de estados e guardas.
- Auditoria de `Obra`.
- Criar/listar/editar obra.
- Responsável técnico opcional em `PLANEJADA`.
- CRUD mínimo de canteiro.
- Endpoints de transição.
- Permissões em todos os endpoints.
- Filtro de lista por alocação ativa/permissão global.
- Testes de transição, auditoria e autorização.

**Entregável:** API de obra e canteiro funcional; frontend de lista/cadastro pode começar.

### Fase 2 — Equipe e responsável

- `AlocacaoObra` sobre V2.
- Alocar, definir cargos, encerrar.
- Responsável técnico.
- Cascata de encerramento ao concluir/cancelar.
- Testes de unicidade de alocação ativa, cargos vazios e cascata.

**Entregável:** gestão de equipe e responsável funcional.

### Fase 3 — Diário de campo

- Migration V4.
- `RegistroDiario`, `Ocorrencia`, `Paralisacao`, `RegistroFotografico`.
- RN-07 no banco e no serviço.
- Ocorrência rápida + foto.
- Upload/download com permissão.
- Exclusão lógica e auditoria.
- Tela mobile-first.
- Testes de duplicidade, concorrência, upload, exclusão e permissão.

**Entregável:** diário operacional no celular/tablet.

### Fase 4 — Painel e integração do frontend

- Endpoint agregador `/painel`.
- Integrar `DetalheObra.jsx` ao app real:
  - mover/adaptar para `src/features/obras/pages`;
  - usar AppShell, router, `http.js` e `usePermissao`;
  - substituir constantes por API.
- Ajustar mockup conforme ADR-01, ADR-02, ADR-07 e ADR-10.
- Ações de status, edição de parâmetros, equipe, ocorrências e mural.
- KPIs simulados quando Cronograma/Orçamento não existirem.
- Testes de contrato e responsividade.

**Entregável:** painel funcional integrado ao backend.

### Fase 5 — Módulos dependentes

Ordem recomendada:

1. Medições (maior prioridade e maior buraco de modelagem).
2. Revisões de projeto (implementação sobre Documentos).
3. Avanço físico (implementação sobre Cronograma).

**Entregável:** fluxo de medição e consulta de revisões; avanço físico integrado ao painel.

### Fase 6 — Acabamento

- Permissões finas por ação.
- Testes ponta a ponta.
- Ajustes de usabilidade e mensagens.
- Documentação final e atualização do README.
- Revisão de acessibilidade e responsividade.

**Entregável:** módulo homologável.

---

## 8. Testes obrigatórios

### Backend

- Transições válidas e inválidas de `Obra`.
- `iniciar()` sem responsável → erro.
- Concluir/cancelar encerra alocações ativas.
- Paralisar não encerra alocações.
- Alocação duplicada ativa → erro.
- Alocação com cargos vazios → erro.
- Diário duplicado por obra/data → erro, inclusive sob concorrência.
- Ocorrência sem diário → erro.
- Foto sem ocorrência → erro.
- Upload de arquivo inválido, PDF em foto e arquivo > 10 MB → erro.
- Exclusão lógica não remove fisicamente.
- Auditoria de criação, edição, status, responsável e exclusão.
- Permissão por obra em todos os endpoints.
- Criar obra exige permissão global; criador sem visualização recebe `201` e depois `403`.
- Lista de obras filtra por alocação ativa/permissão global.

### Frontend

- Rotas protegidas e abas filtradas por permissão.
- Formulário de obra com responsável opcional.
- Após criar sem permissão de visualização, não navegar ao detalhe e tratar `403`.
- Ações de status visíveis apenas com permissão.
- Diário mobile-first.
- Ocorrência rápida com e sem diário existente.
- Mural somente com fotos de ocorrências.
- KPIs simulados com indicação de fonte.
- Mensagens de erro do backend.

---

## 9. Critérios de aceite por fase

- **Fase 1:** criar obra sem responsável, iniciar só após definir responsável, transições e auditoria funcionando.
- **Fase 2:** alocar/desalocar, cargos múltiplos, cascata ao concluir/cancelar.
- **Fase 3:** um diário por dia, ocorrência sempre no diário, foto sempre na ocorrência, upload validado, exclusão lógica.
- **Fase 4:** painel carrega dados reais de obra/equipe/diário e simulados de orçamento/cronograma; layout responsivo.
- **Fase 5:** medição aferida/validada/aprovada; revisões consultáveis; avanço físico no painel.
- **Fase 6:** testes E2E verdes e documentação atualizada.

---

## 10. Fora de escopo

- Controle de ponto, folha e RH.
- Operários próprios/terceirizados fora do cadastro de usuários.
- Temperatura, previsão do tempo e sincronização meteorológica.
- Foto avulsa sem ocorrência.
- Exportação de relatório consolidado sem RF.
- Gerenciamento de entulhos.
- Operação offline.
- Modelagem 3D/BIM.
- Emissão de nota fiscal e transações financeiras.

---

## 11. Premissas e pendências

### Premissas adotadas

- Responsável técnico deve ser usuário ativo; não precisa estar alocado.
- Criador de obra não recebe alocação automática; criação exige permissão global `DETALHES_OBRA:CRIAR` e acesso posterior depende de alocação ativa ou permissão global de visualização (derivada do ADR-11).
- Canteiro pode ser excluído somente se não houver equipamento alocado.
- `Obra` auditável por composição (`auditavel_id`) nesta versão.
- `RegistroAuditoria.detalhe` é JSONB opcional.
- Clima é único por dia; RF-67 interpretado conforme ADR-01.
- Foto sempre de ocorrência; mural não tem foto avulsa.
- Medição será vinculada a item orçamentário quando existir.

### Pendências que não bloqueiam Fases 1–4

A definição de quem pode criar obra e como o criador ganha acesso foi fechada pelo ADR-11.

- Limite de alerta de cronograma/SPI.
- Modelo final de medição e vínculo com orçamento.
- Evolução de estoque por canteiro (RF-48).
- Necessidade de auditoria de `AlocacaoObra` (hoje não é `Auditavel`).
- Permissão global por cargo para criação de obra (hoje a concessão é individual/global por usuário). Fechamento: F6/L51.
- Se o stakeholder exigir clima por ocorrência, revisar ADR-01 e RF-67.

---

## Apêndice A — Mapa RF → UC canônico

Lista canônica: documento de requisitos (22 UCs). Nomes canônicos; casos de uso do módulo em [`docs/requisitos/casos-uso-detalhe-obra.md`](docs/requisitos/casos-uso-detalhe-obra.md).

| UC | Nome canônico | RFs |
|---|---|---|
| UC01 | Gerenciar usuários | RF-00 a RF-03, RF-69, RF-70 |
| UC02 | Gerenciar perfis e permissões | RF-04, RF-05, RF-69 |
| UC03 | Visualizar dashboard multi-obras | RF-09 a RF-13 |
| UC04 | Cadastrar e configurar obras | RF-14, RF-15, RF-73 |
| UC05 | Gerenciar equipe e responsável técnico | RF-16 a RF-19, RF-70 |
| UC06 | Gerenciar cronograma | RF-20, RF-21 |
| UC07 | Registrar e acompanhar avanço físico | RF-22 a RF-24, RF-73 |
| UC08 | Aferir medições | RF-25, RF-26 |
| UC09 | Aprovar ou rejeitar medições | RF-27 a RF-29 |
| UC10 | Gerenciar orçamento | RF-30 a RF-34, RF-74 |
| UC11 | Gerenciar compras e solicitações | RF-35 a RF-37, RF-72, RF-76 |
| UC12 | Gerenciar fornecedores e cotações | RF-38 a RF-44, RF-72 |
| UC13 | Controlar estoque | RF-48, RF-76 |
| UC14 | Movimentar estoque | RF-45 a RF-47, RF-49 |
| UC15 | Gerenciar máquinas e equipamentos | RF-50 a RF-53, RF-75 |
| UC16 | Consultar disponibilidade de máquinas e equipamentos | RF-54 a RF-57 |
| UC17 | Upload de documentos | RF-58 |
| UC18 | Vincular documentos à obra | RF-59 |
| UC19 | Consultar documentos e projetos | RF-62, RF-63, RF-71 |
| UC20 | Gerenciar revisões de documentos | RF-60 a RF-62 |
| UC21 | Registrar diário e ocorrências | RF-64 a RF-68 |
| UC22 | Visualizar painel da obra | RF-73 |

Observação: RFs podem aparecer em mais de um UC quando o requisito é transversal. A matriz final deve ser mantida junto ao documento de requisitos.

---

## Apêndice B — Mudanças necessárias nos diagramas

- `Obra`: adicionar relação com `Auditavel`; documentar composição ou herança.
- `Obra`: remover `adicionarFoto` ou redefinir como fachada de ocorrência rápida.
- `RegistroDiario`: relação com `Ocorrencia` passa a `1 → 0..*`.
- `Ocorrencia`: `idRegistro` obrigatório.
- `RegistroFotografico`: `idOcorrencia` obrigatório.
- `Paralisacao`: incluir categoria (herdada de `Ocorrencia`) e atualizar `registrarParalisacao`.
- `RegistroDiario`: clima único/dia; sem turno, temperatura ou sync.
- Diagrama de atividades: pedir categoria no ramo de paralisação; criar diário com clima no fluxo de ocorrência rápida.
- Diagrama de estados: responsável opcional em `PLANEJADA`; manter `paralisar()` manual.
- Documento de casos de uso: remapeado para 22 UCs e matriz RF→UC canônica.
