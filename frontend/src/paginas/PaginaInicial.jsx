import { Link } from "react-router-dom";

import CartaoDoMeuCondominio from "../componentes/CartaoDoMeuCondominio.jsx";
import Icone from "../componentes/Icone.jsx";
import ResumoDosChamados from "../componentes/ResumoDosChamados.jsx";
import { useAutenticacao } from "../contexto/useAutenticacao.js";

const atalhosPorPerfil = {
  SINDICO: [
    {
      endereco: "/chamados-do-condominio",
      icone: "chamados",
      titulo: "Chamados do condomínio",
      descricao: "Veja, priorize e acompanhe todos os chamados.",
    },
    {
      endereco: "/usuarios",
      icone: "usuarios",
      titulo: "Usuários",
      descricao: "Cadastre moradores e prestadores.",
    },
  ],
  MORADOR: [
    {
      endereco: "/chamados/novo",
      icone: "mais",
      titulo: "Novo chamado",
      descricao: "Registre um problema de manutenção.",
    },
    {
      endereco: "/chamados",
      icone: "chamados",
      titulo: "Meus chamados",
      descricao: "Acompanhe o andamento do que você abriu.",
    },
  ],
  PRESTADOR: [
    {
      endereco: "/chamados",
      icone: "chamados",
      titulo: "Meus chamados",
      descricao: "Chamados atribuídos a você pelo síndico.",
    },
  ],
};

export default function PaginaInicial() {
  const { usuarioLogado } = useAutenticacao();
  const atalhos = usuarioLogado
    ? (atalhosPorPerfil[usuarioLogado.perfil] ?? [])
    : [];

  return (
    <section>
      <div className="destaque-inicial">
        <h1 className="h2">Bem-vindo ao CondoFácil</h1>
        <p className="mb-0">
          {usuarioLogado
            ? `Olá, ${usuarioLogado.nome}! Aqui você acompanha os chamados de manutenção do seu condomínio.`
            : "Sistema de chamados de manutenção para condomínios: abra, acompanhe e resolva cada problema em um só lugar."}
        </p>

        {!usuarioLogado && (
          <div className="d-flex flex-wrap gap-2 mt-4">
            <Link to="/login" className="btn btn-light">
              Entrar
            </Link>
            <Link to="/cadastro" className="btn btn-outline-light">
              Cadastrar condomínio
            </Link>
          </div>
        )}
      </div>

      {usuarioLogado && (
        <>
          <ResumoDosChamados perfil={usuarioLogado.perfil} />

          <CartaoDoMeuCondominio usuarioLogado={usuarioLogado} />

          <h2 className="h5 mb-3">O que você quer fazer?</h2>
          <div className="row g-3">
            {atalhos.map((atalho) => (
              <div key={atalho.endereco} className="col-12 col-md-6 col-lg-4">
                <Link to={atalho.endereco} className="atalho">
                  <div className="atalho-icone">
                    <Icone nome={atalho.icone} />
                  </div>
                  <p className="atalho-titulo">{atalho.titulo}</p>
                  <p className="atalho-descricao">{atalho.descricao}</p>
                </Link>
              </div>
            ))}
          </div>
        </>
      )}
    </section>
  );
}
