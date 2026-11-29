package br.com.obras.diario.domain;

import br.com.obras.auditoria.domain.Auditavel;
import br.com.obras.shared.exception.RegraNegocioException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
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

    public void editar(Clima clima, String descricao, Collection<Long> equipePresenteIds) {
        exigirClima(clima);
        this.clima = clima;
        this.descricao = descricao;
        this.equipePresenteIds.clear();
        this.equipePresenteIds.addAll(equipePresenteIds);
    }

    public void excluirLogico() {
        this.excluido = true;
    }

    private static void exigirClima(Clima clima) {
        if (clima == null) {
            throw new RegraNegocioException("Clima do diário é obrigatório");
        }
    }
}
