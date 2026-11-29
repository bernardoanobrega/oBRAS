# L36 — Exclusão lógica e auditoria do diário

**Fase:** 3 · **Commit:** `feat(diario): auditar exclusoes`  
**Status:** Concluído  
**Depende de:** L31–L35 · **RF/UC:** RF-64 a RF-68; UC21 · **ADR:** ADR-04, ADR-06

## 1. Objetivo

Implementar exclusão lógica de diário, ocorrência e foto, com auditoria e consistência de vínculos.

## 2. Escopo

**Inclui:** `DELETE` lógico de diário/ocorrência/foto; sincronização de `excluido`; auditoria `EXCLUSAO`; regra de cascata lógica ao excluir diário.  
**Não inclui:** exclusão física; restauração.

## 3. Contrato de serviço

- Excluir diário marca `auditavel.excluido = true` e sincroniza `registro_diario.excluido`.
- Excluir diário marca ocorrências e fotos vinculadas como excluídas na mesma transação.
- Excluir ocorrência marca fotos vinculadas como excluídas.
- Excluir foto marca apenas a foto.
- Nenhuma linha é removida fisicamente.
- Toda exclusão gera `RegistroAuditoria` com `EXCLUSAO`.
- **`DELETE` responde 204 No Content** nas três rotas (diário, ocorrência, foto), como orçamento e alocações (padronização decidida em 2026-11-29; antes respondia 200).
- **Lock otimista (ADR-23), entregue neste lote:** migration `V11__versao_otimista_diario.sql` (renomeada de V10 em 2026-11-29: a V10 da `develop` é a de equipamentos); `@Version` em `RegistroDiario` e `Ocorrencia`; `versao` nos DTOs de saída e obrigatória no `PUT` (`AlterarDiarioDto`, `AlterarOcorrenciaDto`); versão desatualizada → 409. O front (guardar a versão, reenviar, tratar 409) fica no L38.
**Andamento (25/11, no L32):** a cascata lógica de exclusão (diário → ocorrências e fotos; ocorrência → fotos), com auditoria `EXCLUSAO` para cada item, já está em `DiarioService.excluir` / `excluirOcorrencia`. Os testes `excluirDiarioMarcaOcorrenciasEFotos` e `excluirOcorrenciaMarcaFotos` estão em `OcorrenciaServiceIntegracaoTest`. Falta auditar os demais itens deste lote.


## 4. Testes primeiro (RED)

- `excluirDiarioNaoRemoveLinhaFisicamente`.
- `excluirDiarioMarcaOcorrenciasEFotos`.
- `excluirOcorrenciaMarcaFotos`.
- `excluirFotoMantemOcorrencia`.
- `exclusaoAudita`.
- `diarioExcluidoNaoApareceNaLista`.
- `consultaNaoRetornaFotoExcluida`.

## 5. Implementação

1. Adicionar métodos de exclusão nos services.
2. Atualizar `auditavel.excluido` e coluna espelho.
3. Garantir transação única.
4. Filtrar excluídos em todas as consultas.

## 6. Invariantes

| Regra | Camada | Teste |
|---|---|---|
| Exclusão é lógica | serviço + banco | query |
| Excluído não aparece | repository | integração |
| Cascata lógica consistente | serviço | integração |
| Exclusão audita | serviço | integração |

## 7. Segurança

Permissão `DETALHES_OBRA:EXCLUIR`; validar vínculo com a obra.

## 8. Migração e rollback

Sem migration nova. Trigger de L26 sincroniza diário.

## 9. Critérios de aceite

- [x] Exclusão lógica nos três níveis.
- [x] Cascata consistente.
- [x] Auditoria.
- [x] Consultas filtram excluídos.

## 10. Verificação e evidência

`mvn test`. Evidência: queries antes/depois e testes.

**Auditoria do dono (Cauã, 2026-11-29):** o L36 foi implementado pelo Thierry e marcado `Concluído` por ele; auditado contra o contrato. Os 7 testes do contrato existem: `excluirDiarioNaoRemoveLinhaFisicamente`, `excluirDiarioMarcaOcorrenciasEFotos`, `excluirOcorrenciaMarcaFotos`, `excluirFotoMantemOcorrencia`, `exclusaoAudita`, `diarioExcluidoNaoApareceNaLista`, `consultaNaoRetornaFotoExcluida`; a sincronização de `excluido` é provada pelo trigger em `V4DiarioMigrationTest.umDiarioAtivoPorObraEData` e a atomicidade por `ExclusaoDiarioAtomicidadeIntegracaoTest`. Acrescentados neste lote: `DELETE` 204 (`DiarioControllerTest.deleteRetorna204NasTresRotas`) e o ADR-23 (`LockOtimistaIntegracaoTest`, 6 testes; `DiarioServiceTest`, 2; `DiarioControllerTest`, 2).
