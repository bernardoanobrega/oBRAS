package br.com.obras.diario.domain;

import br.com.obras.auditoria.domain.AcaoAuditoria;
import br.com.obras.auditoria.domain.Auditavel;
import br.com.obras.auditoria.domain.RegistroAuditoria;
import br.com.obras.shared.exception.RegraNegocioException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "registro_diario")
@Getter
@NoArgsConstructor
public class RegistroDiario {
    @Id
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "id")
    private Auditavel auditavel;

    /** Obra de outro módulo: só o id (ADR-21). A FK continua no banco. */
    @Column(name = "obra_id", nullable = false)
    private Long obraId;

    /** Lock otimista (ADR-23): o Hibernate soma 1 a cada UPDATE e recusa gravar sobre uma versão velha. */
    @Version
    @Column(name = "versao", nullable = false)
    private Long versao;

    @Column(name = "data", nullable = false)
    private LocalDate data;

    @Enumerated(EnumType.STRING)
    @Column(name = "clima", nullable = false, length = 15)
    private Clima clima;

    @Column(name = "descricao", length = 2000)
    private String descricao;

    @Column(name = "excluido", nullable = false)
    private boolean excluido;

    /** Alocações (módulo obra) presentes no dia: só os ids, na mesma tabela de junção (ADR-21). */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "registro_diario_equipe", joinColumns = @JoinColumn(name = "registro_diario_id"))
    @Column(name = "alocacao_obra_id", nullable = false)
    private Set<Long> equipePresenteIds = new HashSet<>();

    public static RegistroDiario criar(
        Auditavel auditavel,
        Long obraId,
        LocalDate data,
        Clima clima,
        String descricao,
        Collection<Long> equipePresenteIds
    ) {
        if (data == null) {
            throw new RegraNegocioException("Data do diário é obrigatória");
        }
        exigirClima(clima);
        RegistroDiario d = new RegistroDiario();
        d.auditavel = auditavel;
        d.obraId = obraId;
        d.data = data;
        d.clima = clima;
        d.descricao = descricao;
        d.excluido = false;
        d.equipePresenteIds.addAll(equipePresenteIds);
        return d;
    }

    /** Edita o diário e devolve o registro de auditoria com os campos que mudaram (ADR-25). */
    public RegistroAuditoria editar(
        Clima clima,
        String descricao,
        Collection<Long> equipePresenteIds,
        Long usuarioId,
        LocalDateTime agora
    ) {
        exigirClima(clima);
        List<String> alterados = new ArrayList<>();
        if (this.clima != clima) alterados.add("clima");
        if (!Objects.equals(this.descricao, descricao)) alterados.add("descricao");
        if (!this.equipePresenteIds.equals(new HashSet<>(equipePresenteIds))) alterados.add("equipePresente");

        this.clima = clima;
        this.descricao = descricao;
        this.equipePresenteIds.clear();
        this.equipePresenteIds.addAll(equipePresenteIds);
        return auditavel.registrar(AcaoAuditoria.EDICAO, usuarioId, DetalheAuditoria.campos(alterados), agora);
    }

    /**
     * Exclusão lógica: marca o diário e o auditável dele e devolve o registro EXCLUSAO.
     * A coluna {@code excluido} do diário existe para o índice único da RN-07 (V4).
     */
    public RegistroAuditoria excluir(Long usuarioId, LocalDateTime agora) {
        auditavel.excluir();
        this.excluido = true;
        return auditavel.registrar(AcaoAuditoria.EXCLUSAO, usuarioId, null, agora);
    }

    private static void exigirClima(Clima clima) {
        if (clima == null) {
            throw new RegraNegocioException("Clima do diário é obrigatório");
        }
    }
}
