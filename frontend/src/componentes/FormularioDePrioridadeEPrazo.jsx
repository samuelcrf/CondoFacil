import { useState } from "react";
import { Link } from "react-router-dom";

import CampoDeFormulario from "./CampoDeFormulario.jsx";
import { definirPrioridadeEPrazo } from "../servicos/servicoDeChamados.js";
import { prioridadesDeChamado } from "../utilitarios/rotulosDeStatusEPrioridade.js";

export default function FormularioDePrioridadeEPrazo({ chamado, aoSalvar }) {
  // O que está escolhido nos campos. Começa com os valores atuais do chamado ('' = ainda não definido).
  const [prioridade, setPrioridade] = useState(chamado.prioridade ?? "");
  const [prazo, setPrazo] = useState(chamado.prazo ?? "");
  // Mensagem de erro de cada campo, ex.: { prazo: 'O prazo não pode ser uma data que já passou.' }
  const [errosPorCampo, setErrosPorCampo] = useState({});
  const [mensagemDeErro, setMensagemDeErro] = useState("");
  const [mensagemDeSucesso, setMensagemDeSucesso] = useState("");
  // true enquanto o pedido está em andamento (desabilita o botão).
  const [enviando, setEnviando] = useState(false);

  /** Chamada ao trocar a prioridade ou a data: limpa os avisos antigos para não confundir. */
  function aoAlterarPrioridade(evento) {
    setPrioridade(evento.target.value);
    setMensagemDeSucesso("");
  }

  function aoAlterarPrazo(evento) {
    setPrazo(evento.target.value);
    setMensagemDeSucesso("");
  }

  /** Chamada ao clicar em "Salvar". */
  async function aoEnviarFormulario(evento) {
    // Impede o comportamento padrão do navegador (recarregar a página).
    evento.preventDefault();
    setMensagemDeErro("");
    setMensagemDeSucesso("");
    setErrosPorCampo({});
    setEnviando(true);

    try {
      // Prazo vazio vira null, que significa "chamado sem prazo".
      const chamadoAtualizado = await definirPrioridadeEPrazo(chamado.id, {
        prioridade: prioridade || null,
        prazo: prazo || null,
      });
      aoSalvar(chamadoAtualizado);
      setMensagemDeSucesso("Prioridade e prazo salvos.");
    } catch (erro) {
      // 401 = a sessão expirou (passaram 30 minutos sem uso).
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
      <h2 className="h5">Prioridade e prazo</h2>
      <p className="text-muted">
        Defina a urgência do chamado e, se quiser, a data limite para
        resolvê-lo.
      </p>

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
        <label htmlFor="campo-prioridade" className="form-label">
          Prioridade <span className="text-danger">*</span>
        </label>
        <select
          id="campo-prioridade"
          name="prioridade"
          className={
            errosPorCampo.prioridade ? "form-select is-invalid" : "form-select"
          }
          value={prioridade}
          onChange={aoAlterarPrioridade}
          required
        >
          <option value="">Selecione...</option>
          {prioridadesDeChamado.map((opcao) => (
            <option key={opcao.valor} value={opcao.valor}>
              {opcao.rotulo}
            </option>
          ))}
        </select>
        {errosPorCampo.prioridade && (
          <div className="invalid-feedback">{errosPorCampo.prioridade}</div>
        )}
      </div>

      <CampoDeFormulario
        rotulo="Prazo"
        nome="prazo"
        tipo="date"
        valor={prazo}
        aoAlterar={aoAlterarPrazo}
        erro={errosPorCampo.prazo}
        dica="Opcional. Não pode ser uma data que já passou. Deixe vazio para ficar sem prazo."
      />

      <div>
        <button type="submit" className="btn btn-primary" disabled={enviando}>
          {enviando ? "Salvando..." : "Salvar prioridade e prazo"}
        </button>
      </div>
    </form>
  );
}
