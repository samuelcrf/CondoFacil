import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import FormularioDeAtribuicaoDePrestador from "../componentes/FormularioDeAtribuicaoDePrestador.jsx";
import FormularioDePrioridadeEPrazo from "../componentes/FormularioDePrioridadeEPrazo.jsx";
import HistoricoDeStatus from "../componentes/HistoricoDeStatus.jsx";
import PainelDeStatusDoChamado from "../componentes/PainelDeStatusDoChamado.jsx";
import SeloDeStatus from "../componentes/SeloDeStatus.jsx";
import { useAutenticacao } from "../contexto/useAutenticacao.js";
import { consultarChamado } from "../servicos/servicoDeChamados.js";
import {
  formatarData,
  formatarDataEHora,
} from "../utilitarios/formatacaoDeDatas.js";
import { rotuloDaCategoria } from "../utilitarios/rotulosDeCategoria.js";
import { rotuloDaPrioridade } from "../utilitarios/rotulosDeStatusEPrioridade.js";

function mensagemParaOErro(erro) {
  if (erro.codigoHttp === 401) {
    return "Sua sessão expirou. Entre novamente.";
  }
  if (erro.codigoHttp === 403) {
    return "Você não tem permissão para ver este chamado.";
  }
  if (erro.codigoHttp === 404) {
    return "Chamado não encontrado.";
  }
  return erro.message;
}

export default function PaginaDeDetalheDoChamado() {
  // Número do chamado, lido do endereço da página.
  const { idDoChamado } = useParams();
  // O link de voltar leva para a lista do perfil de quem está vendo: o síndico tem a lista do condomínio.
  const { usuarioLogado } = useAutenticacao();
  const ehSindico = usuarioLogado?.perfil === "SINDICO";
  // Dados recebidos da API, ou null enquanto carrega (ou se der erro).
  const [chamado, setChamado] = useState(null);
  const [mensagemDeErro, setMensagemDeErro] = useState("");

  useEffect(() => {
    let componenteAindaExiste = true;
    consultarChamado(idDoChamado)
      .then((dados) => {
        if (componenteAindaExiste) {
          setChamado(dados);
        }
      })
      .catch((erro) => {
        if (componenteAindaExiste) {
          setMensagemDeErro(mensagemParaOErro(erro));
        }
      });
    return () => {
      componenteAindaExiste = false;
    };
  }, [idDoChamado]);

  return (
    <section>
      <p>
        {ehSindico ? (
          <Link to="/chamados-do-condominio">
            &larr; Voltar para os chamados do condomínio
          </Link>
        ) : (
          <Link to="/chamados">&larr; Voltar para meus chamados</Link>
        )}
      </p>

      {mensagemDeErro && (
        <div className="alert alert-danger" role="alert">
          {mensagemDeErro}{" "}
          {mensagemDeErro.includes("sessão") && (
            <Link to="/login">Ir para o login</Link>
          )}
        </div>
      )}

      {!mensagemDeErro && chamado === null && (
        <p className="text-muted">Carregando...</p>
      )}

      {chamado && (
        <>
          <h1 className="h3">
            Chamado nº {chamado.id}: {chamado.titulo}
          </h1>
          <p>
            <SeloDeStatus status={chamado.status} />
          </p>

          <dl className="row" style={{ maxWidth: "45rem" }}>
            <dt className="col-sm-4">Categoria</dt>
            <dd className="col-sm-8">{rotuloDaCategoria(chamado.categoria)}</dd>

            <dt className="col-sm-4">Local do problema</dt>
            <dd className="col-sm-8">{chamado.localDoProblema ?? "-"}</dd>

            <dt className="col-sm-4">Descrição</dt>
            {/* pre-wrap mantém as quebras de linha que o morador digitou */}
            <dd className="col-sm-8" style={{ whiteSpace: "pre-wrap" }}>
              {chamado.descricao}
            </dd>

            <dt className="col-sm-4">Aberto por</dt>
            <dd className="col-sm-8">
              {chamado.nomeDoMorador}
              {chamado.unidadeDoMorador && ` (${chamado.unidadeDoMorador})`}
            </dd>

            <dt className="col-sm-4">Prioridade</dt>
            <dd className="col-sm-8">
              {chamado.prioridade
                ? rotuloDaPrioridade(chamado.prioridade)
                : "Ainda não definida"}
            </dd>

            <dt className="col-sm-4">Prazo</dt>
            <dd className="col-sm-8">
              {chamado.prazo
                ? formatarData(chamado.prazo)
                : "Sem prazo definido"}
            </dd>

            <dt className="col-sm-4">Prestador</dt>
            <dd className="col-sm-8">
              {chamado.nomeDoPrestador ?? "Ainda não atribuído"}
            </dd>

            <dt className="col-sm-4">Aberto em</dt>
            <dd className="col-sm-8">{formatarDataEHora(chamado.criadoEm)}</dd>

            <dt className="col-sm-4">Última atualização</dt>
            <dd className="col-sm-8">
              {formatarDataEHora(chamado.atualizadoEm)}
            </dd>
          </dl>
          <PainelDeStatusDoChamado chamado={chamado} aoMudar={setChamado} />
          {ehSindico && (
            <FormularioDePrioridadeEPrazo
              chamado={chamado}
              aoSalvar={setChamado}
            />
          )}

          {ehSindico && (
            <FormularioDeAtribuicaoDePrestador
              chamado={chamado}
              aoSalvar={setChamado}
            />
          )}
          <HistoricoDeStatus chamado={chamado} />
        </>
      )}
    </section>
  );
}
