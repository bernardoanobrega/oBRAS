const TONS = {
  brand: 'bg-brand',
  sucesso: 'bg-sucesso',
  perigo: 'bg-perigo',
  info: 'bg-info',
};

const LIMITE_VISUAL = 100;

/** Barra horizontal de 0 a 100%; valores acima de 100% enchem a barra. */
export default function BarraProgresso({ percentual, tom = 'sucesso', rotulo }) {
  const largura = Math.min(Math.max(Number(percentual) || 0, 0), LIMITE_VISUAL);
  return (
    <div
      role="progressbar"
      aria-label={rotulo}
      aria-valuemin={0}
      aria-valuemax={LIMITE_VISUAL}
      aria-valuenow={largura}
      className="h-1.5 w-full overflow-hidden rounded-full bg-superficie-alta"
    >
      <div className={`h-full rounded-full ${TONS[tom]}`} style={{ width: `${largura}%` }} />
    </div>
  );
}
