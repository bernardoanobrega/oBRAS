package br.com.obras.obra.dto;

import java.time.LocalDate;

public record ObraDto(
    Long id,
    String nome,
    String descricao,
    String tipologia,
    String endereco,
    LocalDate inicioPrevisto,
    LocalDate fimPrevisto,
    String status,
    String art,
    Long responsavelId,
    String responsavelNome,
    Long auditavelId
) {
    public ObraDto(
        Long id,
        String nome,
        String descricao,
        String tipologia,
        String endereco,
        LocalDate inicioPrevisto,
        LocalDate fimPrevisto,
        String status,
        String art,
        Long responsavelId
    ) {
        this(id, nome, descricao, tipologia, endereco, inicioPrevisto, fimPrevisto,
            status, art, responsavelId, null, null);
    }

    public ObraDto(
        Long id,
        String nome,
        String descricao,
        String tipologia,
        String endereco,
        LocalDate inicioPrevisto,
        LocalDate fimPrevisto,
        String status,
        String art,
        Long responsavelId,
        Long auditavelId
    ) {
        this(id, nome, descricao, tipologia, endereco, inicioPrevisto, fimPrevisto,
            status, art, responsavelId, null, auditavelId);
    }

}
