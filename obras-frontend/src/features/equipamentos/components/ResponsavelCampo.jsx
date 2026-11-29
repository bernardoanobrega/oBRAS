import Input from "../../../shared/components/ui/Input.jsx";
import Select from "../../../shared/components/ui/Select.jsx";
import { SEM_SELECAO, opcoesDeMembros } from "../utils/equipamentos.js";

/**
 * Com a equipe carregada mostra a lista de membros. Sem ela (por exemplo, usuário sem permissão
 * para ver a equipe da obra) pede o ID do responsável.
 */
export default function ResponsavelCampo({ membros, valor, onMudar, erro }) {
  if (membros.length > 0) {
    return (
      <Select
        label="Responsável"
        name="responsavelId"
        opcoes={opcoesDeMembros(membros)}
        value={valor}
        onChange={onMudar}
        erro={erro}
      />
    );
  }
  return (
    <Input
      label="ID do responsável"
      name="responsavelId"
      type="number"
      min="1"
      inputMode="numeric"
      value={valor === SEM_SELECAO ? "" : valor}
      onChange={onMudar}
      erro={erro}
    />
  );
}
