package br.com.obras.dashboard.dto;

import br.com.obras.dashboard.domain.Alerta;
import br.com.obras.dashboard.domain.NivelAlerta;
import br.com.obras.dashboard.domain.TipoAlerta;

public record AlertaDto(TipoAlerta tipo, NivelAlerta nivel, String titulo, String mensagem, Long obraId,
                        String obraNome) {

    public static AlertaDto de(Alerta alerta) {
        return new AlertaDto(alerta.tipo(), alerta.nivel(), alerta.tipo().getTitulo(), alerta.mensagem(),
                alerta.obraId(), alerta.obraNome());
    }
}
