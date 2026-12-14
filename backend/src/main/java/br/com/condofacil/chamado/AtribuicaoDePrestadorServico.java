package br.com.condofacil.chamado;

import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.condofacil.erro.DadosInvalidosExcecao;
import br.com.condofacil.erro.RecursoNaoEncontradoExcecao;
import br.com.condofacil.usuario.PerfilDeUsuario;
import br.com.condofacil.usuario.Usuario;
import br.com.condofacil.usuario.UsuarioRepositorio;

/**
 * Regras para o síndico atribuir um prestador a um chamado (US15).
 *
 * O condomínio vem da sessão do síndico. Ele só consegue alterar chamados do
 * próprio condomínio e só consegue escolher prestadores do próprio condomínio.
 */
@Service
public class AtribuicaoDePrestadorServico {

	private static final String CAMPO_DO_PRESTADOR = "idDoPrestador";

	private final ChamadoRepositorio chamadoRepositorio;
	private final UsuarioRepositorio usuarioRepositorio;

	public AtribuicaoDePrestadorServico(ChamadoRepositorio chamadoRepositorio, UsuarioRepositorio usuarioRepositorio) {
		this.chamadoRepositorio = chamadoRepositorio;
		this.usuarioRepositorio = usuarioRepositorio;
	}

	@Transactional
	public ChamadoResposta atribuir(Long idDoCondominio, Long idDoChamado, AtribuicaoDePrestadorRequisicao requisicao) {
		Chamado chamado = chamadoRepositorio.findByIdAndCondominioId(idDoChamado, idDoCondominio)
				.orElseThrow(() -> new RecursoNaoEncontradoExcecao("Chamado não encontrado."));

		Usuario prestador = buscarPrestadorAtivoDoCondominio(idDoCondominio, requisicao.idDoPrestador());

		chamado.setPrestador(prestador);

		// saveAndFlush grava agora, para que a data de atualização já venha correta na
		// resposta
		Chamado chamadoGravado = chamadoRepositorio.saveAndFlush(chamado);
		return ChamadoResposta.deChamado(chamadoGravado);
	}

	private Usuario buscarPrestadorAtivoDoCondominio(Long idDoCondominio, Long idDoPrestador) {
		Usuario prestador = usuarioRepositorio.findByIdAndCondominioId(idDoPrestador, idDoCondominio)
				.orElseThrow(() -> erroNoCampoDoPrestador("Prestador não encontrado."));

		if (prestador.getPerfil() != PerfilDeUsuario.PRESTADOR) {
			throw erroNoCampoDoPrestador("O usuário escolhido não é um prestador.");
		}
		if (!prestador.isAtivo()) {
			throw erroNoCampoDoPrestador("Este prestador está desativado e não pode receber chamados.");
		}
		return prestador;
	}

	private DadosInvalidosExcecao erroNoCampoDoPrestador(String mensagem) {
		return new DadosInvalidosExcecao(Map.of(CAMPO_DO_PRESTADOR, mensagem));
	}
}
