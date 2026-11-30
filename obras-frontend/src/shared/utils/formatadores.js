const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });
const data = new Intl.DateTimeFormat('pt-BR');
const dataHora = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' });
const percentual = new Intl.NumberFormat('pt-BR', {
  minimumFractionDigits: 1,
  maximumFractionDigits: 1,
});
const percentualComSinal = new Intl.NumberFormat('pt-BR', {
  minimumFractionDigits: 1,
  maximumFractionDigits: 1,
  signDisplay: 'exceptZero',
});
const moedaComSinal = new Intl.NumberFormat('pt-BR', {
  style: 'currency',
  currency: 'BRL',
  signDisplay: 'exceptZero',
});

export const formatarMoeda = (v) => (v == null ? '—' : moeda.format(v));
export const formatarMoedaComSinal = (v) => (v == null ? '—' : moedaComSinal.format(v));
export const formatarData = (v) => (v ? data.format(new Date(v)) : '—');
export const formatarPercentual = (v) => (v == null ? '—' : `${percentual.format(v)}%`);
export const formatarPercentualComSinal = (v) =>
  v == null ? '—' : `${percentualComSinal.format(v)}%`;
export const formatarDataHora = (v) => (v ? dataHora.format(new Date(v)) : '—');

function partesIso(v) {
  if (v == null || v === '') return null;
  const [dataIso, horaIso = ''] = String(v).split('T');
  const [ano, mes, dia] = dataIso.split('-');
  if (!ano || !mes || !dia) return null;
  return { data: `${dia}/${mes}/${ano}`, horaIso };
}

export const formatarDataIso = (v) => partesIso(v)?.data ?? '—';

export function formatarDataHoraIso(v) {
  const partes = partesIso(v);
  if (!partes) return '—';
  const [hora, minuto] = partes.horaIso.split(':');
  return hora && minuto ? `${partes.data} · ${hora}:${minuto}` : partes.data;
}

/** Data de hoje no fuso do navegador, em ISO (aaaa-mm-dd), para comparar com as datas da API. */
export function hojeIso(agora = new Date()) {
  const ano = agora.getFullYear();
  const mes = String(agora.getMonth() + 1).padStart(2, '0');
  const dia = String(agora.getDate()).padStart(2, '0');
  return `${ano}-${mes}-${dia}`;
}
