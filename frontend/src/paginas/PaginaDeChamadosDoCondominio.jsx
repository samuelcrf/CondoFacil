import { useEffect, useState } from "react";
import { Link } from "react-router-dom";

import SeloDeStatus from "../componentes/SeloDeStatus.jsx";
import { listarChamadosDoCondominio } from "../servicos/servicoDeChamados.js";
import { formatarDataEHora } from "../utilitarios/formatacaoDeDatas.js";
import { rotuloDaCategoria } from "../utilitarios/rotulosDeCategoria.js";
import {
  rotuloDaPrioridade,
  rotuloDoStatus,
} from "../utilitarios/rotulosDeStatusEPrioridade.js";

// Status oferecidos no filtro, na ordem em que aparecem na lista de escolha
const statusParaFiltrar = ["ABERTO", "EM_ANDAMENTO", "CONCLUIDO", "CANCELADO"];

export default function PaginaDeChamadosDoCondominio() {
  const [filtroDeStatus, setFiltroDeStatus] = useState("");

  const [chamados, setChamados] = useState(null);
  const [mensagemDeErro, setMensagemDeErro] = useState("");

  useEffect(() => {
    let componenteAindaExiste = true;
    listarChamadosDoCondominio(filtroDeStatus)
      .then((lista) => {
        if (componenteAindaExiste) {
          setChamados(lista);
        }
      })
      .catch((erro) => {
        if (componenteAindaExiste) {
          // 401 = a sessão expirou (passaram 30 minutos sem uso)
          setMensagemDeErro(
            erro.codigoHttp === 401
              ? "Sua sessão expirou. Entre novamente."
              : erro.message,
          );
        }
      });
    return () => {
      // Se o filtro mudar antes da resposta chegar, a resposta antiga é descartada
      componenteAindaExiste = false;
    };
  }, [filtroDeStatus]);

  function aoMudarOFiltro(evento) {
    setFiltroDeStatus(evento.target.value);

    setChamados(null);
    setMensagemDeErro("");
  }

  return (
    <section>
      <h1 className="h3">Chamados do condomínio</h1>
      <p className="text-muted">
        Todos os chamados abertos pelos moradores do seu condomínio.
      </p>

      <div className="mb-3" style={{ maxWidth: "20rem" }}>
        <label htmlFor="filtro-de-status" className="form-label">
          Filtrar por situação
        </label>
        <select
          id="filtro-de-status"
          className="form-select"
          value={filtroDeStatus}
          onChange={aoMudarOFiltro}
        >
          <option value="">Todas</option>
          {statusParaFiltrar.map((status) => (
            <option key={status} value={status}>
              {rotuloDoStatus(status)}
            </option>
          ))}
        </select>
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
          {filtroDeStatus
            ? `Nenhum chamado com a situação "${rotuloDoStatus(filtroDeStatus)}".`
            : "Nenhum chamado foi aberto neste condomínio ainda."}
        </p>
      )}

      {chamados && chamados.length > 0 && (
        <>
          <p className="text-muted">
            {chamados.length === 1
              ? "1 chamado"
              : `${chamados.length} chamados`}
          </p>
          <div className="table-responsive">
            <table className="table table-striped align-middle">
              <thead>
                <tr>
                  <th>Nº</th>
                  <th>Título</th>
                  <th>Categoria</th>
                  <th>Morador</th>
                  <th>Situação</th>
                  <th>Prioridade</th>
                  <th>Aberto em</th>
                </tr>
              </thead>
              <tbody>
                {chamados.map((chamado) => (
                  <tr key={chamado.id}>
                    <td>{chamado.id}</td>
                    <td>
                      <Link to={`/chamados/${chamado.id}`}>
                        {chamado.titulo}
                      </Link>
                    </td>
                    <td>{rotuloDaCategoria(chamado.categoria)}</td>
                    <td>
                      {chamado.nomeDoMorador}
                      {chamado.unidadeDoMorador && (
                        <div className="small text-muted">
                          {chamado.unidadeDoMorador}
                        </div>
                      )}
                    </td>
                    <td>
                      <SeloDeStatus status={chamado.status} />
                    </td>
                    <td>
                      {chamado.prioridade
                        ? rotuloDaPrioridade(chamado.prioridade)
                        : "-"}
                    </td>
                    <td>{formatarDataEHora(chamado.criadoEm)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}
    </section>
  );
}
