import { useEffect, useLayoutEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { MoreVertical } from 'lucide-react';

const DISTANCIA_DO_BOTAO = 4;
const MARGEM_DA_TELA = 8;

/**
 * Menu de cada linha da linha do tempo
 */
export default function FaseAcoesMenu({ descricaoFase, acoes }) {
  const [aberto, setAberto] = useState(false);
  const [posicao, setPosicao] = useState(null);
  const botao = useRef(null);
  const menu = useRef(null);

  useLayoutEffect(() => {
    if (!aberto) {
      setPosicao(null);
      return;
    }
    const ancora = botao.current.getBoundingClientRect();
    const { offsetHeight: altura, offsetWidth: largura } = menu.current;
    const cabeAbaixo = ancora.bottom + DISTANCIA_DO_BOTAO + altura <= window.innerHeight;
    setPosicao({
      top: cabeAbaixo
        ? ancora.bottom + DISTANCIA_DO_BOTAO
        : ancora.top - altura - DISTANCIA_DO_BOTAO,
      left: Math.max(MARGEM_DA_TELA, ancora.right - largura),
    });
  }, [aberto]);

  useEffect(() => {
    if (!aberto) return undefined;
    const fechar = () => setAberto(false);
    const fecharAoClicarFora = (e) => {
      const clicouNoMenu = menu.current?.contains(e.target) || botao.current?.contains(e.target);
      if (!clicouNoMenu) fechar();
    };
    const fecharComEsc = (e) => e.key === 'Escape' && fechar();
    document.addEventListener('mousedown', fecharAoClicarFora);
    document.addEventListener('keydown', fecharComEsc);
    window.addEventListener('scroll', fechar, true);
    window.addEventListener('resize', fechar);
    return () => {
      document.removeEventListener('mousedown', fecharAoClicarFora);
      document.removeEventListener('keydown', fecharComEsc);
      window.removeEventListener('scroll', fechar, true);
      window.removeEventListener('resize', fechar);
    };
  }, [aberto]);

  if (acoes.length === 0) return null;

  return (
    <>
      <button
        ref={botao}
        type="button"
        aria-label={`Ações da fase ${descricaoFase}`}
        aria-haspopup="menu"
        aria-expanded={aberto}
        onClick={() => setAberto((a) => !a)}
        className="flex h-11 w-11 items-center justify-center rounded-lg text-texto-suave hover:bg-superficie-alta md:h-8 md:w-8"
      >
        <MoreVertical size={16} />
      </button>
      {aberto &&
        createPortal(
          <ul
            ref={menu}
            role="menu"
            style={{
              position: 'fixed',
              top: posicao?.top ?? 0,
              left: posicao?.left ?? 0,
              visibility: posicao ? 'visible' : 'hidden',
            }}
            className="z-50 w-52 overflow-hidden rounded-lg border border-borda bg-superficie py-1 text-left shadow-lg"
          >
            {acoes.map(({ rotulo, aoClicar, desabilitada, dica }) => (
              <li key={rotulo} role="none">
                <button
                  type="button"
                  role="menuitem"
                  disabled={desabilitada}
                  title={dica}
                  onClick={() => {
                    setAberto(false);
                    aoClicar();
                  }}
                  className="block min-h-[44px] w-full px-4 text-left text-sm text-texto hover:bg-superficie-alta disabled:cursor-not-allowed disabled:text-texto-fraco md:min-h-[36px]"
                >
                  {rotulo}
                </button>
              </li>
            ))}
          </ul>,
          document.body,
        )}
    </>
  );
}
