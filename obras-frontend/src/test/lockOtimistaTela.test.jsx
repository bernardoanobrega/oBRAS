// @vitest-environment jsdom
import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';

vi.mock('../shared/auth/usePermissao.js', () => ({
  usePermissao: () => ({ pode: () => true }),
}));

import DiarioDetalhe from '../features/obras/components/diario/DiarioDetalhe.jsx';
import OcorrenciaList from '../features/obras/components/diario/OcorrenciaList.jsx';
import { normalizarDiarioDto } from '../features/obras/adapters/diarioFormulario.js';

/**
 * ADR-23: o PUT de diário e de ocorrência exige a versão lida. O hook só repassa a
 * versão do objeto que a tela lhe entrega; se a tela entregasse o item adaptado
 * (paraOcorrencia/paraDiario, que não carregam versao), o backend responderia 400.
 * Estes testes provam que o "Editar" entrega o objeto original, com a versão.
 */
const OCORRENCIA_DA_API = {
  id: 7,
  diarioId: 3,
  categoria: 'INTEMPERIE',
  descricao: 'Chuva forte',
  dataHora: '2026-11-18T10:00:00',
  autor: { alocacaoId: 1, usuarioId: 10, nome: 'Maria' },
  paralisacao: null,
  fotos: [],
  versao: 3,
};

const DIARIO_DA_API = {
  id: 3,
  obraId: 1,
  data: '2026-11-18',
  clima: 'CHUVA_FORTE',
  descricao: 'Dia de chuva',
  equipePresente: [],
  ocorrencias: [OCORRENCIA_DA_API],
  versao: 4,
};

afterEach(cleanup);

describe('a tela entrega a versão ao editar (ADR-23)', () => {
  it('editarOcorrenciaNaListaEntregaAVersao', () => {
    const onEditar = vi.fn();
    render(<OcorrenciaList obraId={1} ocorrencias={[OCORRENCIA_DA_API]} onEditar={onEditar} />);

    fireEvent.click(screen.getByRole('button', { name: 'Editar' }));

    expect(onEditar).toHaveBeenCalledWith(expect.objectContaining({ id: 7, versao: 3 }));
  });

  it('editarDiarioNoDetalheEntregaAVersao', () => {
    const onEditar = vi.fn();
    const onEditarOcorrencia = vi.fn();
    render(
      <DiarioDetalhe
        obraId={1}
        diario={normalizarDiarioDto(DIARIO_DA_API)}
        onEditar={onEditar}
        onEditarOcorrencia={onEditarOcorrencia}
      />,
    );

    fireEvent.click(screen.getByRole('button', { name: 'Editar diário' }));
    fireEvent.click(screen.getByRole('button', { name: 'Editar' }));

    expect(onEditar).toHaveBeenCalledWith(expect.objectContaining({ id: 3, versao: 4 }));
    expect(onEditarOcorrencia).toHaveBeenCalledWith(expect.objectContaining({ id: 7, versao: 3 }));
  });
});
