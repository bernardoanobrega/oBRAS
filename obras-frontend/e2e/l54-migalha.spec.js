import { expect, test } from '@playwright/test';
import { instalarSessao } from './helpers.js';

const MODULOS = [
  'DASHBOARD',
  'USUARIOS',
  'COMPRAS_FORNECEDORES',
  'ESTOQUE',
  'MAQUINAS_EQUIPAMENTOS',
  'CONTRATOS_DOCUMENTOS',
  'DETALHES_OBRA',
  'CRONOGRAMA',
  'ORCAMENTO',
];

async function instalarApi(page) {
  await page.route(/^https?:\/\/[^/]+\/api\//, (route) => {
    if (route.request().url().includes('/api/me/permissoes')) {
      return route.fulfill({
        json: MODULOS.map((modulo) => ({ modulo, acao: 'VISUALIZAR' })),
      });
    }
    return route.fulfill({ json: [] });
  });
}

test('loginNaoMostraMigalhaETituloEUnico', async ({ page }) => {
  await page.goto('/login');

  await expect(page.locator('nav[aria-label="Trilha de navegação"]')).toHaveCount(0);
  await expect(page.getByRole('heading', { name: 'Acesse sua conta' })).toBeVisible();
  await expect(page.locator('h1')).toHaveCount(1);
});

test('documentosNaoRepeteTitulo', async ({ page }) => {
  await instalarApi(page);
  await instalarSessao(page, {
    token: 'fake',
    usuario: { id: 1, nome: 'Teste', login: 'teste' },
  });
  await page.goto('/documentos');

  const trilha = page.locator('nav[aria-label="Trilha de navegação"]');
  await expect(trilha).toBeVisible();
  await expect(trilha).toContainText('Você está em:');
  await expect(trilha.locator('h1')).toHaveText('Documentos');
  await expect(page.getByRole('heading', { name: 'Documentos', exact: true })).toHaveCount(1);
  await expect(page.locator('h1')).toHaveCount(1);
});

test('detalheDaObraMostraTrilhaCompleta', async ({ page }) => {
  await instalarApi(page);
  await instalarSessao(page, {
    token: 'fake',
    usuario: { id: 1, nome: 'Teste', login: 'teste' },
  });
  await page.goto('/obras/7/diario');

  const trilha = page.locator('nav[aria-label="Trilha de navegação"]');
  await expect(trilha.locator('a[href="/obras"]')).toHaveText('Obras');
  await expect(trilha.locator('a[href="/obras/7"]')).toHaveText('Obra #7');
  await expect(trilha.locator('h1')).toHaveText('Diário de ocorrências');
  await expect(page.locator('h1')).toHaveCount(1);
});
