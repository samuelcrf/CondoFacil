package br.com.condofacil.chamado;

import java.util.List;
import java.util.Map;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.condofacil.erro.DadosInvalidosExcecao;
import br.com.condofacil.erro.RecursoNaoEncontradoExcecao;
import br.com.condofacil.usuario.PerfilDeUsuario;
import br.com.condofacil.usuario.Usuario;
import br.com.condofacil.usuario.UsuarioRepositorio;

@Service
public class MudancaDeStatusServico {

	private static final String CAMPO_DO_STATUS = "status";

	private final AcessoAoChamado acessoAoChamado;
	private final ChamadoRepositorio chamadoRepositorio;
	private final UsuarioRepositorio usuarioRepositorio;
	private final HistoricoDeStatusDoChamadoRepositorio historicoRepositorio;

	public MudancaDeStatusServico(AcessoAoChamado acessoAoChamado, ChamadoRepositorio chamadoRepositorio,
			UsuarioRepositorio usuarioRepositorio, HistoricoDeStatusDoChamadoRepositorio historicoRepositorio) {
		this.acessoAoChamado = acessoAoChamado;
		this.chamadoRepositorio = chamadoRepositorio;
		this.usuarioRepositorio = usuarioRepositorio;
		this.historicoRepositorio = historicoRepositorio;
	}

	@Transactional
	public ChamadoResposta mudar(Long idDoCondominio, Long idDoUsuario, PerfilDeUsuario perfil, Long idDoChamado,
			StatusDoChamado novoStatus) {
		Chamado chamado = acessoAoChamado.buscarVisivelPara(idDoCondominio, idDoUsuario, perfil, idDoChamado);
		StatusDoChamado statusAtual = chamado.getStatus();

		if (novoStatus == statusAtual) {
			throw erroNoCampoDoStatus(
					"O chamado já está no status \"" + RegrasDeTransicaoDeStatus.rotuloDoStatus(statusAtual) + "\".");
		}

		if (!RegrasDeTransicaoDeStatus.algumPerfilPodeMudar(statusAtual, novoStatus)) {
			throw erroNoCampoDoStatus(
					"Não é possível mudar o chamado de \"" + RegrasDeTransicaoDeStatus.rotuloDoStatus(statusAtual)
							+ "\" para \"" + RegrasDeTransicaoDeStatus.rotuloDoStatus(novoStatus) + "\".");
		}

		if (!RegrasDeTransicaoDeStatus.perfilPodeMudar(perfil, statusAtual, novoStatus)) {
			throw new AccessDeniedException("O perfil " + perfil + " não pode fazer esta mudança de status.");
		}

		if (novoStatus == StatusDoChamado.EM_ANDAMENTO && chamado.getPrestador() == null) {
			throw erroNoCampoDoStatus("Atribua um prestador ao chamado antes de iniciar o atendimento.");
		}

		Usuario autor = usuarioRepositorio.findByIdAndCondominioId(idDoUsuario, idDoCondominio)
				.orElseThrow(() -> new RecursoNaoEncontradoExcecao("Usuário não encontrado."));

		chamado.setStatus(novoStatus);
		historicoRepositorio.save(new HistoricoDeStatusDoChamado(chamado, statusAtual, novoStatus, autor));

		Chamado chamadoGravado = chamadoRepositorio.saveAndFlush(chamado);
		return ChamadoResposta.deChamado(chamadoGravado);
	}

	@Transactional(readOnly = true)
	public List<StatusDoChamado> listarStatusPermitidos(Long idDoCondominio, Long idDoUsuario, PerfilDeUsuario perfil,
			Long idDoChamado) {
		Chamado chamado = acessoAoChamado.buscarVisivelPara(idDoCondominio, idDoUsuario, perfil, idDoChamado);
		return RegrasDeTransicaoDeStatus.statusPermitidos(perfil, chamado.getStatus());
	}

	private DadosInvalidosExcecao erroNoCampoDoStatus(String mensagem) {
		return new DadosInvalidosExcecao(Map.of(CAMPO_DO_STATUS, mensagem));
	}
}
