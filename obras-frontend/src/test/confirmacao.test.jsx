// @vitest-environment jsdom
import { act, cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import { ConfirmacaoProvider, useConfirmar } from '../shared/components/feedback/Confirmacao.jsx';
import ConfirmDialog from '../shared/components/ui/ConfirmDialog.jsx';

afterEach(cleanup);

/** Guarda o `confirmar` do provider para o teste chamar como uma tela chamaria. */
function Capturar({ guardar }) {
  guardar(useConfirmar());
  return null;
}

function montar() {
  let confirmar;
  render(
    <ConfirmacaoProvider>
      <Capturar guardar={(fn) => { confirmar = fn; }} />
    </ConfirmacaoProvider>,
  );
  return () => confirmar;
}

const PEDIDO = {
  titulo: 'Cancelar fase?',
  mensagem: 'A fase F-01 será cancelada.',
  textoConfirmar: 'Cancelar fase',
  perigo: true,
};

describe('ConfirmDialog', () => {
  it('mostra título, mensagem e botões com o verbo da ação, sem "OK"', () => {
    render(<ConfirmDialog aberto {...PEDIDO} onConfirmar={() => {}} onVoltar={() => {}} />);
    expect(screen.getByRole('dialog', { name: 'Cancelar fase?' })).toBeTruthy();
    expect(screen.getByText('A fase F-01 será cancelada.')).toBeTruthy();
    expect(screen.getByRole('button', { name: 'Cancelar fase' })).toBeTruthy();
    expect(screen.getByRole('button', { name: 'Voltar' })).toBeTruthy();
    expect(screen.queryByRole('button', { name: 'OK' })).toBeNull();
  });

  it('acaoPerigosaUsaBotaoVermelho', () => {
    render(<ConfirmDialog aberto {...PEDIDO} onConfirmar={() => {}} onVoltar={() => {}} />);
    expect(screen.getByRole('button', { name: 'Cancelar fase' }).className).toContain('bg-perigo-forte');
  });

  it('fechadoNaoRenderizaNada', () => {
    render(<ConfirmDialog aberto={false} {...PEDIDO} onConfirmar={() => {}} onVoltar={() => {}} />);
    expect(screen.queryByRole('dialog')).toBeNull();
  });
});

describe('useConfirmar', () => {
  it('confirmarResolveTrue', async () => {
    const pegar = montar();
    let promessa;
    act(() => { promessa = pegar()(PEDIDO); });
    fireEvent.click(screen.getByRole('button', { name: 'Cancelar fase' }));
    await expect(promessa).resolves.toBe(true);
    expect(screen.queryByRole('dialog')).toBeNull();
  });

  it('voltarResolveFalse', async () => {
    const pegar = montar();
    let promessa;
    act(() => { promessa = pegar()(PEDIDO); });
    fireEvent.click(screen.getByRole('button', { name: 'Voltar' }));
    await expect(promessa).resolves.toBe(false);
  });

  it('escResolveFalse', async () => {
    const pegar = montar();
    let promessa;
    act(() => { promessa = pegar()(PEDIDO); });
    fireEvent.keyDown(screen.getByRole('dialog'), { key: 'Escape' });
    await expect(promessa).resolves.toBe(false);
  });

  it('semProviderFalhaComMensagemClara', async () => {
    let confirmar;
    render(<Capturar guardar={(fn) => { confirmar = fn; }} />);
    await expect(confirmar(PEDIDO)).rejects.toThrow('ConfirmacaoProvider');
  });
});
