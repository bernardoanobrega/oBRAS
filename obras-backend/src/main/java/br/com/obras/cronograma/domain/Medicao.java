package br.com.obras.cronograma.domain;

import br.com.obras.cronograma.domain.enums.StatusMedicao;
import br.com.obras.shared.exception.RegraNegocioException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Medição de serviço executado em uma fase (UC08 e UC09). O Mestre de Obras afere as quantidades e a
 * medição fica aguardando validação até o Gestor da Obra aprovar ou rejeitar.
 */
@Entity
@Table(name = "medicao")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Medicao {
    private static final int TAMANHO_MAXIMO_SERVICO = 200;
    private static final int TAMANHO_MAXIMO_UNIDADE = 20;
    private static final int TAMANHO_MAXIMO_TEXTO = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fase_id", nullable = false, updatable = false)
    private Fase fase;

    @Column(name = "descricao_servico", nullable = false, length = TAMANHO_MAXIMO_SERVICO)
    private String descricaoServico;

    @Column(nullable = false, length = TAMANHO_MAXIMO_UNIDADE)
    private String unidade;

    @Column(name = "quantidade_executada", nullable = false, precision = 15, scale = 3)
    private BigDecimal quantidadeExecutada;

    @Column(name = "data_afericao", nullable = false, updatable = false)
    private LocalDate dataAfericao;

    @Column(length = TAMANHO_MAXIMO_TEXTO)
    private String observacao;

    @Column(name = "aferidor_id", nullable = false, updatable = false)
    private Long aferidorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private StatusMedicao status;

    @Column(name = "avaliador_id")
    private Long avaliadorId;

    @Column(name = "data_avaliacao")
    private LocalDate dataAvaliacao;

    @Column(name = "motivo_rejeicao", length = TAMANHO_MAXIMO_TEXTO)
    private String motivoRejeicao;

    /** RF-25 e RF-26: registra a aferição com status aguardando validação. */
    Medicao(Fase fase, String descricaoServico, String unidade, BigDecimal quantidadeExecutada,
            LocalDate dataAfericao, String observacao, Long aferidorId) {
        if (aferidorId == null) {
            throw new RegraNegocioException("O responsável pela aferição é obrigatório");
        }
        if (quantidadeExecutada == null || quantidadeExecutada.signum() <= 0) {
            throw new RegraNegocioException("A quantidade executada deve ser maior que zero");
        }
        if (dataAfericao == null) {
            throw new RegraNegocioException("A data da aferição é obrigatória");
        }
        if (dataAfericao.isAfter(LocalDate.now())) {
            throw new RegraNegocioException("A data da aferição não pode estar no futuro");
        }
        this.fase = fase;
        this.descricaoServico = exigirTexto(descricaoServico, "a descrição do serviço", TAMANHO_MAXIMO_SERVICO);
        this.unidade = exigirTexto(unidade, "a unidade", TAMANHO_MAXIMO_UNIDADE);
        this.quantidadeExecutada = quantidadeExecutada;
        this.dataAfericao = dataAfericao;
        this.observacao = textoOpcional(observacao, "a observação");
        this.aferidorId = aferidorId;
        this.status = StatusMedicao.AGUARDANDO_VALIDACAO;
    }

    /** RF-28: aprova a medição pendente, registrando quem aprovou para o acompanhamento financeiro. */
    public void aprovar(Long avaliadorId) {
        registrarAvaliacao(avaliadorId);
        this.status = StatusMedicao.APROVADA;
    }

    /** RF-29: rejeita a medição pendente; o motivo é obrigatório para o Mestre de Obras refazer a aferição. */
    public void rejeitar(Long avaliadorId, String motivo) {
        String motivoValidado = exigirTexto(motivo, "o motivo da rejeição", TAMANHO_MAXIMO_TEXTO);
        registrarAvaliacao(avaliadorId);
        this.motivoRejeicao = motivoValidado;
        this.status = StatusMedicao.REJEITADA;
    }

    public boolean estaPendente() {
        return status == StatusMedicao.AGUARDANDO_VALIDACAO;
    }

    private void registrarAvaliacao(Long avaliadorId) {
        if (!estaPendente()) {
            throw new RegraNegocioException("Só é possível avaliar uma medição aguardando validação (status atual: "
                    + status + ")");
        }
        if (avaliadorId == null) {
            throw new RegraNegocioException("O responsável pela avaliação é obrigatório");
        }
        this.avaliadorId = avaliadorId;
        this.dataAvaliacao = LocalDate.now();
    }

    private static String exigirTexto(String texto, String campo, int tamanhoMaximo) {
        if (texto == null || texto.isBlank()) {
            throw new RegraNegocioException("Informe " + campo);
        }
        String limpo = texto.trim();
        if (limpo.length() > tamanhoMaximo) {
            throw new RegraNegocioException("Use no máximo " + tamanhoMaximo + " caracteres para " + campo);
        }
        return limpo;
    }

    private static String textoOpcional(String texto, String campo) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return exigirTexto(texto, campo, TAMANHO_MAXIMO_TEXTO);
    }
}
