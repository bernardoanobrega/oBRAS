package br.com.obras.cronograma.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record NovaMedicaoDto(
        @NotBlank(message = "Informe o serviço executado")
        @Size(max = 200, message = "Serviço com até 200 caracteres")
        String descricaoServico,
        @NotBlank(message = "Informe a unidade")
        @Size(max = 20, message = "Unidade com até 20 caracteres")
        String unidade,
        @NotNull(message = "Informe a quantidade executada")
        @DecimalMin(value = "0", inclusive = false, message = "A quantidade deve ser maior que zero")
        @Digits(integer = 12, fraction = 3, message = "Use no máximo três casas decimais")
        BigDecimal quantidadeExecutada,
        @NotNull(message = "Informe a data da aferição")
        @PastOrPresent(message = "A data da aferição não pode estar no futuro")
        LocalDate dataAfericao,
        @Size(max = 500, message = "Observação com até 500 caracteres")
        String observacao) {
}
