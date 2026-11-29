import { useEffect, useState } from 'react';
import { Contrast, Moon, Sun } from 'lucide-react';
import { aplicarTema, observarTema, salvarTema, temaInicial } from '../../tema/tema.js';

const FONTE_BASE = 16;
const FONTE_CORPO_BASE = 14;
const FONTE_CORPO_MIN = 12;
const FONTE_MIN = 12;
const FONTE_MAX = 18;

export default function BarraAcessibilidade() {
  const [contraste, setContraste] = useState(false);
  const [fonte, setFonte] = useState(FONTE_BASE);
  const [tema, setTema] = useState(temaInicial);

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

  useEffect(() => {
    aplicarTema(tema);
  }, [tema]);

  useEffect(() => observarTema(setTema), []);

  const alternarTema = () => {
    const proximo = tema === 'escuro' ? 'claro' : 'escuro';
    salvarTema(proximo);
    setTema(proximo);
  };

  const aumentarFonte = () => setFonte((atual) => Math.min(FONTE_MAX, atual + 1));
  const diminuirFonte = () => setFonte((atual) => Math.max(FONTE_MIN, atual - 1));

  return (
    <div className="barra-acessibilidade">
      <div className="wrap">
        <div className="grupo flex-1" role="toolbar" aria-label="Acessibilidade">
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
          <button
            type="button"
            id="btn-tema"
            className="chip ml-auto min-w-6 justify-center"
            aria-label="Tema escuro"
            aria-pressed={tema === 'escuro'}
            title="Tema escuro"
            onClick={alternarTema}
          >
            {tema === 'escuro' ? (
              <Sun size={14} aria-hidden="true" />
            ) : (
              <Moon size={14} aria-hidden="true" />
            )}
          </button>
        </div>
      </div>
    </div>
  );
}
