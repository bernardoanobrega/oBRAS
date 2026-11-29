import { describe, expect, it } from "vitest";
import { renderToStaticMarkup } from "react-dom/server";
import { EQUIPE } from "../features/equipamentos/mocks/equipamentosMock.js";
import { EquipamentoFormulario } from "../features/equipamentos/components/EquipamentoFormModal.jsx";
import ResponsavelCampo from "../features/equipamentos/components/ResponsavelCampo.jsx";
import StatusEquipamentoBadge from "../features/equipamentos/components/StatusEquipamentoBadge.jsx";

const FORM = {
  codigoPatrimonio: "PAT-001",
  descricao: "Betoneira 400L",
  tipo: "MAQUINA",
};
const semAcao = () => () => {};

describe("StatusEquipamentoBadge", () => {
  it("mostraORotuloComATonalidadeDoStatus", () => {
    const html = renderToStaticMarkup(
      <StatusEquipamentoBadge status="DISPONIVEL" />,
    );
    expect(html).toContain("Disponível");
    expect(html).toContain("text-sucesso");
  });

  it("inativoUsaTomNeutro", () => {
    const html = renderToStaticMarkup(
      <StatusEquipamentoBadge status="INATIVO" />,
    );
    expect(html).toContain("Inativo");
    expect(html).toContain("bg-superficie-alta");
  });
});

describe("EquipamentoFormulario", () => {
  it("cadastroTemTodosOsCamposELabels", () => {
    const html = renderToStaticMarkup(
      <EquipamentoFormulario form={FORM} onMudar={semAcao} />,
    );
    expect(html).toContain("Código de patrimônio");
    expect(html).toContain('name="descricao"');
    expect(html).toContain('name="tipo"');
    expect(html).toContain("Ferramenta");
  });

  it("edicaoBloqueiaOCodigoDePatrimonio", () => {
    const html = renderToStaticMarkup(
      <EquipamentoFormulario form={FORM} onMudar={semAcao} edicao />,
    );
    expect(html).toMatch(/<input[^>]*name="codigoPatrimonio"[^>]*disabled=""/);
  });

  it("errosPorCampoEMensagemGeralAparecem", () => {
    const html = renderToStaticMarkup(
      <EquipamentoFormulario
        form={FORM}
        onMudar={semAcao}
        erros={{ descricao: "Informe a descrição." }}
        erroGeral="Já existe um equipamento com este código de patrimônio."
      />,
    );
    expect(html).toContain("Informe a descrição.");
    expect(html).toContain(
      "Já existe um equipamento com este código de patrimônio.",
    );
    expect(html).toContain('role="alert"');
  });
});

describe("ResponsavelCampo", () => {
  it("comEquipeMostraUmaListaDeMembros", () => {
    const html = renderToStaticMarkup(
      <ResponsavelCampo membros={EQUIPE} valor="0" onMudar={() => {}} />,
    );
    expect(html).toContain("<select");
    expect(html).toContain("Maria Souza · Mestre de Obras");
  });

  it("semEquipePedeOIdDoResponsavel", () => {
    const html = renderToStaticMarkup(
      <ResponsavelCampo membros={[]} valor="0" onMudar={() => {}} />,
    );
    expect(html).toContain("ID do responsável");
    expect(html).toContain('type="number"');
    expect(html).not.toContain("<select");
  });

  it("mostraOErroDoCampo", () => {
    const html = renderToStaticMarkup(
      <ResponsavelCampo
        membros={[]}
        valor=""
        onMudar={() => {}}
        erro="Informe o responsável."
      />,
    );
    expect(html).toContain("Informe o responsável.");
  });
});
