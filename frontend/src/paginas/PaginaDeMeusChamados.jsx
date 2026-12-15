import { useEffect, useState } from "react";
import { Link } from "react-router-dom";

import SeloDeStatus from "../componentes/SeloDeStatus.jsx";
import { useAutenticacao } from "../contexto/useAutenticacao.js";
import { listarMeusChamados } from "../servicos/servicoDeChamados.js";
import { formatarDataEHora } from "../utilitarios/formatacaoDeDatas.js";
import { rotuloDaCategoria } from "../utilitarios/rotulosDeCategoria.js";

export default function PaginaDeMeusChamados() {
  // Perfil de quem está logado: o prestador não abre chamados, só atende os atribuídos a ele.
  const { usuarioLogado } = useAutenticacao();
  const ehPrestador = usuarioLogado?.perfil === "PRESTADOR";

  const [chamados, setChamados] = useState(null);
  const [mensagemDeErro, setMensagemDeErro] = useState("");

  useEffect(() => {
    let componenteAindaExiste = true;
    listarMeusChamados()
      .then((lista) => {
        if (componenteAindaExiste) {
          setChamados(lista);
        }
      })
      .catch((erro) => {
        if (componenteAindaExiste) {
          // 401 = a sessão expirou (passaram 30 minutos sem uso).
          setMensagemDeErro(
            erro.codigoHttp === 401
              ? "Sua sessão expirou. Entre novamente."
              : erro.message,
          );
        }
      });
    return () => {
      componenteAindaExiste = false;
    };
  }, []);

  return (
    <section>
      <div className="d-flex justify-content-between align-items-start flex-wrap gap-2">
        <div>
          <h1 className="h3">Meus chamados</h1>
          <p className="text-muted">
            {ehPrestador
              ? "Chamados atribuídos a você pelo síndico."
              : "Acompanhe o andamento dos chamados que você abriu."}
          </p>
        </div>
        {/* Só o morador abre chamados */}
        {!ehPrestador && (
          <Link to="/chamados/novo" className="btn btn-primary">
            Novo chamado
          </Link>
        )}
      </div>

      {mensagemDeErro && (
        <div className="alert alert-danger" role="alert">
          {mensagemDeErro}{" "}
          {mensagemDeErro.includes("sessão") && (
            <Link to="/login">Ir para o login</Link>
          )}
        </div>
      )}

      {!mensagemDeErro && chamados === null && (
        <p className="text-muted">Carregando...</p>
      )}

      {chamados && chamados.length === 0 && (
        <p>
          {ehPrestador ? (
            "Nenhum chamado foi atribuído a você ainda."
          ) : (
            <>
              Você ainda não abriu nenhum chamado.{" "}
              <Link to="/chamados/novo">Abrir o primeiro chamado</Link>
            </>
          )}
        </p>
      )}

      {chamados && chamados.length > 0 && (
        <div className="table-responsive">
          <table className="table table-striped align-middle">
            <thead>
              <tr>
                <th>Nº</th>
                <th>Título</th>
                <th>Categoria</th>
                <th>Local</th>
                <th>Situação</th>
                <th>Aberto em</th>
              </tr>
            </thead>
            <tbody>
              {chamados.map((chamado) => (
                <tr key={chamado.id}>
                  <td>{chamado.id}</td>
                  <td>
                    <Link to={`/chamados/${chamado.id}`}>{chamado.titulo}</Link>
                  </td>
                  <td>{rotuloDaCategoria(chamado.categoria)}</td>
                  <td>{chamado.localDoProblema ?? "-"}</td>
                  <td>
                    <SeloDeStatus status={chamado.status} />
                  </td>
                  <td>{formatarDataEHora(chamado.criadoEm)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
