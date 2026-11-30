import Button from './Button.jsx';
import Modal from './Modal.jsx';

/**
 * Pedido de confirmação com a cara do oBRAS, no lugar do window.confirm do navegador.
 * O botão de confirmar leva o verbo da ação ("Cancelar fase"), e o de desistir é "Voltar",
 * para nunca existir um botão "Cancelar" que significa "não cancelar".
 * `perigo` deixa o botão vermelho, para ações que não têm volta.
 */
export default function ConfirmDialog({
  aberto = false,
  titulo,
  mensagem,
  textoConfirmar = 'Confirmar',
  textoVoltar = 'Voltar',
  perigo = false,
  onConfirmar,
  onVoltar,
}) {
  return (
    <Modal aberto={aberto} titulo={titulo} onFechar={onVoltar} largura="max-w-md">
      {mensagem && <p className="text-sm text-texto-suave">{mensagem}</p>}
      <footer className="mt-5 flex flex-wrap justify-end gap-2">
        <Button variante="secundario" onClick={onVoltar}>{textoVoltar}</Button>
        <Button variante={perigo ? 'perigo' : 'primario'} onClick={onConfirmar}>{textoConfirmar}</Button>
      </footer>
    </Modal>
  );
}
