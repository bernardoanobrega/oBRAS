import { expect, test } from '@playwright/test';
import { credenciaisAdmin, instalarSessao, login } from './helpers.js';

async function entrar(page, request) {
  const credenciais = credenciaisAdmin();
  test.skip(!credenciais, 'Defina E2E_LOGIN e E2E_SENHA para rodar o fluxo E2E');
  const admin = await login(request, credenciais.login, credenciais.senha);
  await instalarSessao(page, admin);
  await page.goto('/');
  await expect(page.locator('#btn-tema')).toBeVisible();
}

test('temaAlternaEPersiste', async ({ page, request }) => {
  await entrar(page, request);
  const html = page.locator('html');
  const botao = page.locator('#btn-tema');

  await expect(html).toHaveAttribute('data-tema', 'claro');
  await botao.click();
  await expect(html).toHaveAttribute('data-tema', 'escuro');
  await expect(botao).toHaveAttribute('aria-pressed', 'true');

  await page.reload();
  await expect(html).toHaveAttribute('data-tema', 'escuro');

  await botao.click();
  await expect(html).toHaveAttribute('data-tema', 'claro');
  await expect(botao).toHaveAttribute('aria-pressed', 'false');
});

test('botaoFicaNaExtremaDireita', async ({ page, request }) => {
  await entrar(page, request);

  const geometria = await page.evaluate(() => {
    const botao = document.querySelector('#btn-tema');
    const grupo = botao.parentElement;
    const retangulo = botao.getBoundingClientRect();
    const retanguloGrupo = grupo.getBoundingClientRect();

    return {
      margemDireita: Math.round(retanguloGrupo.right - retangulo.right),
      altura: Math.round(retangulo.height),
      largura: Math.round(retangulo.width),
    };
  });

  expect(geometria.margemDireita).toBeLessThanOrEqual(1);
  expect(geometria.altura).toBeGreaterThanOrEqual(24);
  expect(geometria.largura).toBeGreaterThanOrEqual(24);
});

test.describe('tema escuro sem overflow', () => {
  test.use({ viewport: { width: 375, height: 812 } });

  test('mobile', async ({ page, request }) => {
    await entrar(page, request);
    await page.locator('#btn-tema').click();

    const larguras = await page.evaluate(() => ({
      scroll: document.documentElement.scrollWidth,
      cliente: document.documentElement.clientWidth,
    }));

    expect(larguras.scroll).toBeLessThanOrEqual(larguras.cliente);
  });
});

test('paletaEscuraSegueOSvg', async ({ page, request }) => {
  await entrar(page, request);
  await page.locator('#btn-tema').click();
  await expect(page.locator('html')).toHaveAttribute('data-tema', 'escuro');
  await page.waitForTimeout(250);

  const cores = await page.evaluate(() => {
    const ler = (seletor, propriedade) => {
      const elemento = document.querySelector(seletor);
      return elemento ? getComputedStyle(elemento)[propriedade] : null;
    };

    return {
      sidebar: ler('aside', 'backgroundColor'),
      ativo: ler("aside nav a[aria-current='page']", 'backgroundColor'),
      inativo: ler('aside nav a:not([aria-current])', 'color'),
      divisor: ler('aside footer', 'borderTopColor'),
      avatar: ler('aside footer span', 'backgroundColor'),
      letras: ler('header.topo .marca svg g.fill-texto path', 'fill'),
      subtitulo: ler('header.topo .marca svg g.fill-texto-suave path', 'fill'),
      capacete: ler('header.topo .marca svg path.fill-brand', 'fill'),
    };
  });

  expect(cores).toEqual({
    sidebar: 'rgb(15, 23, 42)',
    ativo: 'rgb(30, 41, 59)',
    inativo: 'rgb(203, 213, 225)',
    divisor: 'rgb(29, 41, 61)',
    avatar: 'rgb(49, 65, 88)',
    letras: 'rgb(244, 244, 245)',
    subtitulo: 'rgb(139, 139, 149)',
    capacete: 'rgb(245, 158, 11)',
  });
});
