package br.com.condofacil.chamado;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.condofacil.erro.RecursoNaoEncontradoExcecao;
import br.com.condofacil.usuario.Usuario;
import br.com.condofacil.usuario.UsuarioRepositorio;

/**
 * Regras da abertura de chamados pelo morador (US10).
 *
 * O morador e o condomínio do chamado são SEMPRE os do usuário logado: o
 * controlador entrega aqui os números lidos da sessão, nunca valores vindos do
 * JSON enviado pelo navegador.
 */
@Service
public class AberturaDeChamadoServico {

	private final UsuarioRepositorio usuarioRepositorio;
	private final ChamadoRepositorio chamadoRepositorio;

	public AberturaDeChamadoServico(UsuarioRepositorio usuarioRepositorio, ChamadoRepositorio chamadoRepositorio) {
		this.usuarioRepositorio = usuarioRepositorio;
		this.chamadoRepositorio = chamadoRepositorio;
	}

	@Transactional
	public ChamadoResposta abrir(Long idDoCondominio, Long idDoMorador, AberturaDeChamadoRequisicao requisicao) {

		Usuario morador = usuarioRepositorio.findByIdAndCondominioId(idDoMorador, idDoCondominio)
				.orElseThrow(() -> new RecursoNaoEncontradoExcecao("Usuário não encontrado."));

		Chamado novoChamado = new Chamado(morador.getCondominio(), morador, requisicao.titulo().trim(),
				requisicao.descricao().trim());
		novoChamado.setCategoria(requisicao.categoria());
		novoChamado.setLocalDoProblema(requisicao.localDoProblema().trim());
		novoChamado.setStatus(StatusDoChamado.ABERTO);

		Chamado chamadoGravado = chamadoRepositorio.save(novoChamado);
		return ChamadoResposta.deChamado(chamadoGravado);
	}
}