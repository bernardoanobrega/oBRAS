# L35 — Upload e download de fotos

**Fase:** 3 · **Commit:** `feat(diario): implementar upload de fotos`  
**Status:** Concluído  
**Depende de:** L34 · **RF/UC:** RF-64 a RF-68; UC21 · **RNF:** RNF-10 · **ADR:** ADR-02

## 1. Objetivo

Permitir upload e download de fotos vinculadas a ocorrência, validando tipo real e limite.

## 2. Escopo

**Inclui:** upload multipart, validação JPG/PNG por assinatura, limite 10 MB, vínculo com ocorrência, permissão na obra, download autenticado.  
**Não inclui:** PDF no mural; foto avulsa; exclusão (L36); UI (L39).

## 3. Contrato API

- `POST /api/obras/{obraId}/ocorrencias/{ocorrenciaId}/fotos` multipart `arquivo`, `legenda` (opcional, até 300) → **201** + `FotoDto`.
- Aceita apenas JPG/PNG, pela assinatura real. PDF e arquivo falso → 422 "Fotos: use PNG ou JPG", **antes de gravar no disco**; > 10 MB → 413 (limite do multipart do Spring; o storage confere de novo).
- `GET /api/obras/{obraId}/fotos/{fotoId}` retorna o binário (`inline`, nome UUID, sem o caminho interno), com `DETALHES_OBRA:VISUALIZAR`.
- Metadados (`FotoDto`): id, ocorrenciaId, nomeArquivo, legenda, dataEnvio, contentType (`image/jpeg` ou `image/png`).

## 4. Testes primeiro (RED)

- `uploadJpgValidoRetorna201`.
- `uploadPngValidoRetorna201`.
- `rejeitaPdfNoMural`.
- `rejeitaArquivoComExtensaoFalsa`.
- `rejeitaArquivoAcimaDe10Mb`.
- `rejeitaOcorrenciaDeOutraObra`.
- `downloadSemPermissaoRetorna403`.
- `downloadRetornaBytesCorretos`.

**Onde ficaram** (escritos pelo Thierry, auditados no L35):
- `DiarioControllerTest`: os 8 acima. Os de formato, tamanho e outra obra usam o service mockado: provam a tradução para HTTP (422, 413, 404), não a validação.
- Validação real: `FotoServiceIntegracaoTest` (banco e disco reais: PDF e arquivo falso recusados sem gravar, upload e download com bytes iguais, `contentType`, ocorrência de outra obra, e `uploadAuditaCriacao`) e `ArquivoStorageServiceTest` (assinatura JPG/PNG, 10 MB, *path traversal* e `formatoReconhecidoNaoGrava`).
- `DiarioServiceTest.anexarFotoRejeitaPdfEArquivoFalsoSemGravar`: o storage nem é chamado para gravar.

## 5. Implementação

1. Reutilizar `ArquivoStorageService`.
2. Validar assinatura real, não só extensão: `ArquivoStorageService.formatoReconhecido` (informa sem gravar); a regra "só PNG/JPG" e a mensagem são das fotos, no `DiarioService`.
3. Salvar metadados em `registro_fotografico`.
4. Restringir content-type a JPG/PNG.
5. Auditar criação.

## 6. Invariantes

| Regra | Camada | Teste |
|---|---|---|
| Foto sempre de ocorrência | serviço + banco | integração |
| Somente JPG/PNG | serviço | unitário |
| Limite 10 MB | storage/config | teste |
| Download exige permissão | controller | 403 |

## 7. Segurança

Validar assinatura real; não confiar em `Content-Type`; não expor path interno; download autenticado.

**Arquivo órfão:** o disco não participa da transação do banco. O `anexarFoto` registra um `afterCompletion` (`TransactionSynchronization`): se a transação for desfeita, inclusive no commit, depois de o método retornar, o arquivo é apagado. Mesmo padrão do `DocumentoService`. Teste: `FotoServiceIntegracaoTest.arquivoEDescartadoSeATransacaoForDesfeitaDepois` (falha se o gancho for removido).

**Riscos conhecidos:** arquivo apagado do disco com o registro ainda no banco → o download responde 422 "Arquivo não encontrado" (comportamento do `shared`, também usado por documentos); o correto seria 404/500. Fora deste lote.

## 8. Migração e rollback

Sem migration. Rollback: remover endpoints; arquivos órfãos exigem limpeza manual.

## 9. Critérios de aceite

- [x] Upload JPG/PNG.
- [x] Rejeição de PDF/falso/grande.
- [x] Download autorizado.
- [x] Metadados persistidos.

## 10. Verificação e evidência

`mvn test` com arquivos reais pequenos. Evidência: testes de upload/download.

**Evidência (28/11/2026):** `FotoServiceIntegracaoTest` 5/5 (banco e disco reais, incluindo o arquivo órfão), `ArquivoStorageServiceTest` 5/5, `DiarioControllerTest` 31/31, `DiarioServiceTest` 12/12. `mvn test`: **485 testes, 0 falhas** (10 pulados em `DocumentoIntegrationTest`, já existentes). Frontend: `npm test` 249/249 e `npm run build` ok.
