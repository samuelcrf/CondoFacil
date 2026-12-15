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
	public List<ChamadoResposta> listarDoPrestador(Long idDoCondominio, Long idDoPrestador) {
		return chamadoRepositorio
				.findAllByCondominioIdAndPrestadorIdOrderByCriadoEmDescIdDesc(idDoCondominio, idDoPrestador).stream()
				.map(ChamadoResposta::deChamado).toList();
	}

	@Transactional(readOnly = true)
	public List<ChamadoResposta> listarDoCondominio(Long idDoCondominio, StatusDoChamado status) {
		List<Chamado> chamados = (status == null)
				? chamadoRepositorio.findAllByCondominioIdOrderByCriadoEmDescIdDesc(idDoCondominio)
				: chamadoRepositorio.findAllByCondominioIdAndStatusOrderByCriadoEmDescIdDesc(idDoCondominio, status);
		return chamados.stream().map(ChamadoResposta::deChamado).toList();
	}

	@Transactional(readOnly = true)
	public ChamadoResposta buscarDoCondominio(Long idDoCondominio, Long idDoChamado) {
		Chamado chamado = chamadoRepositorio.findByIdAndCondominioId(idDoChamado, idDoCondominio)
				.orElseThrow(() -> new RecursoNaoEncontradoExcecao("Chamado não encontrado."));
		return ChamadoResposta.deChamado(chamado);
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

	@Transactional(readOnly = true)
	public ChamadoResposta buscarDoPrestador(Long idDoCondominio, Long idDoPrestador, Long idDoChamado) {
		Chamado chamado = chamadoRepositorio.findByIdAndCondominioId(idDoChamado, idDoCondominio)
				.orElseThrow(() -> new RecursoNaoEncontradoExcecao("Chamado não encontrado."));

		if (chamado.getPrestador() == null || !chamado.getPrestador().getId().equals(idDoPrestador)) {
			throw new AccessDeniedException("Chamado atribuído a outro prestador.");
		}
		return ChamadoResposta.deChamado(chamado);
	}

}