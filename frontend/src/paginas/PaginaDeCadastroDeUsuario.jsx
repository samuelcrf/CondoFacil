import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";

import CampoDeFormulario from "../componentes/CampoDeFormulario.jsx";
import { cadastrarUsuario } from "../servicos/servicoDeUsuarios.js";
import { rotuloDoPerfil } from "../utilitarios/rotulosDePerfil.js";

// Valores iniciais do formulário: o perfil começa como morador e os demais campos vazios.
const formularioVazio = {
  perfil: "MORADOR",
  nome: "",
  email: "",
  telefone: "",
  unidade: "",
  especialidade: "",
  senha: "",
  confirmacaoDaSenha: "",
};

export default function PaginaDeCadastroDeUsuario() {
  const navegarPara = useNavigate();

  // O que o síndico digitou em cada campo
  const [formulario, setFormulario] = useState(formularioVazio);
  // Mensagem de erro de cada campo
  const [errosPorCampo, setErrosPorCampo] = useState({});
  //mensagem de erro geral, mostrada no topo do formulário
  const [mensagemDeErro, setMensagemDeErro] = useState("");
  // true enquanto o pedido está em andamento
  const [enviando, setEnviando] = useState(false);

  function aoAlterarCampo(evento) {
    const { name: nomeDoCampo, value: novoValor } = evento.target;
    setFormulario({ ...formulario, [nomeDoCampo]: novoValor });
  }

  async function aoEnviarFormulario(evento) {
    // Impede o comportamento padrão do navegador (recarregar a página).
    evento.preventDefault();
    setMensagemDeErro("");
    setErrosPorCampo({});

    // Conferência feita só no front-end: a API não recebe a confirmação da senha.
    if (formulario.senha !== formulario.confirmacaoDaSenha) {
      setErrosPorCampo({ confirmacaoDaSenha: "As senhas não são iguais." });
      return;
    }

    setEnviando(true);
    try {
      const dadosParaEnviar = {
        perfil: formulario.perfil,
        nome: formulario.nome,
        email: formulario.email,
        senha: formulario.senha,
        telefone: formulario.telefone,
      };

      if (formulario.perfil === "MORADOR") {
        dadosParaEnviar.unidade = formulario.unidade;
      } else {
        dadosParaEnviar.especialidade = formulario.especialidade;
      }

      const usuarioCadastrado = await cadastrarUsuario(dadosParaEnviar);

      navegarPara("/usuarios", {
        state: {
          mensagemDeSucesso: `${rotuloDoPerfil(usuarioCadastrado.perfil)} ${usuarioCadastrado.nome} cadastrado com sucesso.`,
        },
      });
    } catch (erro) {
      setMensagemDeErro(
        erro.codigoHttp === 401
          ? "Sua sessão expirou. Entre novamente."
          : erro.message,
      );
      setErrosPorCampo(erro.errosPorCampo ?? {});
      setEnviando(false);
    }
  }

  const ehMorador = formulario.perfil === "MORADOR";

  return (
    <section>
      <h1 className="h3">Novo usuário</h1>
      <p className="text-muted">
        Cadastre um morador ou prestador do seu condomínio. Campos com * são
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
          <label htmlFor="campo-perfil" className="form-label">
            Perfil <span className="text-danger">*</span>
          </label>
          <select
            id="campo-perfil"
            name="perfil"
            className={
              errosPorCampo.perfil ? "form-select is-invalid" : "form-select"
            }
            value={formulario.perfil}
            onChange={aoAlterarCampo}
          >
            <option value="MORADOR">{rotuloDoPerfil("MORADOR")}</option>
            <option value="PRESTADOR">{rotuloDoPerfil("PRESTADOR")}</option>
          </select>
          {errosPorCampo.perfil && (
            <div className="invalid-feedback">{errosPorCampo.perfil}</div>
          )}
        </div>

        <CampoDeFormulario
          rotulo="Nome completo"
          nome="nome"
          valor={formulario.nome}
          aoAlterar={aoAlterarCampo}
          erro={errosPorCampo.nome}
          obrigatorio
          tamanhoMaximo={150}
          autoCompletar="off"
        />
        <CampoDeFormulario
          rotulo="E-mail"
          nome="email"
          tipo="email"
          valor={formulario.email}
          aoAlterar={aoAlterarCampo}
          erro={errosPorCampo.email}
          obrigatorio
          tamanhoMaximo={150}
          dica="Será usado para entrar no sistema."
          autoCompletar="off"
        />
        <CampoDeFormulario
          rotulo="Telefone"
          nome="telefone"
          tipo="tel"
          valor={formulario.telefone}
          aoAlterar={aoAlterarCampo}
          erro={errosPorCampo.telefone}
          tamanhoMaximo={20}
          autoCompletar="off"
        />

        {/* Só um dos dois campos abaixo aparece, conforme o perfil escolhido. */}
        {ehMorador ? (
          <CampoDeFormulario
            rotulo="Unidade"
            nome="unidade"
            valor={formulario.unidade}
            aoAlterar={aoAlterarCampo}
            erro={errosPorCampo.unidade}
            obrigatorio
            tamanhoMaximo={50}
            dica="Ex.: Bloco A, apto 101."
            autoCompletar="off"
          />
        ) : (
          <CampoDeFormulario
            rotulo="Especialidade"
            nome="especialidade"
            valor={formulario.especialidade}
            aoAlterar={aoAlterarCampo}
            erro={errosPorCampo.especialidade}
            obrigatorio
            tamanhoMaximo={100}
            dica="Ex.: Hidráulica, elétrica, limpeza."
            autoCompletar="off"
          />
        )}

        <CampoDeFormulario
          rotulo="Senha inicial"
          nome="senha"
          tipo="password"
          valor={formulario.senha}
          aoAlterar={aoAlterarCampo}
          erro={errosPorCampo.senha}
          obrigatorio
          tamanhoMinimo={8}
          tamanhoMaximo={72}
          dica="De 8 a 72 caracteres. A pessoa usará esta senha no primeiro acesso."
          autoCompletar="new-password"
        />
        <CampoDeFormulario
          rotulo="Confirmar senha"
          nome="confirmacaoDaSenha"
          tipo="password"
          valor={formulario.confirmacaoDaSenha}
          aoAlterar={aoAlterarCampo}
          erro={errosPorCampo.confirmacaoDaSenha}
          obrigatorio
          autoCompletar="new-password"
        />

        <button
          type="submit"
          className="btn btn-primary me-2"
          disabled={enviando}
        >
          {enviando ? "Cadastrando..." : "Cadastrar"}
        </button>
        <Link to="/usuarios" className="btn btn-outline-secondary">
          Cancelar
        </Link>
      </form>
    </section>
  );
}
