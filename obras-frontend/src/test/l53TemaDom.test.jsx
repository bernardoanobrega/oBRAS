// @vitest-environment jsdom
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import BarraAcessibilidade from '../shared/components/layout/BarraAcessibilidade.jsx';

const css = readFileSync(resolve(process.cwd(), 'src/styles/index.css'), 'utf8');

function limparTema() {
  localStorage.clear();
  delete document.documentElement.dataset.tema;
  document.body.classList.remove('contraste');
}

beforeEach(limparTema);

afterEach(() => {
  cleanup();
  limparTema();
});

describe('tema na barra de acessibilidade', () => {
  it('padraoClaroSemGravarNaPrimeiraVisita', () => {
    render(<BarraAcessibilidade />);
    const botao = screen.getByRole('button', { name: 'Tema escuro' });

    expect(document.documentElement.dataset.tema).toBe('claro');
    expect(botao.getAttribute('aria-pressed')).toBe('false');
    expect(localStorage.getItem('obras.tema')).toBeNull();
  });

  it('alternaEPersisteSoNoClique', () => {
    render(<BarraAcessibilidade />);
    const botao = screen.getByRole('button', { name: 'Tema escuro' });

    fireEvent.click(botao);
    expect(document.documentElement.dataset.tema).toBe('escuro');
    expect(botao.getAttribute('aria-pressed')).toBe('true');
    expect(localStorage.getItem('obras.tema')).toBe('escuro');

    fireEvent.click(botao);
    expect(document.documentElement.dataset.tema).toBe('claro');
    expect(botao.getAttribute('aria-pressed')).toBe('false');
    expect(localStorage.getItem('obras.tema')).toBe('claro');
  });

  it('temaSalvoEhRespeitado', () => {
    localStorage.setItem('obras.tema', 'escuro');
    render(<BarraAcessibilidade />);

    expect(document.documentElement.dataset.tema).toBe('escuro');
    expect(screen.getByRole('button', { name: 'Tema escuro' }).getAttribute('aria-pressed')).toBe('true');
  });

  it('valorInvalidoCaiParaClaro', () => {
    localStorage.setItem('obras.tema', 'invalido');
    render(<BarraAcessibilidade />);

    expect(document.documentElement.dataset.tema).toBe('claro');
  });

  it('contrasteNaoTrocaTema', () => {
    render(<BarraAcessibilidade />);

    fireEvent.click(screen.getByRole('button', { name: 'Tema escuro' }));
    fireEvent.click(screen.getByRole('button', { name: 'Contraste' }));

    expect(document.documentElement.dataset.tema).toBe('escuro');
    expect(document.body.classList.contains('contraste')).toBe(true);
  });

  it('sincronizaComOutraAba', async () => {
    render(<BarraAcessibilidade />);

    localStorage.setItem('obras.tema', 'escuro');
    window.dispatchEvent(new StorageEvent('storage', { key: 'obras.tema', newValue: 'escuro' }));

    await waitFor(() => expect(document.documentElement.dataset.tema).toBe('escuro'));
    expect(screen.getByRole('button', { name: 'Tema escuro' }).getAttribute('aria-pressed')).toBe('true');
  });
});

describe('contrato da paleta escura', () => {
  const bloco = (seletor) => css.match(new RegExp(`${seletor} \\{([\\s\\S]*?)\\}`))[1];

  it('usaAsCoresDoSvgNoMenu', () => {
    const escuro = bloco("html\\[data-tema='escuro'\\]");

    expect(escuro).toContain('--menu: 15 23 42;');
    expect(escuro).toContain('--menu-ativo: 30 41 59;');
    expect(escuro).toContain('--menu-texto: 203 213 225;');
    expect(escuro).toContain('--menu-borda: 29 41 61;');
    expect(escuro).toContain('--menu-destaque: 49 65 88;');
  });

  it('separaMarcaDeAcao', () => {
    const escuro = bloco("html\\[data-tema='escuro'\\]");

    expect(escuro).toContain('--marca: 254 154 0;');
    expect(escuro).toContain('--verde: 245 158 11;');
    expect(css).toContain("html[data-tema='escuro'] .marca strong .marca-o { color: rgb(var(--amarelo)); }");
    expect(css).toContain("html[data-tema='escuro'] .marca strong .marca-br,\nhtml[data-tema='escuro'] .marca strong .marca-as { color: rgb(var(--marca)); }");
  });

  it('mantemAltoContrasteSobreOTemaEscuro', () => {
    const contraste = bloco('body\\.contraste');

    expect(contraste).toContain('--menu: 0 0 0;');
    expect(contraste).toContain('--menu-borda: 255 255 255;');
    expect(css).toContain('body.contraste .marca strong .marca-o,');
  });
});
