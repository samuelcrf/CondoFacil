package br.com.condofacil.chamado;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.condofacil.erro.RecursoNaoEncontradoExcecao;

@Service
public class ConsultaDeChamadosServico {

	private final ChamadoRepositorio chamadoRepositorio;

	public ConsultaDeChamadosServico(ChamadoRepositorio chamadoRepositorio) {
		this.chamadoRepositorio = chamadoRepositorio;
	}

	@Transactional(readOnly = true)
	public List<ChamadoResposta> listarDoMorador(Long idDoCondominio, Long idDoMorador) {
		return chamadoRepositorio
				.findAllByCondominioIdAndMoradorIdOrderByCriadoEmDescIdDesc(idDoCondominio, idDoMorador).stream()
				.map(ChamadoResposta::deChamado).toList();
	}

	@Transactional(readOnly = true)
	public ChamadoResposta buscarDoMorador(Long idDoCondominio, Long idDoMorador, Long idDoChamado) {
		Chamado chamado = chamadoRepositorio.findByIdAndCondominioId(idDoChamado, idDoCondominio)
				.orElseThrow(() -> new RecursoNaoEncontradoExcecao("Chamado não encontrado."));

		if (!chamado.getMorador().getId().equals(idDoMorador)) {
			throw new AccessDeniedException("Chamado de outro morador.");
		}
		return ChamadoResposta.deChamado(chamado);
	}
}