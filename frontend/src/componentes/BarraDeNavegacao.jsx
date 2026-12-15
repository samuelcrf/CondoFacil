import { useState } from "react";
import { Link, NavLink, useNavigate } from "react-router-dom";

import { useAutenticacao } from "../contexto/useAutenticacao.js";
import Icone from "./Icone.jsx";
import { rotuloDoPerfil } from "../utilitarios/rotulosDePerfil.js";

export default function BarraDeNavegacao() {
  const [menuEstaAberto, setMenuEstaAberto] = useState(false);

  const { usuarioLogado, carregandoSessao, sairDoSistema } = useAutenticacao();
  const navegarPara = useNavigate();

  function alternarMenu() {
    setMenuEstaAberto(!menuEstaAberto);
  }

  function fecharMenu() {
    setMenuEstaAberto(false);
  }

  async function aoClicarEmSair() {
    fecharMenu();
    await sairDoSistema();
    navegarPara("/");
  }

  return (
    <nav className="navbar navbar-expand-md navbar-dark barra-do-sistema">
      <div className="container">
        <Link className="navbar-brand" to="/" onClick={fecharMenu}>
          <Icone nome="predio" />
          CondoFácil
        </Link>

        <button
          className="navbar-toggler"
          type="button"
          aria-label="Abrir ou fechar o menu"
          aria-expanded={menuEstaAberto}
          onClick={alternarMenu}
        >
          <span className="navbar-toggler-icon"></span>
        </button>

        <div
          className={
            menuEstaAberto
              ? "collapse navbar-collapse show"
              : "collapse navbar-collapse"
          }
        >
          <ul className="navbar-nav me-auto">
            <li className="nav-item">
              <NavLink className="nav-link" to="/" end onClick={fecharMenu}>
                Início
              </NavLink>
            </li>

            {usuarioLogado?.perfil === "SINDICO" && (
              <>
                <li className="nav-item">
                  <NavLink
                    className="nav-link"
                    to="/chamados-do-condominio"
                    onClick={fecharMenu}
                  >
                    Chamados
                  </NavLink>
                </li>
                <li className="nav-item">
                  <NavLink
                    className="nav-link"
                    to="/usuarios"
                    onClick={fecharMenu}
                  >
                    Usuários
                  </NavLink>
                </li>
              </>
            )}

            {usuarioLogado?.perfil === "PRESTADOR" && (
              <li className="nav-item">
                <NavLink
                  className="nav-link"
                  to="/chamados"
                  end
                  onClick={fecharMenu}
                >
                  Meus chamados
                </NavLink>
              </li>
            )}

            {usuarioLogado?.perfil === "MORADOR" && (
              <>
                <li className="nav-item">
                  <NavLink
                    className="nav-link"
                    to="/chamados"
                    end
                    onClick={fecharMenu}
                  >
                    Meus chamados
                  </NavLink>
                </li>
                <li className="nav-item">
                  <NavLink
                    className="nav-link"
                    to="/chamados/novo"
                    onClick={fecharMenu}
                  >
                    Novo chamado
                  </NavLink>
                </li>
              </>
            )}
          </ul>

          {!carregandoSessao && (
            <ul className="navbar-nav">
              {usuarioLogado ? (
                <>
                  <li className="nav-item">
                    <span className="navbar-text me-md-3">
                      {usuarioLogado.nome} (
                      {rotuloDoPerfil(usuarioLogado.perfil)})
                    </span>
                  </li>
                  <li className="nav-item">
                    <button
                      type="button"
                      className="btn btn-outline-light btn-sm"
                      onClick={aoClicarEmSair}
                    >
                      Sair
                    </button>
                  </li>
                </>
              ) : (
                <>
                  <li className="nav-item">
                    <NavLink
                      className="nav-link"
                      to="/cadastro"
                      onClick={fecharMenu}
                    >
                      Cadastrar condomínio
                    </NavLink>
                  </li>
                  <li className="nav-item">
                    <NavLink
                      className="nav-link"
                      to="/login"
                      onClick={fecharMenu}
                    >
                      Entrar
                    </NavLink>
                  </li>
                </>
              )}
            </ul>
          )}
        </div>
      </div>
    </nav>
  );
}
