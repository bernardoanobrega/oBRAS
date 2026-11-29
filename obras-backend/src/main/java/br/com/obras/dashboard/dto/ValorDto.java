package br.com.obras.dashboard.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Valor de um item relacionado ao alerta. O texto vai sem formatação (número simples ou data ISO). */
public record ValorDto(String rotulo, TipoValor tipo, String valor, String unidade) {

    public static ValorDto moeda(String rotulo, BigDecimal valor) {
        return new ValorDto(rotulo, TipoValor.MOEDA, valor.toPlainString(), null);
    }

    public static ValorDto percentual(String rotulo, BigDecimal valor) {
        return new ValorDto(rotulo, TipoValor.PERCENTUAL, valor == null ? null : valor.toPlainString(), null);
    }

    public static ValorDto percentual(String rotulo, double valor) {
        return percentual(rotulo, BigDecimal.valueOf(valor));
    }

    public static ValorDto quantidade(String rotulo, BigDecimal valor, String unidade) {
        return new ValorDto(rotulo, TipoValor.QUANTIDADE, valor.toPlainString(), unidade);
    }

    public static ValorDto data(String rotulo, LocalDate data) {
        return new ValorDto(rotulo, TipoValor.DATA, data == null ? null : data.toString(), null);
    }

    public static ValorDto dias(String rotulo, int dias) {
        return new ValorDto(rotulo, TipoValor.DIAS, String.valueOf(dias), null);
    }
}
