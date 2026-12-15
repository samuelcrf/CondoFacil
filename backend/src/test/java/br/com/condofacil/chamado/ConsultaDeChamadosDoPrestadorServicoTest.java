package br.com.condofacil.chamado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import br.com.condofacil.condominio.Condominio;
import br.com.condofacil.erro.RecursoNaoEncontradoExcecao;
import br.com.condofacil.usuario.PerfilDeUsuario;
import br.com.condofacil.usuario.Usuario;

@ExtendWith(MockitoExtension.class)
class ConsultaDeChamadosDoPrestadorServicoTest {

	private static final Long ID_DO_CONDOMINIO = 1L;
	private static final Long ID_DO_CHAMADO = 100L;
	private static final Long ID_DO_PRESTADOR = 50L;

	@Mock
	private ChamadoRepositorio chamadoRepositorio;

	@InjectMocks
	private ConsultaDeChamadosServico servico;

	private final Condominio condominio = new Condominio("Condomínio A", "Rua ABC, 100");

	private Usuario criarPrestador(Long id) {
		Usuario prestador = new Usuario(condominio, "Prestador " + id, "prestador" + id + "@condominio-a.com", "hash",
				PerfilDeUsuario.PRESTADOR);
		ReflectionTestUtils.setField(prestador, "id", id);
		return prestador;
	}

	private Chamado criarChamado(String titulo, Usuario prestador) {
		Usuario morador = new Usuario(condominio, "Morador A", "morador@condominio-a.com", "hash",
				PerfilDeUsuario.MORADOR);
		Chamado chamado = new Chamado(condominio, morador, titulo, "Descrição de " + titulo);
		chamado.setPrestador(prestador);
		return chamado;
	}

	@Test
	void deveListarOsChamadosAtribuidosAoPrestador() {
		Usuario prestador = criarPrestador(ID_DO_PRESTADOR);
		when(chamadoRepositorio.findAllByCondominioIdAndPrestadorIdOrderByCriadoEmDescIdDesc(ID_DO_CONDOMINIO,
				ID_DO_PRESTADOR))
				.thenReturn(List.of(criarChamado("Mais novo", prestador), criarChamado("Mais antigo", prestador)));

		List<ChamadoResposta> lista = servico.listarDoPrestador(ID_DO_CONDOMINIO, ID_DO_PRESTADOR);

		assertEquals(2, lista.size());
		assertEquals("Mais novo", lista.get(0).titulo());
		assertEquals("Prestador 50", lista.get(0).nomeDoPrestador());
	}

	@Test
	void deveMostrarOChamadoAoPrestadorResponsavel() {
		when(chamadoRepositorio.findByIdAndCondominioId(ID_DO_CHAMADO, ID_DO_CONDOMINIO))
				.thenReturn(Optional.of(criarChamado("Vazamento", criarPrestador(ID_DO_PRESTADOR))));

		ChamadoResposta resposta = servico.buscarDoPrestador(ID_DO_CONDOMINIO, ID_DO_PRESTADOR, ID_DO_CHAMADO);

		assertEquals("Vazamento", resposta.titulo());
	}

	@Test
	void deveNegarOChamadoAtribuidoAOutroPrestador() {
		when(chamadoRepositorio.findByIdAndCondominioId(ID_DO_CHAMADO, ID_DO_CONDOMINIO))
				.thenReturn(Optional.of(criarChamado("Vazamento", criarPrestador(51L))));

		assertThrows(AccessDeniedException.class,
				() -> servico.buscarDoPrestador(ID_DO_CONDOMINIO, ID_DO_PRESTADOR, ID_DO_CHAMADO));
	}

	@Test
	void deveNegarOChamadoQueAindaNaoTemPrestador() {
		when(chamadoRepositorio.findByIdAndCondominioId(ID_DO_CHAMADO, ID_DO_CONDOMINIO))
				.thenReturn(Optional.of(criarChamado("Vazamento", null)));

		assertThrows(AccessDeniedException.class,
				() -> servico.buscarDoPrestador(ID_DO_CONDOMINIO, ID_DO_PRESTADOR, ID_DO_CHAMADO));
	}

	@Test
	void deveResponderNaoEncontradoQuandoOChamadoNaoExisteOuEDeOutroCondominio() {
		when(chamadoRepositorio.findByIdAndCondominioId(ID_DO_CHAMADO, ID_DO_CONDOMINIO)).thenReturn(Optional.empty());

		assertThrows(RecursoNaoEncontradoExcecao.class,
				() -> servico.buscarDoPrestador(ID_DO_CONDOMINIO, ID_DO_PRESTADOR, ID_DO_CHAMADO));
	}
}
