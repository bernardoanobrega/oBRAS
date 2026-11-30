import { useEffect, useState } from 'react';
import Button from '../../../../shared/components/ui/Button.jsx';
import Input from '../../../../shared/components/ui/Input.jsx';
import Modal from '../../../../shared/components/ui/Modal.jsx';
import TextArea from '../../../../shared/components/ui/TextArea.jsx';
import { estadoDoErro } from '../../adapters/estadoDoErro.js';
import { CLIMAS, temDiarioParaData } from '../../adapters/diarioFormulario.js';
import { CATEGORIAS, payloadOcorrenciaRapida, validarOcorrenciaRapida } from '../../adapters/validarOcorrencia.js';
import ErroFormulario from './ErroFormulario.jsx';
import { hojeIso } from '../../../../shared/utils/formatadores.js';

const CAMPO = 'min-h-[44px] w-full rounded-lg border bg-fundo px-3 text-sm text-texto outline-none md:min-h-[36px]';

export default function OcorrenciaRapidaModal({ aberto = false, data, resumos = [], onFechar, onSalvar, onSalvo }) {
  const [form, setForm] = useState(() => ({
    data: data || hojeIso(),
    descricao: '',
    categoria: '',
    clima: '',
    hora: '',
  }));
  const [erros, setErros] = useState({});
  const [erroGeral, setErroGeral] = useState(null);
  const [enviando, setEnviando] = useState(false);
  const requerClima = !temDiarioParaData(resumos, form.data);
  // ADR-18: fora de hoje, "agora" cairia em outro dia, então a hora real é obrigatória
  const requerHora = String(form.data).slice(0, 10) !== hojeIso();

  useEffect(() => {
    if (!aberto) return;
    setForm({ data: data || hojeIso(), descricao: '', categoria: '', clima: '', hora: '' });
    setErros({});
    setErroGeral(null);
  }, [aberto, data]);

  async function enviar(evento) {
    evento.preventDefault();
    const validacao = validarOcorrenciaRapida(form, { requerClima });
    if (!validacao.valido) {
      setErros(validacao.erros);
      setErroGeral(null);
      return;
    }
    setEnviando(true);
    setErros({});
    setErroGeral(null);
    try {
      await onSalvar(payloadOcorrenciaRapida(form, { requerClima }));
      onSalvo?.();
    } catch (err) {
      const estado = estadoDoErro(err);
      setErros(estado.erros);
      setErroGeral(estado.erroGeral);
    } finally {
      setEnviando(false);
    }
  }

  return (
    <Modal aberto={aberto} titulo="Nova ocorrência" onFechar={onFechar}>
      <form onSubmit={enviar} noValidate className="grid grid-cols-1 gap-3">
        <Input
          label="Data"
          id="rapida-data"
          name="data"
          type="date"
          value={form.data}
          erro={erros.data}
          onChange={(e) => setForm((atual) => ({ ...atual, data: e.target.value }))}
        />
        <div>
          <label htmlFor="rapida-categoria" className="mb-1 block text-sm font-medium text-texto">Categoria (opcional)</label>
          <select
            id="rapida-categoria"
            name="categoria"
            value={form.categoria}
            onChange={(e) => setForm((atual) => ({ ...atual, categoria: e.target.value }))}
            className={CAMPO}
          >
            <option value="">Padrão: Outro</option>
            {Object.entries(CATEGORIAS).map(([valor, rotulo]) => (
              <option key={valor} value={valor}>{rotulo}</option>
            ))}
          </select>
        </div>
        {requerClima && (
          <div>
            <label htmlFor="rapida-clima" className="mb-1 block text-sm font-medium text-texto">Clima *</label>
            <select
              id="rapida-clima"
              name="clima"
              value={form.clima}
              onChange={(e) => setForm((atual) => ({ ...atual, clima: e.target.value }))}
              className={`${CAMPO} ${erros.clima ? 'border-perigo' : 'border-borda-forte'}`}
            >
              <option value="">Selecione...</option>
              {Object.entries(CLIMAS).map(([valor, rotulo]) => (
                <option key={valor} value={valor}>{rotulo}</option>
              ))}
            </select>
            {erros.clima && <p className="mt-1 text-xs text-perigo">{erros.clima}</p>}
          </div>
        )}
        <Input
          label={requerHora ? 'Hora *' : 'Hora (opcional, padrão: agora)'}
          id="rapida-hora"
          name="hora"
          type="time"
          value={form.hora}
          erro={erros.hora ?? erros.dataHora}
          onChange={(e) => setForm((atual) => ({ ...atual, hora: e.target.value }))}
        />
        <TextArea
          label="Descrição *"
          id="rapida-descricao"
          name="descricao"
          value={form.descricao}
          maxLength={2000}
          rows={3}
          erro={erros.descricao}
          onChange={(e) => setForm((atual) => ({ ...atual, descricao: e.target.value }))}
        />
        <ErroFormulario erroGeral={erroGeral} />
        <footer className="flex flex-wrap justify-end gap-2">
          <Button type="button" variante="secundario" onClick={onFechar}>Cancelar</Button>
          <Button type="submit" disabled={enviando}>{enviando ? 'Salvando...' : 'Registrar ocorrência'}</Button>
        </footer>
      </form>
    </Modal>
  );
}
