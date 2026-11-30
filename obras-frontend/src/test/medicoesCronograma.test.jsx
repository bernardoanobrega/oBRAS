// @vitest-environment jsdom
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';

vi.mock('../features/cronograma/api/cronogramaApi.js', () => ({
  listarMedicoes: vi.fn(),
  aprovarMedicao: vi.fn(),
  rejeitarMedicao: vi.fn(),
}));

import {
  aprovarMedicao,
  listarMedicoes,
  rejeitarMedicao,
} from '../features/cronograma/api/cronogramaApi.js';
import MedicoesCronograma from '../features/cronograma/components/MedicoesCronograma.jsx';
import { ConfirmacaoProvider } from '../shared/components/feedback/Confirmacao.jsx';

const PENDENTE = {
  id: 1,
  faseId: 9,
  faseCodigo: 'F-01',
  faseNome: 'Alvenaria',
  descricaoServico: 'Alvenaria de vedação',
  unidade: 'm²',
  quantidadeExecutada: 120.5,
  dataAfericao: '2026-11-20',
  observacao: null,
  status: 'AGUARDANDO_VALIDACAO',
  dataAvaliacao: null,
  motivoRejeicao: null,
};

const REJEITADA = {
  ...PENDENTE,
  id: 2,
  descricaoServico: 'Reboco interno',
  status: 'REJEITADA',
  dataAvaliacao: '2026-11-21',
  motivoRejeicao: 'Quantidade acima do executado',
};

// o "Aprovar" pede confirmação pelo ConfirmDialog (ADR-24), que vem do provider
const renderizar = (props = {}) =>
  render(
    <ConfirmacaoProvider>
      <MedicoesCronograma
        obraId={4}
        versao={0}
        podeRegistrar
        podeAvaliar
        onRegistrar={vi.fn()}
        {...props}
      />
    </ConfirmacaoProvider>,
  );

afterEach(() => {
  cleanup();
  vi.clearAllMocks();
  vi.restoreAllMocks();
});

describe('MedicoesCronograma', () => {
  it('dado medições da obra, então mostra quantidade, status e motivo da rejeição', async () => {
    listarMedicoes.mockResolvedValue([PENDENTE, REJEITADA]);

    renderizar();

    expect(await screen.findByText('Alvenaria de vedação')).toBeTruthy();
    expect(screen.getAllByText('120,5 m²')).toHaveLength(2);
    expect(screen.getByText('1 aguardando validação')).toBeTruthy();
    expect(screen.getByText(/Quantidade acima do executado/)).toBeTruthy();
  });

  it('dado o filtro Rejeitadas, então esconde as pendentes', async () => {
    listarMedicoes.mockResolvedValue([PENDENTE, REJEITADA]);
    renderizar();
    await screen.findByText('Alvenaria de vedação');

    fireEvent.click(screen.getByRole('button', { name: 'Rejeitadas' }));

    expect(screen.queryByText('Alvenaria de vedação')).toBeNull();
    expect(screen.getByText('Reboco interno')).toBeTruthy();
  });

  it('dado um clique em Aprovar e a confirmação, então aprova e recarrega a lista', async () => {
    listarMedicoes.mockResolvedValue([PENDENTE]);
    aprovarMedicao.mockResolvedValue({ ...PENDENTE, status: 'APROVADA' });
    renderizar();

    fireEvent.click(await screen.findByRole('button', { name: 'Aprovar' }));
    const dialogo = await screen.findByRole('dialog', { name: 'Aprovar medição?' });
    fireEvent.click(within(dialogo).getByRole('button', { name: 'Aprovar medição' }));

    await waitFor(() => expect(aprovarMedicao).toHaveBeenCalledWith(4, 1));
    await waitFor(() => expect(listarMedicoes).toHaveBeenCalledTimes(2));
  });

  it('dado um clique em Aprovar e Voltar na confirmação, então não aprova', async () => {
    listarMedicoes.mockResolvedValue([PENDENTE]);
    renderizar();

    fireEvent.click(await screen.findByRole('button', { name: 'Aprovar' }));
    fireEvent.click(await screen.findByRole('button', { name: 'Voltar' }));

    await waitFor(() => expect(screen.queryByRole('dialog', { name: 'Aprovar medição?' })).toBeNull());
    expect(aprovarMedicao).not.toHaveBeenCalled();
  });

  it('dado a rejeição com motivo, então envia o motivo ao backend', async () => {
    listarMedicoes.mockResolvedValue([PENDENTE]);
    rejeitarMedicao.mockResolvedValue({ ...PENDENTE, status: 'REJEITADA' });
    renderizar();

    fireEvent.click(await screen.findByRole('button', { name: 'Rejeitar' }));
    fireEvent.change(screen.getByLabelText('Motivo da rejeição'), {
      target: { value: 'Medida errada' },
    });
    fireEvent.click(screen.getByRole('button', { name: 'Rejeitar medição' }));

    await waitFor(() =>
      expect(rejeitarMedicao).toHaveBeenCalledWith(4, 1, { motivo: 'Medida errada' }),
    );
  });

  it('dado um usuário sem permissão de aprovar, então não mostra Aprovar nem Rejeitar', async () => {
    listarMedicoes.mockResolvedValue([PENDENTE]);

    renderizar({ podeAvaliar: false, podeRegistrar: false });

    await screen.findByText('Alvenaria de vedação');
    expect(screen.queryByRole('button', { name: 'Aprovar' })).toBeNull();
    expect(screen.queryByRole('button', { name: 'Registrar medição' })).toBeNull();
  });
});
