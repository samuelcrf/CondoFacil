package br.com.condofacil.chamado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import br.com.condofacil.condominio.Condominio;
import br.com.condofacil.erro.DadosInvalidosExcecao;
import br.com.condofacil.usuario.PerfilDeUsuario;
import br.com.condofacil.usuario.Usuario;
import br.com.condofacil.usuario.UsuarioRepositorio;

@ExtendWith(MockitoExtension.class)
class MudancaDeStatusServicoTest {

	private static final Long ID_DO_CONDOMINIO = 1L;
	private static final Long ID_DO_CHAMADO = 100L;
	private static final Long ID_DO_USUARIO = 7L;

	@Mock
	private AcessoAoChamado acessoAoChamado;

	@Mock
	private ChamadoRepositorio chamadoRepositorio;

	@Mock
	private UsuarioRepositorio usuarioRepositorio;

	@Mock
	private HistoricoDeStatusDoChamadoRepositorio historicoRepositorio;

	@InjectMocks
	private MudancaDeStatusServico servico;

	private final Condominio condominio = new Condominio("Condomínio A", "Rua ABC, 100");

	private Usuario criarUsuario(PerfilDeUsuario perfil) {
		Usuario usuario = new Usuario(condominio, "Usuário " + perfil, perfil + "@condominio-a.com", "hash", perfil);
		ReflectionTestUtils.setField(usuario, "id", ID_DO_USUARIO);
		return usuario;
	}

	private Chamado criarChamado(StatusDoChamado status, boolean comPrestador) {
		Usuario morador = new Usuario(condominio, "Morador A", "morador@condominio-a.com", "hash",
				PerfilDeUsuario.MORADOR);
		Chamado chamado = new Chamado(condominio, morador, "Vazamento", "Cano estourado");
		chamado.setStatus(status);
		if (comPrestador) {
			chamado.setPrestador(new Usuario(condominio, "Prestador", "prestador@condominio-a.com", "hash",
					PerfilDeUsuario.PRESTADOR));
		}
		return chamado;
	}

	private void liberarAcessoAoChamado(PerfilDeUsuario perfil, Chamado chamado) {
		when(acessoAoChamado.buscarVisivelPara(ID_DO_CONDOMINIO, ID_DO_USUARIO, perfil, ID_DO_CHAMADO))
				.thenReturn(chamado);
	}

	private void prepararGravacao(PerfilDeUsuario perfil, Chamado chamado) {
		liberarAcessoAoChamado(perfil, chamado);
		when(usuarioRepositorio.findByIdAndCondominioId(ID_DO_USUARIO, ID_DO_CONDOMINIO))
				.thenReturn(Optional.of(criarUsuario(perfil)));
		when(chamadoRepositorio.saveAndFlush(chamado)).thenReturn(chamado);
	}

	private ChamadoResposta mudar(PerfilDeUsuario perfil, StatusDoChamado novoStatus) {
		return servico.mudar(ID_DO_CONDOMINIO, ID_DO_USUARIO, perfil, ID_DO_CHAMADO, novoStatus);
	}

	// mudanças válidas

	@Test
	void deveMudarOStatusERegistrarNoHistoricoQuemMudouEDeQualParaQual() {
		Chamado chamado = criarChamado(StatusDoChamado.ABERTO, true);
		prepararGravacao(PerfilDeUsuario.SINDICO, chamado);

		ChamadoResposta resposta = mudar(PerfilDeUsuario.SINDICO, StatusDoChamado.EM_ANDAMENTO);

		assertEquals(StatusDoChamado.EM_ANDAMENTO, chamado.getStatus());
		assertEquals(StatusDoChamado.EM_ANDAMENTO, resposta.status());

		ArgumentCaptor<HistoricoDeStatusDoChamado> capturador = ArgumentCaptor
				.forClass(HistoricoDeStatusDoChamado.class);
		verify(historicoRepositorio).save(capturador.capture());
		HistoricoDeStatusDoChamado registro = capturador.getValue();
		assertSame(chamado, registro.getChamado());
		assertEquals(StatusDoChamado.ABERTO, registro.getStatusAnterior());
		assertEquals(StatusDoChamado.EM_ANDAMENTO, registro.getStatusNovo());
		assertEquals(PerfilDeUsuario.SINDICO, registro.getAlteradoPor().getPerfil());
	}

	@Test
	void devePermitirAoPrestadorConcluirOChamadoEmAndamento() {
		Chamado chamado = criarChamado(StatusDoChamado.EM_ANDAMENTO, true);
		prepararGravacao(PerfilDeUsuario.PRESTADOR, chamado);

		mudar(PerfilDeUsuario.PRESTADOR, StatusDoChamado.CONCLUIDO);

		assertEquals(StatusDoChamado.CONCLUIDO, chamado.getStatus());
	}

	@Test
	void devePermitirAoMoradorCancelarOChamadoAindaAberto() {
		// O chamado não tem prestador: cancelar não exige prestador.
		Chamado chamado = criarChamado(StatusDoChamado.ABERTO, false);
		prepararGravacao(PerfilDeUsuario.MORADOR, chamado);

		mudar(PerfilDeUsuario.MORADOR, StatusDoChamado.CANCELADO);

		assertEquals(StatusDoChamado.CANCELADO, chamado.getStatus());
	}

	@Test
	void devePermitirAoSindicoReabrirUmChamadoConcluido() {
		Chamado chamado = criarChamado(StatusDoChamado.CONCLUIDO, true);
		prepararGravacao(PerfilDeUsuario.SINDICO, chamado);

		mudar(PerfilDeUsuario.SINDICO, StatusDoChamado.EM_ANDAMENTO);

		assertEquals(StatusDoChamado.EM_ANDAMENTO, chamado.getStatus());
	}

	// mudanças recusadas

	@Test
	void deveRecusarMudancaParaOMesmoStatusSemRegistrarHistorico() {
		Chamado chamado = criarChamado(StatusDoChamado.ABERTO, true);
		liberarAcessoAoChamado(PerfilDeUsuario.SINDICO, chamado);

		DadosInvalidosExcecao excecao = assertThrows(DadosInvalidosExcecao.class,
				() -> mudar(PerfilDeUsuario.SINDICO, StatusDoChamado.ABERTO));

		assertEquals("O chamado já está no status \"Aberto\".", excecao.getErrosPorCampo().get("status"));
		verify(historicoRepositorio, never()).save(any(HistoricoDeStatusDoChamado.class));
	}

	@Test
	void deveRecusarMudancaQueNenhumPerfilPodeFazerComErro400() {
		Chamado chamado = criarChamado(StatusDoChamado.CANCELADO, true);
		liberarAcessoAoChamado(PerfilDeUsuario.SINDICO, chamado);

		DadosInvalidosExcecao excecao = assertThrows(DadosInvalidosExcecao.class,
				() -> mudar(PerfilDeUsuario.SINDICO, StatusDoChamado.ABERTO));

		assertEquals("Não é possível mudar o chamado de \"Cancelado\" para \"Aberto\".",
				excecao.getErrosPorCampo().get("status"));
		assertEquals(StatusDoChamado.CANCELADO, chamado.getStatus());
		verify(historicoRepositorio, never()).save(any(HistoricoDeStatusDoChamado.class));
	}

	@Test
	void deveNegarComErro403QuandoOPerfilNaoPodeFazerAMudanca() {

		Chamado chamado = criarChamado(StatusDoChamado.ABERTO, true);
		liberarAcessoAoChamado(PerfilDeUsuario.MORADOR, chamado);

		assertThrows(AccessDeniedException.class, () -> mudar(PerfilDeUsuario.MORADOR, StatusDoChamado.EM_ANDAMENTO));

		assertEquals(StatusDoChamado.ABERTO, chamado.getStatus());
		verify(historicoRepositorio, never()).save(any(HistoricoDeStatusDoChamado.class));
	}

	@Test
	void deveRecusarIniciarOAtendimentoSemPrestadorAtribuido() {
		Chamado chamado = criarChamado(StatusDoChamado.ABERTO, false);
		liberarAcessoAoChamado(PerfilDeUsuario.SINDICO, chamado);

		DadosInvalidosExcecao excecao = assertThrows(DadosInvalidosExcecao.class,
				() -> mudar(PerfilDeUsuario.SINDICO, StatusDoChamado.EM_ANDAMENTO));

		assertEquals("Atribua um prestador ao chamado antes de iniciar o atendimento.",
				excecao.getErrosPorCampo().get("status"));
		assertEquals(StatusDoChamado.ABERTO, chamado.getStatus());
		verify(historicoRepositorio, never()).save(any(HistoricoDeStatusDoChamado.class));
	}

	@Test
	void devePropagarOErroQuandoOUsuarioNaoPodeVerOChamado() {
		when(acessoAoChamado.buscarVisivelPara(ID_DO_CONDOMINIO, ID_DO_USUARIO, PerfilDeUsuario.MORADOR, ID_DO_CHAMADO))
				.thenThrow(new AccessDeniedException("Sem acesso."));

		assertThrows(AccessDeniedException.class, () -> mudar(PerfilDeUsuario.MORADOR, StatusDoChamado.CANCELADO));

		verify(historicoRepositorio, never()).save(any(HistoricoDeStatusDoChamado.class));
		verify(chamadoRepositorio, never()).saveAndFlush(any(Chamado.class));
	}

	// botões permitidos

	@Test
	void deveListarOsStatusPermitidosSegundoOPerfilEOStatusAtual() {
		Chamado chamado = criarChamado(StatusDoChamado.ABERTO, true);
		liberarAcessoAoChamado(PerfilDeUsuario.SINDICO, chamado);

		List<StatusDoChamado> permitidos = servico.listarStatusPermitidos(ID_DO_CONDOMINIO, ID_DO_USUARIO,
				PerfilDeUsuario.SINDICO, ID_DO_CHAMADO);

		assertEquals(List.of(StatusDoChamado.EM_ANDAMENTO, StatusDoChamado.CANCELADO), permitidos);
	}
}
