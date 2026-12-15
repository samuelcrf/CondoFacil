import { useEffect, useState } from "react";

import { listarHistoricoDeStatus } from "../servicos/servicoDeChamados.js";
import { formatarDataEHora } from "../utilitarios/formatacaoDeDatas.js";
import { rotuloDoPerfil } from "../utilitarios/rotulosDePerfil.js";
import { rotuloDoStatus } from "../utilitarios/rotulosDeStatusEPrioridade.js";

export default function HistoricoDeStatus({ chamado }) {
  // Lista recebida da API, ou null enquanto carrega.
  const [mudancas, setMudancas] = useState(null);
  const [mensagemDeErro, setMensagemDeErro] = useState("");

  useEffect(() => {
    let componenteAindaExiste = true;
    listarHistoricoDeStatus(chamado.id)
      .then((lista) => {
        if (componenteAindaExiste) {
          setMensagemDeErro("");
          setMudancas(lista);
        }
      })
      .catch((erro) => {
        if (componenteAindaExiste) {
          setMensagemDeErro(erro.message);
        }
      });
    return () => {
      componenteAindaExiste = false;
    };
  }, [chamado.id, chamado.status]);

  return (
    <section aria-label="Histórico de status">
      <h2 className="h5">Histórico de status</h2>

      {mensagemDeErro && (
        <div className="alert alert-danger" role="alert">
          {mensagemDeErro}
        </div>
      )}

      {!mensagemDeErro && mudancas === null && (
        <p className="text-muted">Carregando...</p>
      )}

      {mudancas && mudancas.length === 0 && (
        <p className="text-muted">O status deste chamado ainda não mudou.</p>
      )}

      {mudancas && mudancas.length > 0 && (
        <ul
          className="list-group historico-de-status"
          style={{ maxWidth: "45rem" }}
        >
          {mudancas.map((mudanca) => (
            <li key={mudanca.id} className="list-group-item">
              <strong>{rotuloDoStatus(mudanca.statusAnterior)}</strong>
              {" → "}
              <strong>{rotuloDoStatus(mudanca.statusNovo)}</strong>
              <div className="text-muted small">
                {mudanca.nomeDoAutor} ({rotuloDoPerfil(mudanca.perfilDoAutor)})
                em {formatarDataEHora(mudanca.alteradoEm)}
              </div>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
