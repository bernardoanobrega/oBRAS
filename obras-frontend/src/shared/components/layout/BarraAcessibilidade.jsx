import { useEffect, useState } from 'react';
import { Contrast } from 'lucide-react';

const FONTE_BASE = 16;
const FONTE_CORPO_BASE = 14;
const FONTE_CORPO_MIN = 12;
const FONTE_MIN = 12;
const FONTE_MAX = 18;

export default function BarraAcessibilidade() {
  const [contraste, setContraste] = useState(false);
  const [fonte, setFonte] = useState(FONTE_BASE);

  useEffect(() => {
    const contrasteAnterior = document.body.classList.contains('contraste');
    const fonteAnterior = document.documentElement.style.fontSize;
    const fonteCorpoAnterior = document.body.style.fontSize;

    return () => {
      document.body.classList.toggle('contraste', contrasteAnterior);
      document.documentElement.style.fontSize = fonteAnterior;
      document.body.style.fontSize = fonteCorpoAnterior;
    };
  }, []);

  useEffect(() => {
    document.body.classList.toggle('contraste', contraste);
  }, [contraste]);

  useEffect(() => {
    document.documentElement.style.fontSize = `${fonte}px`;
    document.body.style.fontSize = `${Math.max(FONTE_CORPO_MIN, fonte - (FONTE_BASE - FONTE_CORPO_BASE))}px`;
  }, [fonte]);

  const aumentarFonte = () => setFonte((atual) => Math.min(FONTE_MAX, atual + 1));
  const diminuirFonte = () => setFonte((atual) => Math.max(FONTE_MIN, atual - 1));

  return (
    <div className="barra-acessibilidade">
      <div className="wrap">
        <div className="grupo" role="toolbar" aria-label="Acessibilidade">
          <button
            type="button"
            id="btn-contraste"
            className="chip"
            aria-pressed={contraste}
            onClick={() => setContraste((atual) => !atual)}
          >
            <Contrast size={14} aria-hidden="true" />
            Contraste
          </button>
          <button type="button" className="chip" aria-label="Aumentar fonte" onClick={aumentarFonte}>A+</button>
          <button type="button" className="chip" aria-label="Diminuir fonte" onClick={diminuirFonte}>A−</button>
        </div>
      </div>
    </div>
  );
}
