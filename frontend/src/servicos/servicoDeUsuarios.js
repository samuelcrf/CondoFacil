import { chamarApi } from "./clienteDeApi.js";

export function listarUsuariosDoCondominio() {
  return chamarApi("/api/usuarios", {
    mensagemPadraoDeErro: "Não foi possível carregar a lista de usuários.",
  });
}

export function cadastrarUsuario(dadosDoUsuario) {
  return chamarApi("/api/usuarios", {
    metodo: "POST",
    corpoJson: dadosDoUsuario,
    mensagemPadraoDeErro: "Não foi possível concluir o cadastro.",
  });
}
