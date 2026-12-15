import { useEffect, useState } from "react";

import {
  listarStatusPermitidos,
  mudarStatusDoChamado,
} from "../servicos/servicoDeChamados.js";
import {
  classeDoBotaoDeStatus,
  rotuloDaAcaoDeStatus,
} from "../utilitarios/rotulosDeStatusEPrioridade.js";

export default function PainelDeStatusDoChamado({ chamado, aoMudar }) {
  const [statusPermitidos, setStatusPermitidos] = useState(null);
  const [mudancaEmAndamento, setMudancaEmAndamento] = useState(false);
  const [mensagemDeErro, setMensagemDeErro] = useState("");

  // Recarrega os botões sempre que o chamado ou o status dele muda
  useEffect(() => {
    let componenteAindaExiste = true;
    listarStatusPermitidos(chamado.id)
      .then((lista) => {
        if (componenteAindaExiste) {
          setStatusPermitidos(lista);
        }
      })
      .catch(() => {
        // Sem a lista não mostramos botões; a página continua utilizável para leitura.
        if (componenteAindaExiste) {
          setStatusPermitidos([]);
        }
      });
    return () => {
      componenteAindaExiste = false;
    };
  }, [chamado.id, chamado.status]);

  async function aoClicarEmUmaAcao(statusDeDestino) {
    // Cancelar não tem volta (o chamado cancelado é final), então pedimos confirmação.
    if (
      statusDeDestino === "CANCELADO" &&
      !window.confirm("Deseja mesmo cancelar este chamado?")
    ) {
      return;
    }

    setMensagemDeErro("");
    setMudancaEmAndamento(true);
    try {
      const chamadoAtualizado = await mudarStatusDoChamado(
        chamado.id,
        statusDeDestino,
      );
      aoMudar(chamadoAtualizado);
    } catch (erro) {
      setMensagemDeErro(
        erro.codigoHttp === 401
          ? "Sua sessão expirou. Entre novamente."
          : (erro.errosPorCampo?.status ?? erro.message),
      );
    } finally {
      setMudancaEmAndamento(false);
    }
  }

  if (statusPermitidos === null || statusPermitidos.length === 0) {
    return null;
  }

  return (
    <section className="mb-4" aria-label="Ações do chamado">
      <h2 className="h5">Ações</h2>

      {mensagemDeErro && (
        <div className="alert alert-danger" role="alert">
          {mensagemDeErro}
        </div>
      )}

      <div className="d-flex flex-wrap gap-2">
        {statusPermitidos.map((statusDeDestino) => (
          <button
            key={statusDeDestino}
            type="button"
            className={`btn ${classeDoBotaoDeStatus(statusDeDestino)}`}
            disabled={mudancaEmAndamento}
            onClick={() => aoClicarEmUmaAcao(statusDeDestino)}
          >
            {rotuloDaAcaoDeStatus(chamado.status, statusDeDestino)}
          </button>
        ))}
      </div>
    </section>
  );
}
