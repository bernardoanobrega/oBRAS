package br.com.obras.dashboard.domain;

/** Regras de alerta do dashboard multi-obras (RF-11). Cada tipo tem um nível fixo. */
public enum TipoAlerta {
    ORCAMENTO_ESTOURADO(NivelAlerta.CRITICO, "Orçamento estourado"),
    ORCAMENTO_EM_ATENCAO(NivelAlerta.ATENCAO, "Orçamento em atenção"),
    PRAZO_EM_ATRASO(NivelAlerta.CRITICO, "Término da obra em atraso"),
    FASES_ATRASADAS(NivelAlerta.ATENCAO, "Fases atrasadas"),
    MATERIAL_ESGOTADO(NivelAlerta.CRITICO, "Material esgotado"),
    MATERIAL_ABAIXO_MINIMO(NivelAlerta.ATENCAO, "Material abaixo do mínimo"),
    DEVOLUCAO_ATRASADA(NivelAlerta.ATENCAO, "Devolução de equipamento vencida"),
    OBRA_PARALISADA(NivelAlerta.ATENCAO, "Obra paralisada");

    private final NivelAlerta nivel;
    private final String titulo;

    TipoAlerta(NivelAlerta nivel, String titulo) {
        this.nivel = nivel;
        this.titulo = titulo;
    }

    public NivelAlerta getNivel() {
        return nivel;
    }

    public String getTitulo() {
        return titulo;
    }
}
