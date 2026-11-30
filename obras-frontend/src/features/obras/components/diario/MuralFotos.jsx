import { X } from 'lucide-react';
import Can from '../../../../shared/auth/Can.jsx';
import EmptyState from '../../../../shared/components/feedback/EmptyState.jsx';
import FotoReal from '../detalhe/FotoReal.jsx';
import { fotosDeOcorrencias, fotoParaExibir, legendaEfetiva } from '../../adapters/adaptadoresFoto.js';
import { CARD } from '../detalhe/tokens.js';

// sempre visível (no celular não há hover); 44px de área de toque no mobile, 36px no desktop
const BOTAO_EXCLUIR =
  'absolute right-2 top-2 grid size-11 place-items-center rounded-full border border-borda bg-fundo/80 text-texto shadow-sm transition hover:bg-perigo-forte hover:text-brand-contraste md:size-9';

export default function MuralFotos({ obraId, ocorrencias = [], onExcluirFoto }) {
  const fotos = fotosDeOcorrencias(ocorrencias).filter(fotoParaExibir);

  return (
    <section className={`${CARD} p-5`}>
      <header className="flex items-start justify-between gap-3">
        <div>
          <h3 className="text-sm font-semibold text-texto">Mural de evidências fotográficas</h3>
          <p className="text-xs text-texto-fraco">{fotos.length} fotos de ocorrências</p>
        </div>
      </header>
      {fotos.length === 0 ? (
        <div className="mt-4">
          <EmptyState mensagem="Sem fotos registradas neste diário." />
        </div>
      ) : (
        <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {fotos.map((foto) => {
            const legenda = legendaEfetiva(foto.legenda, foto.descricaoOcorrencia);
            return (
              <div key={foto.id} className="relative min-w-0">
                <FotoReal obraId={obraId} foto={{ ...foto, legenda }} className="aspect-[4/3]" />
                <span className="sr-only">Ocorrência {foto.ocorrenciaId}</span>
                {onExcluirFoto && (
                  <Can modulo="DETALHES_OBRA" acao="EXCLUIR" obraId={obraId}>
                    <button
                      type="button"
                      className={BOTAO_EXCLUIR}
                      aria-label={legenda ? `Excluir foto: ${legenda}` : 'Excluir foto'}
                      title="Excluir foto"
                      onClick={() => onExcluirFoto({ ...foto, legenda })}
                    >
                      <X size={16} aria-hidden="true" />
                    </button>
                  </Can>
                )}
              </div>
            );
          })}
        </div>
      )}
    </section>
  );
}
