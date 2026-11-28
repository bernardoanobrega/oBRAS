import { Phone, Mail } from 'lucide-react';
import EmptyState from '../../../../shared/components/feedback/EmptyState.jsx';
import { Avatar, Badge, IconButton } from './primitivos.jsx';
import { CARD } from './tokens.js';

/** Equipe técnica e responsáveis. Cortes L46: sem frente de trabalho e sem sub/CREA. */
export default function EquipeResumo({ equipe, acao = null }) {
  const membros = Array.isArray(equipe) ? equipe : [];

  return (
    <section className={`${CARD} p-5`} aria-labelledby="t-equipe">
      <div className="card-cab">
        <div>
          <h3 id="t-equipe" className="text-sm font-semibold text-texto">
            Equipe técnica e responsáveis
          </h3>
          <p className="text-xs text-texto-fraco">
            {membros.length} {membros.length === 1 ? 'profissional alocado' : 'profissionais alocados'}
          </p>
        </div>
        {acao}
      </div>

      {membros.length === 0 ? (
        <div className="mt-4">
          <EmptyState mensagem="Nenhum profissional alocado nesta obra." />
        </div>
      ) : (
        <div className="mt-4 overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="text-[10px] tracking-wider text-texto-fraco">
              <tr>
                <th className="py-2 font-normal">PROFISSIONAL</th>
                <th className="font-normal">CARGO</th>
                <th className="font-normal">SITUAÇÃO</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {membros.map((p) => (
                <tr key={p.usuarioId ?? p.nome} className="h-12">
                  <td>
                    <div className="flex items-center gap-3">
                      <Avatar tom={p.tom}>{p.sigla}</Avatar>
                      <p className="whitespace-nowrap text-texto">{p.nome}</p>
                    </div>
                  </td>
                  <td>
                    <Badge tom={p.tom}>{p.cargo}</Badge>
                  </td>
                  <td className="text-texto">{p.situacao ?? 'Ativa'}</td>
                  <td>
                    <div className="flex justify-end gap-2">
                      <IconButton icon={Phone} label={`Ligar para ${p.nome}`} />
                      <IconButton icon={Mail} label={`Enviar e-mail para ${p.nome}`} />
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
