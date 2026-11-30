import { useId } from 'react';
import { X } from 'lucide-react';
import Can from '../../../shared/auth/Can.jsx';
import EmptyState from '../../../shared/components/feedback/EmptyState.jsx';
import FotoReal from './detalhe/FotoReal.jsx';
import { CARD } from './detalhe/tokens.js';

// sempre visível (no celular não há hover); 44px de área de toque no mobile, 36px no desktop
const BOTAO_EXCLUIR =
  'absolute right-2 top-2 grid size-11 place-items-center rounded-full border border-borda bg-fundo/80 text-texto shadow-sm transition hover:bg-perigo-forte hover:text-brand-contraste md:size-9';

/**
 * Mural de evidências fotográficas, usado no painel e no diário.
 * Recebe as fotos já prontas para exibir (o diário usa fotosDoDiario).
 * - destaque: a primeira foto aparece grande (painel).
 * - onExcluirFoto: mostra o X de excluir para quem tem DETALHES_OBRA:EXCLUIR (diário).
 */
export default function MuralFotos({ obraId, fotos = [], destaque = false, onExcluirFoto }) {
  const tituloId = useId();
  const itens = Array.isArray(fotos) ? fotos : [];
  const [primeira, ...demais] = itens;

  const cartao = (foto, className) => (
    <div key={foto.id ?? foto.nomeArquivo} className="relative min-w-0">
      <FotoReal obraId={obraId} foto={foto} className={className} />
      {foto.ocorrenciaId != null && <span className="sr-only">Ocorrência {foto.ocorrenciaId}</span>}
      {onExcluirFoto && (
        <Can modulo="DETALHES_OBRA" acao="EXCLUIR" obraId={obraId}>
          <button
            type="button"
            className={BOTAO_EXCLUIR}
            aria-label={foto.legenda ? `Excluir foto: ${foto.legenda}` : 'Excluir foto'}
            title="Excluir foto"
            onClick={() => onExcluirFoto(foto)}
          >
            <X size={16} aria-hidden="true" />
          </button>
        </Can>
      )}
    </div>
  );

  return (
    <section className={`${CARD} p-5`} aria-labelledby={tituloId}>
      <header className="flex items-start justify-between gap-3">
        <div>
          <h3 id={tituloId} className="text-sm font-semibold text-texto">
            Mural de evidências fotográficas
          </h3>
          <p className="text-xs text-texto-fraco">{itens.length} fotos de ocorrências</p>
        </div>
      </header>

      {itens.length === 0 ? (
        <div className="mt-4">
          <EmptyState mensagem="Sem fotos registradas neste diário." />
        </div>
      ) : destaque ? (
        <>
          <div className="mt-4">{cartao(primeira, 'aspect-[1408/768]')}</div>
          {demais.length > 0 && (
            <div className="mt-4 grid grid-cols-2 gap-4">{demais.map((foto) => cartao(foto))}</div>
          )}
        </>
      ) : (
        <div className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {itens.map((foto) => cartao(foto, 'aspect-[4/3]'))}
        </div>
      )}
    </section>
  );
}
