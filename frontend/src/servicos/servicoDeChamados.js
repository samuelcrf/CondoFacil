import { chamarApi } from "./clienteDeApi.js";

export function abrirChamado(dadosDoChamado) {
  return chamarApi("/api/chamados", {
    metodo: "POST",
    corpoJson: dadosDoChamado,
    mensagemPadraoDeErro: "Não foi possível abrir o chamado.",
  });
}
