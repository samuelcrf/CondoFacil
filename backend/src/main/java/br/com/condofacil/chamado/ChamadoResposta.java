package br.com.condofacil.chamado;

import java.time.Instant;
import java.time.LocalDate;

import br.com.condofacil.usuario.Usuario;

public record ChamadoResposta(Long id, CategoriaDoChamado categoria, String titulo, String descricao,
		String localDoProblema, StatusDoChamado status, PrioridadeDoChamado prioridade, LocalDate prazo,
		Long idDoMorador, String nomeDoMorador, String unidadeDoMorador, Long idDoPrestador, String nomeDoPrestador,
		Instant criadoEm, Instant atualizadoEm) {

	public static ChamadoResposta deChamado(Chamado chamado) {
		Usuario morador = chamado.getMorador();
		Usuario prestador = chamado.getPrestador();
		return new ChamadoResposta(chamado.getId(), chamado.getCategoria(), chamado.getTitulo(), chamado.getDescricao(),
				chamado.getLocalDoProblema(), chamado.getStatus(), chamado.getPrioridade(), chamado.getPrazo(),
				morador.getId(), morador.getNome(), morador.getUnidade(), prestador == null ? null : prestador.getId(),
				prestador == null ? null : prestador.getNome(), chamado.getCriadoEm(), chamado.getAtualizadoEm());
	}
}