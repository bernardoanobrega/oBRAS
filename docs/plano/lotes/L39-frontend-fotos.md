# L39 — Frontend: ocorrência rápida, upload e mural

**Fase:** 3 · **Commit:** `feat(diario): integrar fotos e mural`
**Status:** Concluído
**Depende de:** L38 · **RF/UC:** RF-64 a RF-68; UC21 · **RNF:** RNF-10 · **ADR:** ADR-02

## 1. Objetivo

Implementar o botão de anexar registro fotográfico, upload e mural somente com fotos de ocorrências.

## 2. Escopo

**Inclui:** modal de ocorrência rápida, campo de clima quando não houver diário, upload JPG/PNG, legenda, mural de fotos, estados de UI.
**Não inclui:** foto avulsa; PDF; exportação de relatório.

## 3. Contrato UI

- “Anexar Registro Fotográfico” abre ocorrência rápida com categoria `OUTRO`.
- Descrição obrigatória. A legenda é da foto (vai no upload, D1 do L33); no mural, a foto sem legenda mostra a descrição da ocorrência.
- Se não houver diário do dia, pede clima.
- Upload aceita somente JPG/PNG e ≤ 10 MB.
- Mural exibe somente fotos de ocorrências.
- Erros de validação do backend exibidos.

## 4. Testes primeiro (RED)

- `abreOcorrenciaRapidaComCategoriaOutro`.
- `exigeDescricaoNaOcorrenciaRapida`.
- `pedeClimaQuandoNaoHaDiario`.
- `naoPedeClimaQuandoDiarioExiste`.
- `uploadRejeitaPdf`.
- `uploadRejeitaArquivoGrande`.
- `muralMostraSomenteFotosDeOcorrencias`.
- `legendaPreencheDescricaoQuandoVazia`.

## 5. Implementação

1. Criar `OcorrenciaRapidaModal`, `FotoUpload`, `MuralFotos`.
2. Usar `validarArquivo` existente.
3. Usar API de L33/L35.
4. Atualizar mural após upload.
5. Não criar foto sem ocorrência.

## 6. Invariantes

| Regra | Camada | Teste |
|---|---|---|
| Foto sempre de ocorrência | UI + API | teste |
| Somente JPG/PNG | UI + API | teste |
| Clima condicional | UI + API | teste |
| Mural sem foto avulsa | UI | teste |

## 7. Segurança

Não confiar em extensão; backend valida assinatura. Download com permissão.

## 8. Migração e rollback

Sem migration. Rollback: remover botão/mural.

## 9. Critérios de aceite

- [x] Ocorrência rápida funcional.
- [x] Upload validado.
- [x] Mural correto.
- [x] Clima condicional.
- [x] `npm test`/`npm run build` verdes.

## 10. Verificação e evidência

`npm test` e `npm run build`. Evidência: testes e smoke com upload real.

## 11. Decisão antecipada (2026-11-28, Cauã — revisão manual, antes da auditoria)

**Um só botão "Nova ocorrência" no Diário.** Havia dois botões "Ocorrência rápida" (cabeçalho e "Registro do dia") fazendo a mesma coisa. Ficou só o de baixo, chamado "Nova ocorrência" e adaptativo: com diário selecionado abre a ocorrência completa (L38); sem diário abre a rápida (L33), que cria o diário de hoje. O título do modal da rápida também virou "Nova ocorrência": "rápida" é o caminho interno, não um conceito para o usuário. Testes `umSoNovaOcorrenciaComDiarioSelecionado` e `umSoNovaOcorrenciaSemDiario` (`src/test/f3Markup.test.jsx`).

**Auditoria do dono (Cauã, 2026-11-29):** lote implementado pelo Thierry e marcado `Concluído` por ele; auditado contra o contrato. O upload valida JPG/PNG pela assinatura e o limite de 10 MB (`validarFoto`, `f3Foto.test.js`); o mural só mostra fotos de ocorrências (`muralMostraSomenteFotosDeOcorrencias`, `muralSemFotoAvulsa`); o clima é pedido só sem diário no dia. **Contrato corrigido:** a frase "legenda pode preencher descrição" ficou obsoleta com o D1 do L33 (a legenda é da foto e vai no upload). O que existe é o inverso, só na exibição: no mural, a foto sem legenda mostra a descrição da ocorrência (`legendaEfetiva`, `legendaPreencheDescricaoQuandoVazia`). O botão "Anexar Registro Fotográfico" virou "Nova ocorrência" (decisão do L39/L44). Os 8 testes do contrato existem.
