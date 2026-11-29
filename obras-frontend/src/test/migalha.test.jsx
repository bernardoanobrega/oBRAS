import { describe, expect, it } from 'vitest';
import { renderToStaticMarkup } from 'react-dom/server';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import Migalha from '../shared/components/layout/Migalha.jsx';

const renderTrilha = (rota) =>
  renderToStaticMarkup(
    <MemoryRouter initialEntries={[rota]}>
      <Routes>
        <Route element={<Migalha />}>
          <Route path="*" element={<div />} />
        </Route>
      </Routes>
    </MemoryRouter>,
  );

describe('Migalha', () => {
  it('mostra o rótulo da página atual como único h1', () => {
    const html = renderTrilha('/documentos');

    expect(html).toContain('aria-label="Trilha de navegação"');
    expect(html).toContain('Você está em:');
    expect(html).toContain('href="/"');
    expect(html).toContain('<h1 class="migalha-atual">Documentos</h1>');
    expect(html.match(/<h1[^>]*>/g)).toHaveLength(1);
  });

  it('mostra a trilha de obras com link para a lista e para a obra', () => {
    const html = renderTrilha('/obras/7/diario');

    expect(html).toContain('href="/obras"');
    expect(html).toContain('href="/obras/7"');
    expect(html).toContain('<h1 class="migalha-atual">Diário de ocorrências</h1>');
    expect(html.match(/<h1[^>]*>/g)).toHaveLength(1);
  });

  it('mostra Entrar como título único no login', () => {
    const html = renderTrilha('/login');

    expect(html).toContain('<h1 class="migalha-atual">Entrar</h1>');
    expect(html.match(/<h1[^>]*>/g)).toHaveLength(1);
  });
});
