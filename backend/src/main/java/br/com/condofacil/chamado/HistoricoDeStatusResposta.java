package br.com.condofacil.chamado;

import java.time.Instant;

import br.com.condofacil.usuario.PerfilDeUsuario;
import br.com.condofacil.usuario.Usuario;

public record HistoricoDeStatusResposta(Long id, StatusDoChamado statusAnterior, StatusDoChamado statusNovo,
		String nomeDoAutor, PerfilDeUsuario perfilDoAutor, Instant alteradoEm) {

	public static HistoricoDeStatusResposta deHistorico(HistoricoDeStatusDoChamado historico) {
		Usuario autor = historico.getAlteradoPor();
		return new HistoricoDeStatusResposta(historico.getId(), historico.getStatusAnterior(),
				historico.getStatusNovo(), autor.getNome(), autor.getPerfil(), historico.getAlteradoEm());
	}
}