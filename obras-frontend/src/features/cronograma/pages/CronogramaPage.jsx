import { useParams } from 'react-router-dom';
import PainelCronograma from '../components/PainelCronograma.jsx';

/** 
 * Aba "Cronograma" dentro do painel da obra
 */
export default function CronogramaPage() {
  const { obraId } = useParams();
  return <PainelCronograma key={obraId} obraId={obraId} />;
}
