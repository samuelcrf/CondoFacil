package br.com.condofacil.chamado;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.condofacil.erro.RecursoNaoEncontradoExcecao;
import br.com.condofacil.usuario.PerfilDeUsuario;

@Service
public class ConsultaDeHistoricoDeStatusServico {

	private final AcessoAoChamado acessoAoChamado;
	private final HistoricoDeStatusDoChamadoRepositorio historicoRepositorio;

	public ConsultaDeHistoricoDeStatusServico(AcessoAoChamado acessoAoChamado,
			HistoricoDeStatusDoChamadoRepositorio historicoRepositorio) {
		this.acessoAoChamado = acessoAoChamado;
		this.historicoRepositorio = historicoRepositorio;
	}

	@Transactional(readOnly = true)
	public List<HistoricoDeStatusResposta> listar(Long idDoCondominio, Long idDoUsuario, PerfilDeUsuario perfil,
			Long idDoChamado) {
		Chamado chamado = acessoAoChamado.buscarVisivelPara(idDoCondominio, idDoUsuario, perfil, idDoChamado);
		return historicoRepositorio.findAllByChamadoIdOrderByAlteradoEmAscIdAsc(chamado.getId()).stream()
				.map(HistoricoDeStatusResposta::deHistorico).toList();
	}
}
