// @vitest-environment jsdom
import { cleanup, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import Logo from '../shared/components/marca/Logo.jsx';
import LogoIcone from '../shared/components/marca/LogoIcone.jsx';

afterEach(cleanup);

describe('Logo', () => {
  it('dado o logo completo, então tem nome acessível e a linha "Gestão de Obras"', () => {
    render(<Logo />);

    const logo = screen.getByRole('img', { name: 'oBRAS — Gestão de Obras' });
    expect(logo.querySelectorAll('g.fill-texto-suave path')).toHaveLength(13);
  });

  it('dado o logo sem subtítulo, então mostra só capacete e OBRAS', () => {
    render(<Logo comSubtitulo={false} />);

    const logo = screen.getByRole('img');
    expect(logo.querySelector('g.fill-texto-suave')).toBeNull();
    expect(logo.querySelectorAll('g.fill-texto path')).toHaveLength(5);
  });

  it('dado o ícone, então desenha o capacete nas cores do tema', () => {
    render(<LogoIcone />);

    const icone = screen.getByRole('img', { name: 'oBRAS' });
    expect(icone.querySelector('path.fill-brand')).not.toBeNull();
  });
});
