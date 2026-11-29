## O que mudou

<!-- Resumo da mudança e o porquê. Título do PR no formato do commit: tipo(escopo): descrição -->

## Requisitos e casos de uso

Refs: <!-- RF-xx, UCxx -->

## Como testar

<!-- Passos para conferir a mudança no sistema -->

## Checklist (Definition of Done, §12 do Padrão de Programação)

- [ ] Compila, testes passam, CI verde
- [ ] Regra de negócio confere com os diagramas (atualizados se mudou)
- [ ] Endpoints novos com `@PreAuthorize` e teste de permissão
- [ ] Migration nova se o schema mudou, sem editar as antigas
- [ ] Sem segredo, `console.log`, `System.out` ou código comentado
- [ ] Textos em pt-BR e telas testadas em celular e desktop
- [ ] RF e UC citados na descrição
