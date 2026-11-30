import { beforeEach, describe, expect, it, vi } from 'vitest';
import { renderToStaticMarkup } from 'react-dom/server';
import { MemoryRouter, Route, Routes } from 'react-router-dom';

vi.mock('../shared/auth/usePermissao.js', () => ({ usePermissao: vi.fn() }));
vi.mock('../features/obras/api/useDiario.js', () => ({ useDiario: vi.fn() }));

import { usePermissao } from '../shared/auth/usePermissao.js';
import { useDiario } from '../features/obras/api/useDiario.js';
import DiarioPage from '../features/obras/pages/DiarioPage.jsx';
import DiarioFormModal from '../features/obras/components/diario/DiarioFormModal.jsx';
import DiarioLista from '../features/obras/components/diario/DiarioLista.jsx';
import ErroFormulario from '../features/obras/components/diario/ErroFormulario.jsx';
import MuralFotos from '../features/obras/components/MuralFotos.jsx';
import { fotosDoDiario } from '../features/obras/adapters/adaptadoresFoto.js';
import OcorrenciaFormModal from '../features/obras/components/diario/OcorrenciaFormModal.jsx';
import OcorrenciaList from '../features/obras/components/diario/OcorrenciaList.jsx';
import OcorrenciaRapidaModal from '../features/obras/components/diario/OcorrenciaRapidaModal.jsx';

const RESUMOS = [
  { id: 3, data: '2026-11-18', clima: 'ENSOLARADO', descricao: 'Diário real', totalOcorrencias: 1 },
];

const OCORRENCIA = {
  id: 4,
  categoria: 'LOGISTICA',
  descricao: 'Ocorrência real',
  dataHora: '2026-11-18T10:30:00',
  autor: { alocacaoId: 11, usuarioId: 7, nome: 'Ana' },
  paralisacao: { inicio: '2026-11-18T10:30:00', fim: '2026-11-18T12:00:00' },
  fotos: [{ id: 6, ocorrenciaId: 4, nomeArquivo: 'foto.png', legenda: 'Foto real', dataEnvio: '2026-11-18T10:31:00' }],
};

const DIARIO = {
  id: 3,
  obraId: 2,
  data: '2026-11-18',
  clima: 'ENSOLARADO',
  descricao: 'Diário real',
  equipePresente: [{ alocacaoId: 11, usuarioId: 7, nome: 'Ana' }],
  ocorrencias: [OCORRENCIA],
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

describe('tela do diário', () => {
  it('listaDiariosMostraDataClima', () => {
    const html = renderToStaticMarkup(<DiarioLista resumos={RESUMOS} selecionadoId={3} />);
    expect(html).toContain('18/11/2026');
    expect(html).toContain('Ensolarado');
  });

  it('listaVaziaMostraEmptyState', () => {
    const html = renderToStaticMarkup(<DiarioLista resumos={[]} />);
    expect(html).toContain('Nenhum diário registrado para esta obra.');
  });

  it('edicaoCarregaValores', () => {
    const html = renderToStaticMarkup(
      <DiarioFormModal aberto diario={DIARIO} obraId="2" onFechar={() => {}} onSalvar={async () => {}} />,
    );
    expect(html).toContain('Editar diário');
    expect(html).toContain('value="2026-11-18"');
    expect(html).toContain('Ensolarado');
    expect(html).toContain('Diário real');
  });

  it('semPermissaoOcultaCriarEditar', () => {
    usePermissao.mockReturnValue({ pode: () => false, carregando: false });
    const html = renderPagina();
    expect(html).not.toContain('Novo diário');
    expect(html).not.toContain('Editar diário');
    expect(html).not.toContain('Nova ocorrência');
    expect(html).toContain('Somente leitura');
  });

  it('layoutNaoUsaTabelaFixaEmMobile', () => {
    const html = renderPagina();
    expect(html).not.toContain('<table');
    expect(html).toContain('flex-col');
    expect(html).toContain('md:grid');
  });

  it('diarioMobileFirst', () => {
    const html = renderPagina();
    expect(html).not.toContain('<table');
    expect(html).toContain('grid-cols-1');
    expect(html).toContain('min-h-[44px]');
    expect(html).toContain('18/11/2026');
  });
});

describe('ocorrências na tela', () => {
  it('listaOcorrenciasMostraCategoriaEDescricao', () => {
    const html = renderToStaticMarkup(
      <OcorrenciaList obraId="2" ocorrencias={[OCORRENCIA]} onEditar={() => {}} onExcluir={() => {}} />,
    );
    expect(html).toContain('Logística');
    expect(html).toContain('Ocorrência real');
  });

  it('semPermissaoOcultaAcoes', () => {
    usePermissao.mockReturnValue({ pode: () => false, carregando: false });
    const html = renderToStaticMarkup(<OcorrenciaList obraId="2" ocorrencias={[OCORRENCIA]} />);
    expect(html).not.toContain('Anexar foto');
    expect(html).not.toContain('Editar');
    expect(html).not.toContain('Excluir');
  });

  it('edicaoCarregaOcorrencia', () => {
    const html = renderToStaticMarkup(
      <OcorrenciaFormModal aberto ocorrencia={OCORRENCIA} onFechar={() => {}} onSalvar={async () => {}} />,
    );
    expect(html).toContain('Editar ocorrência');
    expect(html).toContain('Ocorrência real');
    expect(html).toContain('value="10:30"');
    expect(html).toContain('type="time"');
    expect(html).not.toContain('Data e hora');
    expect(html).toContain('Logística');
  });

  it('edicaoForaDeHojeExigeHora', () => {
    const html = renderToStaticMarkup(
      <OcorrenciaFormModal
        aberto
        ocorrencia={OCORRENCIA}
        dataDiario="2026-11-18"
        onFechar={() => {}}
        onSalvar={async () => {}}
      />,
    );
    expect(html).toContain('Hora *');
  });

  it('erroDoBackendEhExibido', () => {
    const html = renderToStaticMarkup(<ErroFormulario erroGeral="Clima é obrigatório quando não existe diário no dia" />);
    expect(html).toContain('role="alert"');
    expect(html).toContain('Clima é obrigatório quando não existe diário no dia');
  });
});

describe('botão de ocorrência na página (auditoria L39)', () => {
  const contar = (html) => (html.match(/>Nova ocorrência</g) ?? []).length;

  it('umSoNovaOcorrenciaComDiarioSelecionado', () => {
    const html = renderPagina();
    expect(contar(html)).toBe(1);
    expect(html).not.toContain('Ocorrência rápida');
  });

  it('novaOcorrenciaFicaNoCardDeOcorrenciasERespeitaPermissao', () => {
    const html = renderPagina();
    const card = html.match(/<section[^>]*aria-labelledby="t-ocorrencias-diario"[\s\S]*?<\/section>/)?.[0] ?? '';
    expect(card).toContain('Registro de ocorrências e imprevistos');
    expect(contar(card)).toBe(1);
    // o topo do diário fica só com o que é do diário inteiro
    expect(html.slice(0, html.indexOf('t-ocorrencias-diario'))).not.toMatch(/>Nova ocorrência</);

    usePermissao.mockReturnValue({ pode: () => false, carregando: false });
    expect(contar(renderPagina())).toBe(0);
  });

  it('umSoNovaOcorrenciaSemDiario', () => {
    useDiario.mockReturnValue({
      resumos: [], diario: null, selecionadoId: null, carregando: false, erro: null,
      recarregar: vi.fn(), selecionarDiario: vi.fn(),
    });
    const html = renderPagina();
    // sem diário, o mesmo botão abre a ocorrência rápida (cria o diário de hoje)
    expect(contar(html)).toBe(1);
    expect(html).not.toContain('Ocorrência rápida');
  });
});

describe('ocorrência rápida', () => {
  it('abreOcorrenciaRapidaComCategoriaOutro', () => {
    const html = renderToStaticMarkup(
      <OcorrenciaRapidaModal aberto data="2026-11-18" resumos={[]} onFechar={() => {}} onSalvar={async () => {}} />,
    );
    // auditoria L39: para o usuário é sempre "Nova ocorrência"; "rápida" é só o caminho interno
    expect(html).toContain('Nova ocorrência');
    expect(html).not.toContain('Ocorrência rápida');
    expect(html).toContain('id="rapida-categoria"');
    expect(html).toContain('value="OUTRO"');
    expect(html).toContain('Padrão: Outro');
    expect(html).not.toContain('Selecione uma categoria');
  });

  it('pedeClimaQuandoNaoHaDiario', () => {
    const html = renderToStaticMarkup(
      <OcorrenciaRapidaModal aberto data="2026-11-18" resumos={[]} onFechar={() => {}} onSalvar={async () => {}} />,
    );
    expect(html).toContain('id="rapida-clima"');
    expect(html).toContain('Clima *');
  });

  it('naoPedeClimaQuandoDiarioExiste', () => {
    const html = renderToStaticMarkup(
      <OcorrenciaRapidaModal
        aberto
        data="2026-11-18"
        resumos={RESUMOS}
        onFechar={() => {}}
        onSalvar={async () => {}}
      />,
    );
    expect(html).not.toContain('id="rapida-clima"');
    // um só campo de dia ("Data") e um só de horário ("Hora"): sem "Data e hora" repetindo o dia
    expect(html).toContain('Hora *');
    expect(html).toContain('id="rapida-hora"');
    expect(html).not.toContain('datetime-local');
    expect(html).toContain('value="OUTRO"');
  });
});

describe('mural', () => {
  it('muralMostraSomenteFotosDeOcorrencias', () => {
    const html = renderToStaticMarkup(<MuralFotos obraId="2" fotos={fotosDoDiario([OCORRENCIA])} />);
    expect(html).toContain('Foto real');
    expect(html).not.toContain('type="file"');
    expect(html).not.toContain('Anexar foto');
  });
});
