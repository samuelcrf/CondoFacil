package br.com.condofacil.chamado;

import java.time.LocalDate;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.condofacil.erro.DadosInvalidosExcecao;
import br.com.condofacil.erro.RecursoNaoEncontradoExcecao;

@Service
public class DefinicaoDePrioridadeEPrazoServico {

	private final ChamadoRepositorio chamadoRepositorio;

	public DefinicaoDePrioridadeEPrazoServico(ChamadoRepositorio chamadoRepositorio) {
		this.chamadoRepositorio = chamadoRepositorio;
	}

	@Transactional
	public ChamadoResposta definir(Long idDoCondominio, Long idDoChamado,
			DefinicaoDePrioridadeEPrazoRequisicao requisicao) {
		Chamado chamado = chamadoRepositorio.findByIdAndCondominioId(idDoChamado, idDoCondominio)
				.orElseThrow(() -> new RecursoNaoEncontradoExcecao("Chamado não encontrado."));

		validarPrazo(requisicao.prazo(), chamado.getPrazo());

		chamado.setPrioridade(requisicao.prioridade());
		chamado.setPrazo(requisicao.prazo());

		// saveAndFlush grava agora, para que a data de atualização já venha correta na
		// resposta
		Chamado chamadoGravado = chamadoRepositorio.saveAndFlush(chamado);
		return ChamadoResposta.deChamado(chamadoGravado);
	}

	private void validarPrazo(LocalDate novoPrazo, LocalDate prazoAtual) {
		if (novoPrazo == null || novoPrazo.equals(prazoAtual)) {
			return;
		}
		if (novoPrazo.isBefore(LocalDate.now())) {
			throw new DadosInvalidosExcecao(Map.of("prazo", "O prazo não pode ser uma data que já passou."));
		}
	}
}
