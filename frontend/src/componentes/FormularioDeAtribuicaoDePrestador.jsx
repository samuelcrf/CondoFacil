import { useEffect, useState } from "react";
import { Link } from "react-router-dom";

import { atribuirPrestador } from "../servicos/servicoDeChamados.js";
import { listarUsuariosDoCondominio } from "../servicos/servicoDeUsuarios.js";

export default function FormularioDeAtribuicaoDePrestador({
  chamado,
  aoSalvar,
}) {
  const [prestadoresAtivos, setPrestadoresAtivos] = useState(null);
  const [mensagemDeErroDaLista, setMensagemDeErroDaLista] = useState("");

  const [idEscolhido, setIdEscolhido] = useState(null);
  const [errosPorCampo, setErrosPorCampo] = useState({});
  const [mensagemDeErro, setMensagemDeErro] = useState("");
  const [mensagemDeSucesso, setMensagemDeSucesso] = useState("");
  // true enquanto o pedido está em andamento (desabilita o botão).
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    let componenteAindaExiste = true;
    listarUsuariosDoCondominio()
      .then((usuarios) => {
        if (componenteAindaExiste) {
          setPrestadoresAtivos(
            usuarios.filter(
              (usuario) => usuario.perfil === "PRESTADOR" && usuario.ativo,
            ),
          );
        }
      })
      .catch((erro) => {
        if (componenteAindaExiste) {
          setMensagemDeErroDaLista(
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

  // true quando o chamado já tem um prestador atribuído
  const chamadoTemPrestador = Boolean(chamado.idDoPrestador);

  const prestadorAtualEstaDesativado =
    prestadoresAtivos !== null &&
    chamadoTemPrestador &&
    !prestadoresAtivos.some(
      (prestador) => prestador.id === chamado.idDoPrestador,
    );

  const valorDaLista =
    idEscolhido ??
    (chamadoTemPrestador && !prestadorAtualEstaDesativado
      ? String(chamado.idDoPrestador)
      : "");

  function aoEscolherPrestador(evento) {
    setIdEscolhido(evento.target.value);
    setMensagemDeSucesso("");
  }

  async function aoEnviarFormulario(evento) {
    // Impede o comportamento padrão do navegador (recarregar a página).
    evento.preventDefault();
    setMensagemDeErro("");
    setMensagemDeSucesso("");
    setErrosPorCampo({});
    setEnviando(true);

    try {
      const chamadoAtualizado = await atribuirPrestador(
        chamado.id,
        valorDaLista ? Number(valorDaLista) : null,
      );
      aoSalvar(chamadoAtualizado);
      setMensagemDeSucesso("Prestador atribuído.");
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

  return (
    <form
      onSubmit={aoEnviarFormulario}
      className="card card-body mt-4"
      style={{ maxWidth: "45rem" }}
    >
      <h2 className="h5">Prestador responsável</h2>
      <p className="text-muted">
        Escolha quem vai cuidar deste chamado. Só aparecem prestadores ativos.
      </p>

      {mensagemDeErroDaLista && (
        <div className="alert alert-danger" role="alert">
          {mensagemDeErroDaLista}{" "}
          {mensagemDeErroDaLista.includes("sessão") && (
            <Link to="/login">Ir para o login</Link>
          )}
        </div>
      )}

      {!mensagemDeErroDaLista && prestadoresAtivos === null && (
        <p className="text-muted">Carregando prestadores...</p>
      )}

      {prestadorAtualEstaDesativado && (
        <div className="alert alert-warning" role="alert">
          O prestador atual ({chamado.nomeDoPrestador}) está desativado. Escolha
          outro prestador.
        </div>
      )}

      {prestadoresAtivos && prestadoresAtivos.length === 0 && (
        <p>
          Nenhum prestador ativo cadastrado.{" "}
          <Link to="/usuarios/novo">Cadastrar um prestador</Link>
        </p>
      )}

      {prestadoresAtivos && prestadoresAtivos.length > 0 && (
        <>
          {mensagemDeErro && (
            <div className="alert alert-danger" role="alert">
              {mensagemDeErro}{" "}
              {mensagemDeErro.includes("sessão") && (
                <Link to="/login">Ir para o login</Link>
              )}
            </div>
          )}
          {mensagemDeSucesso && (
            <div className="alert alert-success" role="status">
              {mensagemDeSucesso}
            </div>
          )}

          <div className="mb-3">
            <label htmlFor="campo-prestador" className="form-label">
              Prestador <span className="text-danger">*</span>
            </label>
            <select
              id="campo-prestador"
              name="idDoPrestador"
              className={
                errosPorCampo.idDoPrestador
                  ? "form-select is-invalid"
                  : "form-select"
              }
              value={valorDaLista}
              onChange={aoEscolherPrestador}
              required
            >
              <option value="">Selecione...</option>
              {prestadoresAtivos.map((prestador) => (
                <option key={prestador.id} value={String(prestador.id)}>
                  {prestador.nome}
                  {prestador.especialidade && ` (${prestador.especialidade})`}
                </option>
              ))}
            </select>
            {errosPorCampo.idDoPrestador && (
              <div className="invalid-feedback">
                {errosPorCampo.idDoPrestador}
              </div>
            )}
          </div>

          <div>
            <button
              type="submit"
              className="btn btn-primary"
              disabled={enviando}
            >
              {enviando ? "Salvando..." : "Atribuir prestador"}
            </button>
          </div>
        </>
      )}
    </form>
  );
}
