// @vitest-environment jsdom
import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';

vi.mock('../features/dashboard/api/dashboardApi.js', () => ({
  buscarDashboard: vi.fn(),
  detalharAlerta: vi.fn(),
}));

import { buscarDashboard, detalharAlerta } from '../features/dashboard/api/dashboardApi.js';
import DashboardPage from '../features/dashboard/pages/DashboardPage.jsx';

const OBRA = {
  obraId: 1,
  nome: 'Residencial Teste',
  status: 'EM_ANDAMENTO',
  totalOrcado: 1000,
  totalRealizado: 1200,
  percentualExecutado: 120,
  saudeFinanceira: 'CRITICA',
  avancoFisico: 18.3,
  avancoPlanejado: 39.7,
  desvioPrazoDias: 14,
  fasesAtrasadas: 2,
  situacao: 'CRITICA',
  quantidadeAlertas: 1,
};

const ALERTA = {
  tipo: 'ORCAMENTO_ESTOURADO',
  nivel: 'CRITICO',
  titulo: 'Orçamento estourado',
  mensagem: 'O custo realizado passou do valor orçado.',
  obraId: 1,
  obraNome: 'Residencial Teste',
};

const DASHBOARD = {
  resumo: {
    totalObras: 1,
    obrasAtivas: 1,
    totalOrcado: 1000,
    totalRealizado: 1200,
    percentualExecutado: 120,
    avancoFisicoMedio: 18.3,
    alertasCriticos: 1,
    alertasAtencao: 0,
  },
  obras: [OBRA],
  alertas: [ALERTA],
};

const renderizar = () =>
  render(
    <MemoryRouter>
      <DashboardPage />
    </MemoryRouter>,
  );

afterEach(() => {
  cleanup();
  vi.clearAllMocks();
});

describe('DashboardPage', () => {
  it('dado o dashboard carregado, então mostra a obra, o resumo e o alerta', async () => {
    buscarDashboard.mockResolvedValue(DASHBOARD);

    renderizar();

    expect(await screen.findByText('Residencial Teste', { selector: 'a' })).toBeTruthy();
    expect(screen.getByText('Obras ativas')).toBeTruthy();
    expect(screen.getByText('Orçamento estourado')).toBeTruthy();
    expect(screen.getByText('+14 dias')).toBeTruthy();
  });

  it('dado um clique no alerta, então abre o detalhe com os itens que o geraram', async () => {
    buscarDashboard.mockResolvedValue(DASHBOARD);
    detalharAlerta.mockResolvedValue({
      alerta: ALERTA,
      obra: OBRA,
      itens: [
        {
          titulo: '01.01 — Fundação',
          valores: [{ rotulo: 'Orçado', tipo: 'MOEDA', valor: '1000.00', unidade: null }],
        },
      ],
    });
    renderizar();

    fireEvent.click(await screen.findByRole('button', { name: /Orçamento estourado/ }));

    expect(await screen.findByText('01.01 — Fundação')).toBeTruthy();
    expect(detalharAlerta).toHaveBeenCalledWith(1, 'ORCAMENTO_ESTOURADO', expect.anything());
    expect(screen.getByRole('link', { name: 'Abrir na obra' }).getAttribute('href')).toBe(
      '/obras/1/orcamento',
    );
  });

  it('dado um clique na linha da obra, então abre o resumo daquela obra', async () => {
    buscarDashboard.mockResolvedValue(DASHBOARD);
    render(
      <MemoryRouter initialEntries={['/dashboard']}>
        <Routes>
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/obras/:obraId/resumo" element={<p>Resumo da obra aberto</p>} />
        </Routes>
      </MemoryRouter>,
    );

    fireEvent.click(await screen.findByText('+14 dias', { selector: 'td' }));

    expect(await screen.findByText('Resumo da obra aberto')).toBeTruthy();
  });

  it('dado nenhuma obra cadastrada, então mostra o estado vazio', async () => {
    buscarDashboard.mockResolvedValue({ ...DASHBOARD, obras: [], alertas: [] });

    renderizar();

    expect(await screen.findByText(/Nenhuma obra cadastrada/)).toBeTruthy();
  });

  it('dado falha na consulta, então mostra o erro', async () => {
    buscarDashboard.mockRejectedValue(new Error('falhou'));

    renderizar();

    expect(await screen.findByRole('alert')).toBeTruthy();
  });
});
