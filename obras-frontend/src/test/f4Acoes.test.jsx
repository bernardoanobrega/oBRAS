import { beforeEach, describe, expect, it, vi } from 'vitest';
import React from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { MemoryRouter } from 'react-router-dom';

vi.mock('../shared/auth/usePermissao.js', () => ({ usePermissao: vi.fn() }));

import { usePermissao } from '../shared/auth/usePermissao.js';
import {
  acoesDisponiveis,
  confirmarAcao,
  mensagemErroAcao,
} from '../features/obras/components/ObraAcoesMenu.jsx';
import ObraAcoesMenu from '../features/obras/components/ObraAcoesMenu.jsx';
import {
  estadoAposErro,
  salvarParametros,
} from '../features/obras/components/EditarParametrosModal.jsx';
import {
  ObraFormulario,
  formularioInicial,
} from '../features/obras/components/ObraFormModal.jsx';

const form = {
  nome: 'Edifício Horizon Prime',
  tipologia: 'RESIDENCIAL',
  endereco: 'Rua Augusta, 1000',
  descricao: 'Obra de teste',
  art: '',
  inicioPrevisto: '2026-02-01',
  fimPrevisto: '2027-11-30',
};

function html(elemento) {
  return renderToStaticMarkup(React.createElement(MemoryRouter, null, elemento));
}

describe('ações L47', () => {
  beforeEach(() => {
    usePermissao.mockReturnValue({ pode: () => true });
  });

  it('editarParametrosAtualizaObra', async () => {
    const salvar = vi.fn().mockResolvedValue({ id: 7 });
    const corpo = await salvarParametros(7, { ...form, art: 'ART-2026-01' }, salvar);
    // a ART vai no corpo: o PUT grava o que receber e apagaria a ART se ela faltasse (ADR-20)
    expect(salvar).toHaveBeenCalledWith(7, { ...form, art: 'ART-2026-01' });
    expect(corpo.nome).toBe('Edifício Horizon Prime');
    expect(corpo).not.toHaveProperty('status');

    // sem ART no formulário, o campo vai como null
    const semArt = await salvarParametros(7, form, salvar);
    expect(salvar).toHaveBeenLastCalledWith(7, { ...form, art: null });
    expect(semArt.art).toBeNull();
  });

  it('iniciarSemResponsavelExplicaBloqueio', () => {
    const erro = { response: { status: 422, data: { mensagem: 'Responsável técnico obrigatório.' } } };
    expect(mensagemErroAcao('iniciar', erro)).toBe('Responsável técnico obrigatório.');
    expect(acoesDisponiveis('PLANEJADA')).toEqual(['cancelar']);
    expect(acoesDisponiveis('PLANEJADA', { responsavelId: 42 })).toEqual(['iniciar', 'cancelar']);

    const sem = html(React.createElement(ObraAcoesMenu, { obra: { id: 7, status: 'PLANEJADA' } }));
    expect(sem).toContain('Iniciar obra (responsável técnico obrigatório)');
    expect(sem).toContain('Defina o responsável técnico antes de iniciar a obra.');
    expect(sem).toContain('disabled=""');

    const com = html(React.createElement(ObraAcoesMenu, {
      obra: { id: 7, status: 'PLANEJADA', responsavelId: 42 },
    }));
    expect(com).toContain('Iniciar obra</button>');
    expect(com).not.toContain('disabled=""');
  });

  it('paralisarNaoEncerraEquipeNaUI', () => {
    const markup = html(React.createElement(ObraAcoesMenu, { obra: { id: 7, status: 'EM_ANDAMENTO' } }));
    expect(markup).toContain('Paralisar obra');
    expect(markup).not.toContain('A equipe será encerrada');
  });

  it('concluirPedeConfirmacao', async () => {
    const perguntas = [];
    const resultado = await confirmarAcao('concluir', async (pedido) => {
      perguntas.push(pedido);
      return false;
    });
    expect(resultado).toBe(false);
    expect(perguntas[0].mensagem).toMatch(/equipe será encerrada/i);
    expect(perguntas[0].textoConfirmar).toBe('Concluir obra');
  });

  it('cancelarPedeConfirmacaoComoAcaoPerigosa', async () => {
    const perguntas = [];
    const resultado = await confirmarAcao('cancelar', async (pedido) => {
      perguntas.push(pedido);
      return true;
    });
    expect(resultado).toBe(true);
    expect(perguntas[0].mensagem).toMatch(/equipe será encerrada/i);
    expect(perguntas[0].perigo).toBe(true);
  });

  it('acaoSemPerguntaSegueDireto', async () => {
    const confirmar = vi.fn();
    expect(await confirmarAcao('paralisar', confirmar)).toBe(true);
    expect(confirmar).not.toHaveBeenCalled();
  });

  it('acaoSemPermissaoNaoAparece', () => {
    usePermissao.mockReturnValue({ pode: () => false });
    const sem = html(React.createElement(ObraAcoesMenu, { obra: { id: 7, status: 'PLANEJADA' } }));
    expect(sem).not.toContain('Editar Parâmetros');
    expect(sem).not.toContain('Nova Ocorrência');

    usePermissao.mockReturnValue({ pode: () => true });
    const com = html(React.createElement(ObraAcoesMenu, { obra: { id: 7, status: 'PLANEJADA' } }));
    expect(com).toContain('Editar Parâmetros');
    expect(com).toContain('Nova Ocorrência');
  });

  it('erro422EhExibido', () => {
    const erro = {
      response: {
        status: 422,
        data: { mensagem: 'Dados inválidos.', campos: [{ campo: 'nome', mensagem: 'Obrigatório' }] },
      },
    };
    const estado = estadoAposErro(formularioInicial(null), erro);
    expect(estado.manterAberto).toBe(true);
    expect(estado.erros.nome).toBe('Obrigatório');
    const markup = renderToStaticMarkup(React.createElement(ObraFormulario, estado));
    expect(markup).toContain('role="alert"');
    expect(markup).toContain('Dados inválidos.');
    expect(markup).toContain('Obrigatório');
  });
});
