import { useState } from "react";
import { Link } from "react-router-dom";

import CampoDeFormulario from "../componentes/CampoDeFormulario.jsx";
import { abrirChamado } from "../servicos/servicoDeChamados.js";
import {
  categoriasDeChamado,
  rotuloDaCategoria,
} from "../utilitarios/rotulosDeCategoria.js";

// Valores iniciais do formulário, todos os campos vazios
const formularioVazio = {
  categoria: "",
  titulo: "",
  descricao: "",
  localDoProblema: "",
};

export default function PaginaDeAberturaDeChamado() {
  const [formulario, setFormulario] = useState(formularioVazio);

  const [errosPorCampo, setErrosPorCampo] = useState({});

  const [mensagemDeErro, setMensagemDeErro] = useState("");

  const [enviando, setEnviando] = useState(false);

  const [chamadoAberto, setChamadoAberto] = useState(null);

  /** Chamada a cada tecla digitada (ou ao trocar a categoria): atualiza só o campo que mudou. */
  function aoAlterarCampo(evento) {
    const { name: nomeDoCampo, value: novoValor } = evento.target;
    setFormulario({ ...formulario, [nomeDoCampo]: novoValor });
  }

  /** Chamada ao clicar em "Abrir chamado". */
  async function aoEnviarFormulario(evento) {
    // Impede o comportamento padrão do navegador (recarregar a página).
    evento.preventDefault();
    setMensagemDeErro("");
    setErrosPorCampo({});
    setEnviando(true);

    try {
      const chamadoCriado = await abrirChamado(formulario);
      setChamadoAberto(chamadoCriado);
      setFormulario(formularioVazio);
    } catch (erro) {
      setMensagemDeErro(
        erro.codigoHttp === 401
          ? "Sua sessão expirou. Entre novamente."
          : erro.message,
      );
      setErrosPorCampo(erro.errosPorCampo ?? {});
    } finally {
      setEnviando(false);
    }
  }

  // Chamada ao clicar em "Abrir outro chamado": volta ao formulário vazio.
  function aoAbrirOutroChamado() {
    setChamadoAberto(null);
  }

  // ---- Confirmação (depois de abrir com sucesso) ----
  if (chamadoAberto) {
    return (
      <section>
        <h1 className="h3">Chamado aberto</h1>
        <div className="alert alert-success" role="status">
          Chamado nº {chamadoAberto.id} aberto com sucesso. O síndico já pode
          vê-lo.
        </div>

        <dl className="row" style={{ maxWidth: "40rem" }}>
          <dt className="col-sm-3">Categoria</dt>
          <dd className="col-sm-9">
            {rotuloDaCategoria(chamadoAberto.categoria)}
          </dd>
          <dt className="col-sm-3">Título</dt>
          <dd className="col-sm-9">{chamadoAberto.titulo}</dd>
          <dt className="col-sm-3">Local</dt>
          <dd className="col-sm-9">{chamadoAberto.localDoProblema}</dd>
          <dt className="col-sm-3">Situação</dt>
          <dd className="col-sm-9">
            <span className="badge text-bg-primary">Aberto</span>
          </dd>
        </dl>

        <button
          type="button"
          className="btn btn-primary me-2"
          onClick={aoAbrirOutroChamado}
        >
          Abrir outro chamado
        </button>
        <Link to="/chamados" className="btn btn-outline-secondary">
          Ver meus chamados
        </Link>
      </section>
    );
  }

  // ---- Formulário ----
  return (
    <section>
      <h1 className="h3">Novo chamado</h1>
      <p className="text-muted">
        Conte ao síndico o que precisa de manutenção. Campos com * são
        obrigatórios.
      </p>

      {mensagemDeErro && (
        <div className="alert alert-danger" role="alert">
          {mensagemDeErro}{" "}
          {mensagemDeErro.includes("sessão") && (
            <Link to="/login">Ir para o login</Link>
          )}
        </div>
      )}

      <form onSubmit={aoEnviarFormulario} style={{ maxWidth: "40rem" }}>
        <div className="mb-3">
          <label htmlFor="campo-categoria" className="form-label">
            Categoria <span className="text-danger">*</span>
          </label>
          <select
            id="campo-categoria"
            name="categoria"
            className={
              errosPorCampo.categoria ? "form-select is-invalid" : "form-select"
            }
            value={formulario.categoria}
            onChange={aoAlterarCampo}
            required
          >
            <option value="">Selecione...</option>
            {categoriasDeChamado.map((categoria) => (
              <option key={categoria.valor} value={categoria.valor}>
                {categoria.rotulo}
              </option>
            ))}
          </select>
          {errosPorCampo.categoria && (
            <div className="invalid-feedback">{errosPorCampo.categoria}</div>
          )}
        </div>

        <CampoDeFormulario
          rotulo="Título"
          nome="titulo"
          valor={formulario.titulo}
          aoAlterar={aoAlterarCampo}
          erro={errosPorCampo.titulo}
          obrigatorio
          tamanhoMaximo={150}
          dica="Um resumo curto. Ex.: Vazamento na garagem."
          autoCompletar="off"
        />
        <CampoDeFormulario
          rotulo="Descrição"
          nome="descricao"
          tipo="textarea"
          linhas={5}
          valor={formulario.descricao}
          aoAlterar={aoAlterarCampo}
          erro={errosPorCampo.descricao}
          obrigatorio
          tamanhoMaximo={2000}
          dica="Explique o que está acontecendo, desde quando e se há risco."
        />
        <CampoDeFormulario
          rotulo="Local do problema"
          nome="localDoProblema"
          valor={formulario.localDoProblema}
          aoAlterar={aoAlterarCampo}
          erro={errosPorCampo.localDoProblema}
          obrigatorio
          tamanhoMaximo={150}
          dica="Ex.: Garagem, vaga 12 / Corredor do 3º andar."
          autoCompletar="off"
        />

        <button
          type="submit"
          className="btn btn-primary me-2"
          disabled={enviando}
        >
          {enviando ? "Abrindo..." : "Abrir chamado"}
        </button>
        <Link to="/" className="btn btn-outline-secondary">
          Cancelar
        </Link>
      </form>
    </section>
  );
}
