package br.com.obras.cronograma.service;

import br.com.obras.cronograma.domain.AvancoFisico;
import br.com.obras.cronograma.domain.Cronograma;
import br.com.obras.cronograma.domain.Fase;
import br.com.obras.cronograma.domain.Medicao;
import br.com.obras.cronograma.domain.enums.StatusMedicao;
import br.com.obras.cronograma.dto.AvancoFisicoDto;
import br.com.obras.cronograma.dto.ConcluirFaseDto;
import br.com.obras.cronograma.dto.CronogramaDto;
import br.com.obras.cronograma.dto.CronogramaResumoDto;
import br.com.obras.cronograma.dto.FaseDto;
import br.com.obras.cronograma.dto.MedicaoDto;
import br.com.obras.cronograma.dto.NovaMedicaoDto;
import br.com.obras.cronograma.dto.NovaFaseDto;
import br.com.obras.cronograma.dto.NovoAvancoFisicoDto;
import br.com.obras.cronograma.dto.RejeitarMedicaoDto;
import br.com.obras.cronograma.repository.CronogramaRepository;
import br.com.obras.shared.exception.RecursoNaoEncontradoException;
import br.com.obras.shared.exception.RegraNegocioException;
import br.com.obras.shared.security.AcaoPermissao;
import br.com.obras.shared.security.AutorizacaoPort;
import br.com.obras.shared.security.ModuloSistema;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class CronogramaService {
    private final CronogramaRepository cronogramas;
    private final AutorizacaoPort autorizacao;

    public CronogramaService(CronogramaRepository cronogramas, AutorizacaoPort autorizacao) {
        this.cronogramas = cronogramas;
        this.autorizacao = autorizacao;
    }

    /** 
     * Cria o cronograma da obra
     */
    @Transactional
    public CronogramaDto criar(Long obraId) {
        if (cronogramas.existsByObraId(obraId)) {
            throw new RegraNegocioException("Esta obra já possui cronograma");
        }
        Cronograma cronograma = cronogramas.save(Cronograma.criar(obraId));
        return CronogramaDto.de(cronograma, LocalDate.now());
    }

    /** 
     * Painel do cronograma: indicadores e linha do tempo das fases 
     */
    @Transactional(readOnly = true)
    public CronogramaDto buscarPorObra(Long obraId) {
        return CronogramaDto.de(obterPorObra(obraId), LocalDate.now());
    }

    /** Cronograma da obra, se existir (dashboard multi-obras, RF-09). */
    @Transactional(readOnly = true)
    public Optional<CronogramaDto> buscarPorObraOpcional(Long obraId) {
        return cronogramas.findByObraId(obraId).map(cronograma -> CronogramaDto.de(cronograma, LocalDate.now()));
    }

    /** 
     * Cronogramas das obras em que o usuário pode visualizar o módulo Cronograma
     */
    @Transactional(readOnly = true)
    public List<CronogramaResumoDto> listarVisiveis(Long usuarioId) {
        return cronogramas.findAllByOrderByObraIdAsc().stream()
                .filter(cronograma -> autorizacao.possuiPermissao(usuarioId, cronograma.getObraId(),
                        ModuloSistema.CRONOGRAMA, AcaoPermissao.VISUALIZAR))
                .map(CronogramaResumoDto::de)
                .toList();
    }

    @Transactional
    public CronogramaDto cancelar(Long obraId) {
        Cronograma cronograma = obterPorObra(obraId);
        cronograma.cancelarCronograma();
        return CronogramaDto.de(cronograma, LocalDate.now());
    }

    @Transactional
    public FaseDto adicionarFase(Long obraId, NovaFaseDto dto) {
        Fase fase = obterPorObra(obraId).adicionarFase(dto.nome(), dto.descricao(), dto.ordem(),
                dto.inicioPrevisto(), dto.fimPrevisto());
        cronogramas.flush();
        return FaseDto.de(fase, LocalDate.now());
    }

    @Transactional
    public void removerFase(Long obraId, Long faseId) {
        obterPorObra(obraId).removerFase(faseId);
    }

    @Transactional
    public FaseDto cancelarFase(Long obraId, Long faseId) {
        Fase fase = obterPorObra(obraId).buscarFase(faseId);
        fase.cancelarFase();
        return FaseDto.de(fase, LocalDate.now());
    }

    /** 
     * Registra o avanço físico acumulado
     */
    @Transactional
    public AvancoFisicoDto registrarAvanco(Long obraId, Long faseId, NovoAvancoFisicoDto dto, Long usuarioId) {
        Fase fase = obterPorObra(obraId).buscarFase(faseId);
        AvancoFisico avanco = fase.registrarAvanco(dto.percentualAcumulado().doubleValue(), dto.observacao(),
                usuarioId);
        cronogramas.flush();
        return AvancoFisicoDto.de(avanco);
    }

    @Transactional(readOnly = true)
    public List<AvancoFisicoDto> listarAvancos(Long obraId, Long faseId) {
        return obterPorObra(obraId).buscarFase(faseId).getAvancos().stream()
                .map(AvancoFisicoDto::de)
                .toList();
    }

    @Transactional
    public FaseDto concluirFase(Long obraId, Long faseId, ConcluirFaseDto dto) {
        Fase fase = obterPorObra(obraId).buscarFase(faseId);
        fase.concluir(dto.dataConclusao());
        return FaseDto.de(fase, LocalDate.now());
    }

    /** 
     * Fases atrasadas na data de referência, em ordem 
     */
    @Transactional(readOnly = true)
    public List<FaseDto> listarFasesAtrasadas(Long obraId, LocalDate dataReferencia) {
        LocalDate referencia = dataReferencia == null ? LocalDate.now() : dataReferencia;
        return obterPorObra(obraId).identificarFasesAtrasadas(referencia).stream()
                .map(fase -> FaseDto.de(fase, referencia))
                .toList();
    }

    /** UC08 (RF-25, RF-26): o Mestre de Obras afere as quantidades executadas na fase. */
    @Transactional
    public MedicaoDto aferirMedicao(Long obraId, Long faseId, NovaMedicaoDto dto, Long usuarioId) {
        Fase fase = obterPorObra(obraId).buscarFase(faseId);
        Medicao medicao = fase.aferirMedicao(dto.descricaoServico(), dto.unidade(), dto.quantidadeExecutada(),
                dto.dataAfericao(), dto.observacao(), usuarioId);
        cronogramas.flush();
        return MedicaoDto.de(medicao);
    }

    /** UC09 (RF-27): medições da obra, mais recentes primeiro; status nulo lista todas. */
    @Transactional(readOnly = true)
    public List<MedicaoDto> listarMedicoes(Long obraId, StatusMedicao status) {
        return obterPorObra(obraId).listarMedicoes().stream()
                .filter(medicao -> status == null || medicao.getStatus() == status)
                .map(MedicaoDto::de)
                .toList();
    }

    /** UC09 (RF-28): o Gestor da Obra aprova a medição pendente. */
    @Transactional
    public MedicaoDto aprovarMedicao(Long obraId, Long medicaoId, Long usuarioId) {
        Medicao medicao = obterPorObra(obraId).buscarMedicao(medicaoId);
        medicao.aprovar(usuarioId);
        return MedicaoDto.de(medicao);
    }

    /** UC09 (RF-29): o Gestor da Obra rejeita a medição pendente, informando o motivo. */
    @Transactional
    public MedicaoDto rejeitarMedicao(Long obraId, Long medicaoId, RejeitarMedicaoDto dto, Long usuarioId) {
        Medicao medicao = obterPorObra(obraId).buscarMedicao(medicaoId);
        medicao.rejeitar(usuarioId, dto.motivo());
        return MedicaoDto.de(medicao);
    }

    private Cronograma obterPorObra(Long obraId) {
        return cronogramas.findByObraId(obraId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cronograma da obra", obraId));
    }
}
