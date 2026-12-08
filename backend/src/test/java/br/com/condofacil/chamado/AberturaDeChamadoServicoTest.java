package br.com.condofacil.chamado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.condofacil.condominio.Condominio;
import br.com.condofacil.erro.RecursoNaoEncontradoExcecao;
import br.com.condofacil.usuario.PerfilDeUsuario;
import br.com.condofacil.usuario.Usuario;
import br.com.condofacil.usuario.UsuarioRepositorio;

@ExtendWith(MockitoExtension.class)
class AberturaDeChamadoServicoTest {

	private static final Long ID_DO_CONDOMINIO = 1L;
	private static final Long ID_DO_MORADOR = 10L;

	@Mock
	private UsuarioRepositorio usuarioRepositorio;

	@Mock
	private ChamadoRepositorio chamadoRepositorio;

	@InjectMocks
	private AberturaDeChamadoServico servico;

	private Usuario criarMorador() {
		Condominio condominio = new Condominio("Condomínio A", "Rua ABC, 100");
		Usuario morador = new Usuario(condominio, "Morador A", "morador@condominio-a.com", "hash",
				PerfilDeUsuario.MORADOR);
		morador.setUnidade("Bloco A, apto 101");
		return morador;
	}

	@Test
	void deveAbrirChamadoAbertoSemPrioridadePrazoNemPrestador() {
		Usuario morador = criarMorador();
		when(usuarioRepositorio.findByIdAndCondominioId(ID_DO_MORADOR, ID_DO_CONDOMINIO))
				.thenReturn(Optional.of(morador));
		ArgumentCaptor<Chamado> chamadoGravado = ArgumentCaptor.forClass(Chamado.class);
		when(chamadoRepositorio.save(chamadoGravado.capture())).thenAnswer(chamada -> chamada.getArgument(0));

		ChamadoResposta resposta = servico.abrir(ID_DO_CONDOMINIO, ID_DO_MORADOR, new AberturaDeChamadoRequisicao(
				CategoriaDoChamado.HIDRAULICA, "  Vazamento  ", "  Cano estourado no teto.  ", "  Garagem, vaga 12  "));

		Chamado chamado = chamadoGravado.getValue();
		assertEquals(StatusDoChamado.ABERTO, chamado.getStatus());
		assertEquals(CategoriaDoChamado.HIDRAULICA, chamado.getCategoria());

		assertEquals("Vazamento", chamado.getTitulo());
		assertEquals("Cano estourado no teto.", chamado.getDescricao());
		assertEquals("Garagem, vaga 12", chamado.getLocalDoProblema());

		assertEquals("Morador A", chamado.getMorador().getNome());
		assertEquals("Condomínio A", chamado.getCondominio().getNome());

		assertNull(chamado.getPrioridade());
		assertNull(chamado.getPrazo());
		assertNull(chamado.getPrestador());

		assertEquals(StatusDoChamado.ABERTO, resposta.status());
		assertEquals("Bloco A, apto 101", resposta.unidadeDoMorador());
		assertNull(resposta.nomeDoPrestador());
	}

	@Test
	void deveRecusarMoradorInexistenteOuDeOutroCondominioSemGravarNada() {

		when(usuarioRepositorio.findByIdAndCondominioId(ID_DO_MORADOR, ID_DO_CONDOMINIO)).thenReturn(Optional.empty());

		assertThrows(RecursoNaoEncontradoExcecao.class, () -> servico.abrir(ID_DO_CONDOMINIO, ID_DO_MORADOR,
				new AberturaDeChamadoRequisicao(CategoriaDoChamado.OUTROS, "Título", "Descrição", "Local")));

		verify(chamadoRepositorio, never()).save(any(Chamado.class));
	}
}
