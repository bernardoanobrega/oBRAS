package br.com.obras.diario.dto;

import br.com.obras.diario.domain.CategoriaOcorrencia;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Edição completa de ocorrência (confirmação do L29): reenvia categoria, descrição,
 * dataHora e paralisação. {@code versao} é a que o cliente leu (ADR-23); se outra
 * pessoa salvou antes, a edição é recusada com 409.
 */
public record AlterarOcorrenciaDto(
    @NotNull CategoriaOcorrencia categoria,
    @NotBlank @Size(max = 2000) String descricao,
    LocalDateTime dataHora,
    @Valid ParalisacaoDto paralisacao,
    @NotNull Long versao
) {}
