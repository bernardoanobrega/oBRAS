/**
 * Capacete da marca oBRAS (mesmo desenho do logo), nas cores do tema escuro:
 * casco âmbar e aba clara, para aparecer sobre o fundo do sistema.
 */
export default function Capacete(props) {
  return (
    <g {...props}>
      <path d="M22 80 A38 38 0 0 1 98 80 Z" className="fill-brand" />
      <rect x="54" y="45" width="12" height="35" rx="4" className="fill-fundo" opacity="0.22" />
      <rect x="10" y="80" width="100" height="12" rx="6" className="fill-texto" />
    </g>
  );
}
