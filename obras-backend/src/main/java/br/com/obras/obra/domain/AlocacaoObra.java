package br.com.obras.obra.domain;

import br.com.obras.shared.exception.RegraNegocioException;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.proxy.HibernateProxy;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "alocacao_obra")
@Getter
@NoArgsConstructor
public class AlocacaoObra {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "obra_id", nullable = false)
    private Obra obra;

    /** Usuário de outro módulo: só o id (ADR-21). A FK continua no banco. */
    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "data_inicio", nullable = false)
    private LocalDate dataInicio;

    @Column(name = "data_fim")
    private LocalDate dataFim;

    /** Cargos de outro módulo: só os ids, na mesma tabela de junção (ADR-21). */
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "alocacao_obra_cargo", joinColumns = @JoinColumn(name = "alocacao_obra_id"))
    @Column(name = "cargo_id", nullable = false)
    private Set<Long> cargoIds = new HashSet<>();

    public static AlocacaoObra criar(Obra obra, Long usuarioId, LocalDate dataInicio, Set<Long> cargoIds) {
        validar(obra, usuarioId, dataInicio, null, cargoIds);
        AlocacaoObra alocacao = new AlocacaoObra();
        alocacao.obra = obra;
        alocacao.usuarioId = usuarioId;
        alocacao.dataInicio = dataInicio;
        alocacao.cargoIds.addAll(cargoIds);
        return alocacao;
    }

    public static AlocacaoObra criarEncerrada(Obra obra, Long usuarioId, LocalDate dataInicio,
                                              LocalDate dataFim, Set<Long> cargoIds) {
        validar(obra, usuarioId, dataInicio, dataFim, cargoIds);
        AlocacaoObra alocacao = criar(obra, usuarioId, dataInicio, cargoIds);
        alocacao.dataFim = dataFim;
        return alocacao;
    }

    public boolean estaAtiva() {
        return dataFim == null;
    }

    public void encerrar(LocalDate dataFim) {
        if (!estaAtiva()) {
            throw new RegraNegocioException("A alocação já está encerrada");
        }
        if (dataFim == null || dataFim.isBefore(dataInicio)) {
            throw new RegraNegocioException("A data de encerramento não pode ser anterior ao início");
        }
        this.dataFim = dataFim;
    }

    public void substituirCargos(Set<Long> cargoIds) {
        if (cargoIds == null || cargoIds.isEmpty()) {
            throw new RegraNegocioException("A alocação exige ao menos um cargo");
        }
        if (cargoIds.stream().anyMatch(Objects::isNull)) {
            throw new RegraNegocioException("A alocação contém cargo inválido");
        }
        this.cargoIds.clear();
        this.cargoIds.addAll(cargoIds);
    }

    private static void validar(Obra obra, Long usuarioId, LocalDate inicio,
                                LocalDate fim, Set<Long> cargos) {
        if (obra == null || usuarioId == null) {
            throw new RegraNegocioException("A alocação exige obra e usuário");
        }
        if (inicio == null) {
            throw new RegraNegocioException("A data de início é obrigatória");
        }
        if (fim != null && fim.isBefore(inicio)) {
            throw new RegraNegocioException("A data de fim não pode ser anterior à data de início");
        }
        if (cargos == null || cargos.isEmpty()) {
            throw new RegraNegocioException("A alocação exige ao menos um cargo");
        }
        if (cargos.stream().anyMatch(Objects::isNull)) {
            throw new RegraNegocioException("A alocação contém cargo inválido");
        }
    }

    /**
     * Igualdade por id: duas alocações são a mesma se têm o mesmo id do banco.
     * Sem id (ainda não salva), só é igual a si mesma. Compara a classe real
     * para que um proxy do Hibernate seja igual à entidade que ele representa.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || classeReal(this) != classeReal(o)) return false;
        Long outroId = ((AlocacaoObra) o).getId();
        return id != null && id.equals(outroId);
    }

    /** Constante por classe: não muda quando o banco atribui o id no INSERT. */
    @Override
    public int hashCode() {
        return classeReal(this).hashCode();
    }

    private static Class<?> classeReal(Object o) {
        return o instanceof HibernateProxy proxy
            ? proxy.getHibernateLazyInitializer().getPersistentClass()
            : o.getClass();
    }
}