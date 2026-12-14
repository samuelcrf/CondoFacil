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

export function listarChamadosDoCondominio(status) {
  // encodeURIComponent protege o endereço caso o valor tenha caracteres especiais
  const parteDoFiltro = status ? `?status=${encodeURIComponent(status)}` : "";
  return chamarApi(`/api/chamados${parteDoFiltro}`, {
    mensagemPadraoDeErro:
      "Não foi possível carregar os chamados do condomínio.",
  });
}

export function consultarChamado(idDoChamado) {
  return chamarApi(`/api/chamados/${idDoChamado}`, {
    mensagemPadraoDeErro: "Não foi possível carregar o chamado.",
  });
}

export function definirPrioridadeEPrazo(idDoChamado, dados) {
  return chamarApi(`/api/chamados/${idDoChamado}/prioridade-e-prazo`, {
    metodo: "PUT",
    corpoJson: dados,
    mensagemPadraoDeErro: "Não foi possível salvar a prioridade e o prazo.",
  });
}

export function atribuirPrestador(idDoChamado, idDoPrestador) {
  return chamarApi(`/api/chamados/${idDoChamado}/prestador`, {
    metodo: "PUT",
    corpoJson: { idDoPrestador },
    mensagemPadraoDeErro: "Não foi possível atribuir o prestador.",
  });
}
