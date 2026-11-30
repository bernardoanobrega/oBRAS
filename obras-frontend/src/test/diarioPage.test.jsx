import { beforeEach, describe, expect, it, vi } from 'vitest';
import { renderToStaticMarkup } from 'react-dom/server';
import { MemoryRouter, Routes, Route } from 'react-router-dom';

vi.mock('../shared/auth/usePermissao.js', () => ({
  usePermissao: vi.fn(),
}));

vi.mock('../features/obras/api/useDiario.js', () => ({
  useDiario: vi.fn(),
}));

import { usePermissao } from '../shared/auth/usePermissao.js';
import { useDiario } from '../features/obras/api/useDiario.js';
import DiarioPage, {
  excluirComConfirmacao,
  excluirDiarioComConfirmacao,
  excluirFotoComConfirmacao,
} from '../features/obras/pages/DiarioPage.jsx';
import MuralFotos from '../features/obras/components/MuralFotos.jsx';
import { fotosDoDiario } from '../features/obras/adapters/adaptadoresFoto.js';
import DiarioFormModal from '../features/obras/components/diario/DiarioFormModal.jsx';

describe('excluir diário', () => {
  const DIARIO_29 = { id: 9, data: '2026-11-29', clima: 'CHUVA_FRACA', ocorrencias: [{ id: 1 }, { id: 2 }] };
  const modal = (props = {}) =>
    renderToStaticMarkup(
      <DiarioFormModal aberto obraId="2" diario={DIARIO_29} onFechar={() => {}} onSalvar={async () => {}}
                       onExcluir={async () => {}} {...props} />,
    );

  it('voltarNaoChamaApi', async () => {
    const excluir = vi.fn();
    expect(await excluirDiarioComConfirmacao(DIARIO_29, { confirmar: async () => false, excluir })).toBe(false);
    expect(excluir).not.toHaveBeenCalled();
  });

  it('confirmadoExcluiODiarioDoModal', async () => {
    const excluir = vi.fn(async () => {});
    expect(await excluirDiarioComConfirmacao(DIARIO_29, { confirmar: async () => true, excluir })).toBe(true);
    expect(excluir).toHaveBeenCalledWith(DIARIO_29);
  });

  it('pedidoCitaDataOcorrenciasEAuditoria', async () => {
    const confirmar = vi.fn(async () => false);
    await excluirDiarioComConfirmacao(DIARIO_29, { confirmar, excluir: vi.fn() });
    const pedido = confirmar.mock.calls[0][0];
    expect(pedido).toMatchObject({ titulo: 'Excluir diário de 29/11/2026?', textoConfirmar: 'Excluir diário', perigo: true });
    expect(pedido.mensagem).toContain('As 2 ocorrências');
    expect(pedido.mensagem).toMatch(/auditoria/);
    expect(pedido.mensagem).toMatch(/data fica livre/);
  });

  it('edicaoMostraExcluirParaQuemPode', () => {
    usePermissao.mockReturnValue({ pode: () => true, carregando: false });
    expect(modal()).toContain('Excluir diário');
  });

  it('semPermissaoDeExcluirNaoMostraBotao', () => {
    usePermissao.mockReturnValue({ pode: (_m, acao) => acao !== 'EXCLUIR', carregando: false });
    expect(modal()).not.toContain('Excluir diário');
  });

  it('novoDiarioNaoMostraExcluir', () => {
    usePermissao.mockReturnValue({ pode: () => true, carregando: false });
    expect(modal({ diario: null })).not.toContain('Excluir diário');
  });
});

describe('excluir foto', () => {
  const FOTO = { id: 42, legenda: 'Fachada norte' };
  const OCORRENCIAS = [{ id: 4, descricao: 'Trinca', fotos: [FOTO] }];
  const mural = (props = {}) =>
    renderToStaticMarkup(<MuralFotos obraId="2" fotos={fotosDoDiario(OCORRENCIAS)} onExcluirFoto={() => {}} {...props} />);

  it('voltarNaoChamaApi', async () => {
    const excluir = vi.fn();
    expect(await excluirFotoComConfirmacao(FOTO, { confirmar: async () => false, excluir })).toBe(false);
    expect(excluir).not.toHaveBeenCalled();
  });

  it('confirmadoExcluiAFotoCertaComPedidoPerigoso', async () => {
    const confirmar = vi.fn(async () => true);
    const excluir = vi.fn(async () => {});
    expect(await excluirFotoComConfirmacao(FOTO, { confirmar, excluir })).toBe(true);
    expect(excluir).toHaveBeenCalledWith(FOTO);
    const pedido = confirmar.mock.calls[0][0];
    expect(pedido).toMatchObject({ titulo: 'Excluir foto?', textoConfirmar: 'Excluir foto', perigo: true });
    expect(pedido.mensagem).toContain('Fachada norte');
  });

  it('muralMostraXComRotuloDaFotoParaQuemPodeExcluir', () => {
    usePermissao.mockReturnValue({ pode: () => true, carregando: false });
    const html = mural();
    expect(html).toContain('aria-label="Excluir foto: Fachada norte"');
  });

  it('muralOcultaXSemPermissaoDeExcluir', () => {
    usePermissao.mockReturnValue({ pode: (_m, acao) => acao !== 'EXCLUIR', carregando: false });
    expect(mural()).not.toContain('Excluir foto');
  });

  it('muralSemAcaoDeExcluirNaoMostraX', () => {
    usePermissao.mockReturnValue({ pode: () => true, carregando: false });
    expect(mural({ onExcluirFoto: undefined })).not.toContain('Excluir foto');
  });
});

describe('excluirComConfirmacao', () => {
  const OCORRENCIA = { id: 4, descricao: 'Atraso na entrega de cimento' };

  it('voltarNaoChamaApi', async () => {
    const confirmar = vi.fn(async () => false);
    const excluir = vi.fn();
    expect(await excluirComConfirmacao(OCORRENCIA, { confirmar, excluir })).toBe(false);
    expect(excluir).not.toHaveBeenCalled();
  });

  it('confirmadoExcluiAOcorrenciaCerta', async () => {
    const excluir = vi.fn(async () => {});
    expect(await excluirComConfirmacao(OCORRENCIA, { confirmar: async () => true, excluir })).toBe(true);
    expect(excluir).toHaveBeenCalledWith(OCORRENCIA);
  });

  it('pedidoEhPerigosoECitaDescricaoEFotos', async () => {
    const confirmar = vi.fn(async () => false);
    await excluirComConfirmacao(OCORRENCIA, { confirmar, excluir: vi.fn() });
    const pedido = confirmar.mock.calls[0][0];
    expect(pedido.perigo).toBe(true);
    expect(pedido.textoConfirmar).toBe('Excluir ocorrência');
    expect(pedido.mensagem).toContain('Atraso na entrega de cimento');
    expect(pedido.mensagem).toMatch(/fotos/);
  });
});

const RESUMOS = [
  { id: 3, data: '2026-11-18', clima: 'ENSOLARADO', descricao: 'Diário real', totalOcorrencias: 1 },
];

const DIARIO = {
  id: 3,
  obraId: 2,
  data: '2026-11-18',
  clima: 'ENSOLARADO',
  descricao: 'Diário real',
  equipePresente: [
    { alocacaoId: 7, usuarioId: 70, nome: 'Ana' },
    { alocacaoId: 8, usuarioId: 80, nome: 'Bruno' },
  ],
  ocorrencias: [
    {
      id: 4,
      diarioId: 3,
      categoria: 'LOGISTICA',
      descricao: 'Ocorrência real',
      dataHora: '2026-11-18T10:30:00',
      autor: { alocacaoId: 7, usuarioId: 70, nome: 'Ana' },
      paralisacao: null,
      fotos: [{ id: 6, ocorrenciaId: 4, nomeArquivo: 'foto.png', legenda: 'Foto real', dataEnvio: '2026-11-18T10:31:00' }],
    },
  ],
};

function renderPagina() {
  return renderToStaticMarkup(
    <MemoryRouter initialEntries={['/obras/2/diario']}>
      <Routes>
        <Route path="/obras/:obraId/diario" element={<DiarioPage />} />
      </Routes>
    </MemoryRouter>,
  );
}

beforeEach(() => {
  usePermissao.mockReturnValue({ pode: () => true, carregando: false });
  useDiario.mockReturnValue({
    resumos: RESUMOS,
    diario: DIARIO,
    selecionadoId: 3,
    carregando: false,
    erro: null,
    recarregar: vi.fn(),
    selecionarDiario: vi.fn(),
  });
});

describe('DiarioPage', () => {
  it('usa obraId nos hooks', () => {
    renderPagina();
    expect(usePermissao).toHaveBeenCalledWith('2');
    expect(useDiario).toHaveBeenCalledWith('2');
  });

  it('renderiza diário, ocorrência e foto reais', () => {
    const html = renderPagina();
    expect(html).toContain('UC21 · RF-25, RF-26');
    expect(html).toContain('18/11/2026');
    expect(html).toContain('Ensolarado');
    expect(html).toContain('Ocorrência real');
    expect(html).toContain('Foto real');
    expect(html).toContain('2 na equipe');
    expect(html).toContain('Presentes: Ana, Bruno');
    expect(html).not.toContain('SIMULADO');
  });

  it('mostra permissão de edição quando pode criar', () => {
    expect(renderPagina()).toContain('Permissão de edição');
  });

  it('mostra somente leitura sem permissão de criar', () => {
    usePermissao.mockReturnValue({
      pode: (modulo, acao) => modulo === 'DETALHES_OBRA' && acao === 'VISUALIZAR',
      carregando: false,
    });
    expect(renderPagina()).toContain('Somente leitura');
  });

  it('mostra spinner durante carregamento', () => {
    useDiario.mockReturnValue({
      resumos: [],
      diario: null,
      selecionadoId: null,
      carregando: true,
      erro: null,
      recarregar: vi.fn(),
      selecionarDiario: vi.fn(),
    });
    expect(renderPagina()).toContain('aria-label="Carregando"');
  });

  it('mostra estado vazio sem diários', () => {
    useDiario.mockReturnValue({
      resumos: [],
      diario: null,
      selecionadoId: null,
      carregando: false,
      erro: null,
      recarregar: vi.fn(),
      selecionarDiario: vi.fn(),
    });
    const html = renderPagina();
    expect(html).toContain('Nenhum diário registrado para esta obra.');
    expect(html).toContain('Sem diário registrado para esta obra.');
  });

  it('mostra erro com repetição para 500', () => {
    useDiario.mockReturnValue({
      resumos: [],
      diario: null,
      selecionadoId: null,
      carregando: false,
      erro: { response: { status: 500, data: { mensagem: 'Erro interno. Tente novamente.' } } },
      recarregar: vi.fn(),
      selecionarDiario: vi.fn(),
    });
    const html = renderPagina();
    expect(html).toContain('Erro interno. Tente novamente.');
    expect(html).toContain('Tentar novamente');
  });

  it('não oferece repetição para 403', () => {
    useDiario.mockReturnValue({
      resumos: [],
      diario: null,
      selecionadoId: null,
      carregando: false,
      erro: { response: { status: 403, data: { mensagem: 'Sem acesso.' } } },
      recarregar: vi.fn(),
      selecionarDiario: vi.fn(),
    });
    const html = renderPagina();
    expect(html).toContain('Você não tem permissão para visualizar o diário desta obra.');
    expect(html).not.toContain('Tentar novamente');
  });
});
