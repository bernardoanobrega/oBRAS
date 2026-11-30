import { createContext, useCallback, useContext, useRef, useState } from 'react';
import ConfirmDialog from '../ui/ConfirmDialog.jsx';

const ConfirmacaoContext = createContext(null);

/**
 * Um só ConfirmDialog para o app inteiro. `confirmar(opcoes)` abre o diálogo e devolve
 * uma Promise que resolve `true` (confirmou) ou `false` (voltou, Esc ou clique fora).
 * Assim cada tela troca `if (!window.confirm(msg))` por `if (!(await confirmar({...})))`.
 */
export function ConfirmacaoProvider({ children }) {
  const [pedido, setPedido] = useState(null);
  const resolver = useRef(null);

  const confirmar = useCallback((opcoes) => {
    // um pedido novo encerra o anterior como "não confirmado"
    resolver.current?.(false);
    return new Promise((resolve) => {
      resolver.current = resolve;
      setPedido(opcoes ?? {});
    });
  }, []);

  const responder = useCallback((resposta) => {
    resolver.current?.(resposta);
    resolver.current = null;
    setPedido(null);
  }, []);

  return (
    <ConfirmacaoContext.Provider value={confirmar}>
      {children}
      <ConfirmDialog
        aberto={pedido != null}
        titulo={pedido?.titulo}
        mensagem={pedido?.mensagem}
        textoConfirmar={pedido?.textoConfirmar}
        textoVoltar={pedido?.textoVoltar}
        perigo={pedido?.perigo}
        onConfirmar={() => responder(true)}
        onVoltar={() => responder(false)}
      />
    </ConfirmacaoContext.Provider>
  );
}

function semProvider() {
  return Promise.reject(new Error('useConfirmar precisa do ConfirmacaoProvider (src/app/App.jsx).'));
}

/** Devolve a função `confirmar(opcoes) => Promise<boolean>`. */
export function useConfirmar() {
  return useContext(ConfirmacaoContext) ?? semProvider;
}
