package br.com.obras.dashboard.domain;

/** Alerta gerado pelas regras do RF-11 para uma obra. */
public record Alerta(TipoAlerta tipo, Long obraId, String obraNome, String mensagem) {

    public NivelAlerta nivel() {
        return tipo.getNivel();
    }

    public boolean ehCritico() {
        return nivel() == NivelAlerta.CRITICO;
    }
}
