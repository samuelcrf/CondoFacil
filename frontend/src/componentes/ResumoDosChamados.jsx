import { useEffect, useState } from "react";

import {
  listarChamadosDoCondominio,
  listarMeusChamados,
} from "../servicos/servicoDeChamados.js";
import Icone from "./Icone.jsx";

export default function ResumoDosChamados({ perfil }) {
  // Lista recebida da API, ou null enquanto carrega (ou se der erro).
  const [chamados, setChamados] = useState(null);

  useEffect(() => {
    let componenteAindaExiste = true;
    const buscarChamados =
      perfil === "SINDICO" ? listarChamadosDoCondominio : listarMeusChamados;

    buscarChamados()
      .then((lista) => {
        if (componenteAindaExiste) {
          setChamados(lista);
        }
      })
      .catch(() => {});
    return () => {
      componenteAindaExiste = false;
    };
  }, [perfil]);

  if (chamados === null) {
    return null;
  }

  // Quantos chamados existem em cada status.
  function contarComStatus(status) {
    return chamados.filter((chamado) => chamado.status === status).length;
  }

  const cartoes = [
    {
      rotulo: "Total de chamados",
      numero: chamados.length,
      icone: "caixa",
      cor: "resumo-cinza",
    },
    {
      rotulo: "Abertos",
      numero: contarComStatus("ABERTO"),
      icone: "alerta",
      cor: "resumo-azul",
    },
    {
      rotulo: "Em andamento",
      numero: contarComStatus("EM_ANDAMENTO"),
      icone: "relogio",
      cor: "resumo-amarelo",
    },
    {
      rotulo: "Concluídos",
      numero: contarComStatus("CONCLUIDO"),
      icone: "check",
      cor: "resumo-verde",
    },
  ];

  return (
    <div className="row g-3 mb-4">
      {cartoes.map((cartao) => (
        <div key={cartao.rotulo} className="col-6 col-lg-3">
          <div className={`resumo ${cartao.cor}`}>
            <div className="resumo-icone">
              <Icone nome={cartao.icone} />
            </div>
            <div>
              <p className="resumo-numero">{cartao.numero}</p>
              <p className="resumo-rotulo">{cartao.rotulo}</p>
            </div>
          </div>
        </div>
      ))}
    </div>
  );
}
