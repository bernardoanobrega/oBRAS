package br.com.obras.diario.domain;

import br.com.obras.auditoria.domain.AcaoAuditoria;
import br.com.obras.auditoria.domain.Auditavel;
import br.com.obras.auditoria.domain.RegistroAuditoria;
import br.com.obras.shared.exception.RegraNegocioException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "ocorrencia")
@Getter
@NoArgsConstructor
public class Ocorrencia {
    @Id
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "id")
    private Auditavel auditavel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registro_diario_id", nullable = false)
    private RegistroDiario registroDiario;

    /** Autor: alocação do módulo obra, só o id (ADR-21). A FK continua no banco. */
    @Column(name = "alocacao_obra_id", nullable = false)
    private Long alocacaoObraId;

    /** Lock otimista (ADR-23): o Hibernate soma 1 a cada UPDATE e recusa gravar sobre uma versão velha. */
    @Version
    @Column(name = "versao", nullable = false)
    private Long versao;

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    @Enumerated(EnumType.STRING)
    @Column(name = "categoria", nullable = false, length = 15)
    private CategoriaOcorrencia categoria;

    @Column(name = "descricao", nullable = false, length = 2000)
    private String descricao;

    @OneToOne(mappedBy = "ocorrencia", fetch = FetchType.LAZY)
    private Paralisacao paralisacao;

    @OneToMany(mappedBy = "ocorrencia", fetch = FetchType.LAZY)
    private List<RegistroFotografico> fotos = new ArrayList<>();

    public static Ocorrencia criar(
        Auditavel auditavel,
        RegistroDiario registroDiario,
        Long alocacaoObraId,
        LocalDateTime dataHora,
        CategoriaOcorrencia categoria,
        String descricao,
        LocalDateTime agora
    ) {
        if (registroDiario == null) {
            throw new RegraNegocioException("Ocorrência precisa estar vinculada a um diário");
        }
        if (alocacaoObraId == null) {
            throw new RegraNegocioException("Autor da ocorrência é obrigatório");
        }
        exigirCategoria(categoria);
        exigirDescricao(descricao);
        LocalDateTime momento = dataHora == null ? agora : dataHora;
        exigirMesmoDiaDoDiario(registroDiario, momento);
        Ocorrencia o = new Ocorrencia();
        o.auditavel = auditavel;
        o.registroDiario = registroDiario;
        o.alocacaoObraId = alocacaoObraId;
        o.dataHora = momento;
        o.categoria = categoria;
        o.descricao = descricao;
        return o;
    }

    /**
     * Edita a ocorrência e devolve o registro de auditoria com os campos que mudaram (ADR-25).
     * A paralisação mora em outra tabela e é trocada pelo service; ele avisa se ela mudou.
     */
    public RegistroAuditoria editar(
        LocalDateTime dataHora,
        CategoriaOcorrencia categoria,
        String descricao,
        boolean paralisacaoAlterada,
        Long usuarioId,
        LocalDateTime agora
    ) {
        exigirCategoria(categoria);
        exigirDescricao(descricao);
        LocalDateTime momento = dataHora == null ? this.dataHora : dataHora;
        exigirMesmoDiaDoDiario(this.registroDiario, momento);

        List<String> alterados = new ArrayList<>();
        if (!Objects.equals(this.dataHora, momento)) alterados.add("dataHora");
        if (this.categoria != categoria) alterados.add("categoria");
        if (!Objects.equals(this.descricao, descricao)) alterados.add("descricao");
        if (paralisacaoAlterada) alterados.add("paralisacao");

        this.dataHora = momento;
        this.categoria = categoria;
        this.descricao = descricao;
        return auditavel.registrar(AcaoAuditoria.EDICAO, usuarioId, DetalheAuditoria.campos(alterados), agora);
    }

    /** Exclusão lógica: marca o auditável da ocorrência e devolve o registro EXCLUSAO. */
    public RegistroAuditoria excluir(Long usuarioId, LocalDateTime agora) {
        auditavel.excluir();
        return auditavel.registrar(AcaoAuditoria.EXCLUSAO, usuarioId, null, agora);
    }

    /**
     * ADR-18: a ocorrência pertence ao diário de um dia, então a data dela é a
     * desse dia. Sem padrão especial: se a dataHora não vier, vale "agora" (do Clock, ADR-26), e no
     * diário de um dia passado isso é recusado; quem registra atrasado informa o horário.
     */
    private static void exigirMesmoDiaDoDiario(RegistroDiario diario, LocalDateTime momento) {
        if (!momento.toLocalDate().equals(diario.getData())) {
            throw new RegraNegocioException("A ocorrência deve ser do mesmo dia do diário");
        }
    }

    public void definirParalisacao(Paralisacao paralisacao) {
        this.paralisacao = paralisacao;
    }

    private static void exigirCategoria(CategoriaOcorrencia categoria) {
        if (categoria == null) {
            throw new RegraNegocioException("Categoria da ocorrência é obrigatória");
        }
    }

    private static void exigirDescricao(String descricao) {
        if (descricao == null || descricao.isBlank()) {
            throw new RegraNegocioException("Descrição da ocorrência é obrigatória");
        }
    }
}
