import Badge from '../../../shared/components/ui/Badge.jsx';
import { situacao } from '../utils/cronograma.js';

/** 
 * Campo com a situação de prazo da fase
 */
export default function SituacaoBadge({ codigo }) {
  const { rotulo, tom } = situacao(codigo);
  return <Badge tom={tom}>{rotulo}</Badge>;
}
