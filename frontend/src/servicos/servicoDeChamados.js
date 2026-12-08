import { chamarApi } from "./clienteDeApi.js";

export function abrirChamado(dadosDoChamado) {
  return chamarApi("/api/chamados", {
    metodo: "POST",
    corpoJson: dadosDoChamado,
    mensagemPadraoDeErro: "Não foi possível abrir o chamado.",
  });
}

export function listarMeusChamados() {
  return chamarApi("/api/chamados/meus", {
    mensagemPadraoDeErro: "Não foi possível carregar os seus chamados.",
  });
}

export function consultarChamado(idDoChamado) {
  return chamarApi(`/api/chamados/${idDoChamado}`, {
    mensagemPadraoDeErro: "Não foi possível carregar o chamado.",
  });
}
