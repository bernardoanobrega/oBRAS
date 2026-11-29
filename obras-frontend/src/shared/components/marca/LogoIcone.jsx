import Capacete from './Capacete.jsx';

/** Só o capacete do logo, para espaços pequenos (cabeçalho do celular). */
export default function LogoIcone({ className = '' }) {
  return (
    <svg viewBox="6 17 108 100" role="img" aria-label="oBRAS" className={className}>
      <Capacete />
    </svg>
  );
}
