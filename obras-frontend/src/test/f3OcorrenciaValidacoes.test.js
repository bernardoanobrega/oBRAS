import { describe, expect, it } from 'vitest';
import { estadoDoErro } from '../features/obras/adapters/estadoDoErro.js';
import { dataIsoDeHoje } from '../features/obras/adapters/diarioF3.js';
import {
  HORA_OBRIGATORIA,
  payloadOcorrencia,
  payloadOcorrenciaRapida,
  validarOcorrencia,
  validarOcorrenciaRapida,
} from '../features/obras/adapters/validarOcorrencia.js';

const HOJE = dataIsoDeHoje();

describe('ocorrências e paralisações', () => {
  it('formularioRejeitaCategoriaVazia', () => {
    expect(validarOcorrencia({ categoria: '', descricao: 'Texto' }).erros.categoria).toBe('Selecione uma categoria.');
  });

  it('formularioRejeitaDescricaoVazia', () => {
    expect(validarOcorrencia({ categoria: 'OUTRO', descricao: '  ' }).erros.descricao).toBe(
      'Informe a descrição da ocorrência.',
    );
  });

  it('paralisacaoRejeitaFimMenorQueInicio', () => {
    const resultado = validarOcorrencia({
      categoria: 'OUTRO',
      descricao: 'Teste',
      paralisacao: { inicio: '2026-11-28T10:00', fim: '2026-11-27T10:00' },
    });
    expect(resultado.erros['paralisacao.fim']).toBe('O fim da paralisação não pode ser anterior ao início.');
  });

  it('formularioExigeHoraQuandoDiarioNaoEhDeHoje', () => {
    const resultado = validarOcorrencia({ categoria: 'OUTRO', descricao: 'Teste', data: '2026-11-18', hora: '' });
    expect(resultado.erros.hora).toBe(HORA_OBRIGATORIA);
  });

  it('formularioAceitaSemHoraNoDiarioDeHoje', () => {
    const payload = payloadOcorrencia({ categoria: 'OUTRO', descricao: 'Teste', data: HOJE, hora: '' });
    expect(payload.dataHora).toBeNull();
  });

  it('formularioMontaDataHoraComODiaDoDiario', () => {
    const payload = payloadOcorrencia({ categoria: 'OUTRO', descricao: 'Teste', data: '2026-11-18', hora: '14:05' });
    expect(payload.dataHora).toBe('2026-11-18T14:05');
  });

  it('edicaoSemMexerNaParalisacaoReenviaParalisacao', () => {
    const paralisacao = { inicio: '2026-11-27T08:00', fim: '2026-11-27T12:00' };
    expect(payloadOcorrencia({ categoria: 'OUTRO', descricao: 'Teste', paralisacao }).paralisacao).toEqual(paralisacao);
  });

  it('edicaoEnviaTodosOsCamposNoPut', () => {
    const payload = payloadOcorrencia({
      categoria: 'LOGISTICA',
      descricao: 'Atraso',
      data: '2026-11-18',
      hora: '10:30',
      paralisacao: { inicio: '2026-11-18T10:30', fim: '2026-11-18T12:00' },
    });
    expect(payload).toEqual({
      categoria: 'LOGISTICA',
      descricao: 'Atraso',
      dataHora: '2026-11-18T10:30',
      paralisacao: { inicio: '2026-11-18T10:30', fim: '2026-11-18T12:00' },
    });
    expect(Object.keys(payload)).toEqual(['categoria', 'descricao', 'dataHora', 'paralisacao']);
  });

  it('removerParalisacaoEnviaParalisacaoNula', () => {
    expect(payloadOcorrencia({ categoria: 'OUTRO', descricao: 'Teste' }).paralisacao).toBeNull();
    expect(payloadOcorrencia({ categoria: 'OUTRO', descricao: 'Teste', paralisacao: null }).paralisacao).toBeNull();
  });
});

describe('ocorrência rápida', () => {
  it('abreOcorrenciaRapidaComCategoriaOutro', () => {
    const payload = payloadOcorrenciaRapida({ data: HOJE, descricao: 'Trinca' });
    expect(payload.categoria).toBe('OUTRO');
    expect(payload).not.toHaveProperty('clima');
  });

  it('mantém categoria informada', () => {
    const payload = payloadOcorrenciaRapida({ data: HOJE, descricao: 'Trinca', categoria: 'SEGURANCA' });
    expect(payload.categoria).toBe('SEGURANCA');
  });

  it('exigeDescricaoNaOcorrenciaRapida', () => {
    expect(validarOcorrenciaRapida({ data: HOJE, descricao: '' }).erros.descricao).toBeTruthy();
    expect(() => payloadOcorrenciaRapida({ data: HOJE, descricao: '' })).toThrow('Dados inválidos');
  });

  it('pede clima quando não há diário na data', () => {
    expect(validarOcorrenciaRapida({ data: HOJE, descricao: 'X' }, { requerClima: true }).erros.clima).toBeTruthy();
    expect(payloadOcorrenciaRapida({ data: HOJE, descricao: 'X', clima: 'NUBLADO' }, { requerClima: true }))
      .toMatchObject({ clima: 'NUBLADO', categoria: 'OUTRO' });
  });

  it('não pede clima quando diário existe', () => {
    const validacao = validarOcorrenciaRapida({ data: HOJE, descricao: 'X' }, { requerClima: false });
    expect(validacao.valido).toBe(true);
    expect(validacao.erros.clima).toBeUndefined();
  });

  it('exige hora quando a data não é hoje', () => {
    const validacao = validarOcorrenciaRapida({ data: '2026-11-18', descricao: 'X' });
    expect(validacao.erros.hora).toBe(HORA_OBRIGATORIA);
    expect(() => payloadOcorrenciaRapida({ data: '2026-11-18', descricao: 'X' })).toThrow('Dados inválidos');
  });

  it('junta data e hora na dataHora enviada', () => {
    const payload = payloadOcorrenciaRapida({ data: '2026-11-18', descricao: 'X', hora: '10:30' });
    expect(payload.dataHora).toBe('2026-11-18T10:30');
  });

  it('hoje sem hora não envia dataHora (backend usa agora)', () => {
    const payload = payloadOcorrenciaRapida({ data: HOJE, descricao: 'X', hora: '' });
    expect(payload).not.toHaveProperty('dataHora');
  });
});

describe('erros do backend', () => {
  it('erroDoBackendEhExibido', () => {
    const estado = estadoDoErro({
      response: {
        status: 422,
        data: {
          mensagem: 'Clima é obrigatório quando não existe diário no dia',
          campos: [{ campo: 'clima', mensagem: 'Campo obrigatório' }],
        },
      },
    });
    expect(estado.erroGeral).toBe('Clima é obrigatório quando não existe diário no dia');
    expect(estado.erros).toEqual({ clima: 'Campo obrigatório' });
  });
});
