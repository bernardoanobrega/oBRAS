const CHAVE = 'obras.tema';
const PADRAO = 'claro';

function eTema(valor) {
  return valor === 'claro' || valor === 'escuro';
}

export function temaInicial() {
  if (typeof window === 'undefined') return PADRAO;
  try {
    const salvo = window.localStorage.getItem(CHAVE);
    return eTema(salvo) ? salvo : PADRAO;
  } catch {
    return PADRAO;
  }
}

export function aplicarTema(tema) {
  if (typeof document === 'undefined') return;
  document.documentElement.dataset.tema = tema;
}

export function salvarTema(tema) {
  if (typeof window === 'undefined') return;
  try {
    window.localStorage.setItem(CHAVE, tema);
  } catch {}
}

export function observarTema(callback) {
  if (typeof window === 'undefined') return () => {};
  const aoArmazenar = (evento) => {
    if (evento.key !== CHAVE) return;
    callback(temaInicial());
  };
  window.addEventListener('storage', aoArmazenar);
  return () => window.removeEventListener('storage', aoArmazenar);
}
