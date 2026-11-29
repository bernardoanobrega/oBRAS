package br.com.obras.cronograma.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejeitarMedicaoDto(
        @NotBlank(message = "Informe o motivo da rejeição")
        @Size(max = 500, message = "Motivo com até 500 caracteres")
        String motivo) {
}
