// @vitest-environment jsdom
import { useState } from 'react';
import { cleanup, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, describe, expect, it } from 'vitest';
import EquipePresenteSeletor from '../features/obras/components/diario/EquipePresenteSeletor.jsx';

afterEach(cleanup);

const ALOCACOES = [
  { id: 1, nome: 'Ana Souza' },
  { id: 2, nome: 'Bruno Lima' },
  { id: 3, nome: 'Carla Dias' },
];

/** Faz o papel do formulário: guarda os ids e mostra o que seria enviado à API. */
function Formulario({ inicial = [], alocacoes = ALOCACOES }) {
  const [ids, setIds] = useState(inicial);
  return (
    <>
      <EquipePresenteSeletor alocacoes={alocacoes} selecionados={ids} onChange={setIds} />
      <output data-testid="ids">{ids.join(',')}</output>
    </>
  );
}

const enviados = () => screen.getByTestId('ids').textContent;
const abrirLista = () => fireEvent.click(screen.getByRole('button', { name: /Adicionar presentes/ }));

describe('EquipePresenteSeletor', () => {
  it('mostraSoOsSelecionadosEAListaFicaFechada', () => {
    render(<Formulario inicial={['2']} />);
    expect(screen.getByText('Bruno Lima')).toBeTruthy();
    expect(screen.queryByText('Ana Souza')).toBeNull();
    expect(screen.queryByRole('checkbox')).toBeNull();
    expect(screen.getByRole('button', { name: /Adicionar presentes/ }).getAttribute('aria-expanded')).toBe('false');
  });

  it('semSelecionadosAvisaNenhumPresente', () => {
    render(<Formulario />);
    expect(screen.getByText('Nenhum presente selecionado.')).toBeTruthy();
  });

  it('marcarVariosSemCtrlAdicionaTodosMarcados', () => {
    render(<Formulario />);
    abrirLista();
    fireEvent.click(screen.getByRole('checkbox', { name: 'Ana Souza' }));
    fireEvent.click(screen.getByRole('checkbox', { name: 'Carla Dias' }));
    expect(enviados()).toBe('1,3');
    expect(screen.getByText('2 de 3 alocados')).toBeTruthy();
  });

  it('desmarcarNaListaOuNoXRemoveDosPresentes', () => {
    render(<Formulario inicial={['1', '2']} />);
    fireEvent.click(screen.getByRole('button', { name: 'Remover Ana Souza' }));
    expect(enviados()).toBe('2');

    abrirLista();
    fireEvent.click(screen.getByRole('checkbox', { name: 'Bruno Lima' }));
    expect(enviados()).toBe('');
  });

  it('marcarTodosEDesmarcarTodos', () => {
    render(<Formulario />);
    abrirLista();
    fireEvent.click(screen.getByRole('button', { name: 'Marcar todos' }));
    expect(enviados()).toBe('1,2,3');
    fireEvent.click(screen.getByRole('button', { name: 'Desmarcar todos' }));
    expect(enviados()).toBe('');
  });

  it('preservaIdQueNaoEstaMaisAlocado', () => {
    // ex.: editar um diário antigo de alguém que já saiu da obra; o id não pode sumir sem aviso
    render(<Formulario inicial={['99']} />);
    abrirLista();
    fireEvent.click(screen.getByRole('checkbox', { name: 'Ana Souza' }));
    expect(enviados()).toBe('99,1');
  });

  it('semAlocadosNaoMostraBotao', () => {
    render(<Formulario alocacoes={[]} />);
    expect(screen.getByText('Sem profissionais alocados.')).toBeTruthy();
    expect(screen.queryByRole('button', { name: /Adicionar presentes/ })).toBeNull();
  });
});

describe('EquipePresenteSeletor: acessibilidade', () => {
  it('botaoDizSeAListaEstaAbertaECaixasTemLabel', () => {
    render(<Formulario />);
    const botao = screen.getByRole('button', { name: /Adicionar presentes/ });
    expect(botao.getAttribute('aria-controls')).toBe('diario-equipe-lista');
    abrirLista();
    expect(botao.getAttribute('aria-expanded')).toBe('true');
    // getByRole com name só acha a caixa se o label estiver associado a ela
    expect(screen.getAllByRole('checkbox')).toHaveLength(3);
    expect(screen.getByRole('checkbox', { name: 'Carla Dias' })).toBeTruthy();
  });
});
