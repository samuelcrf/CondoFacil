package br.com.condofacil.chamado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import br.com.condofacil.condominio.Condominio;
import br.com.condofacil.condominio.CondominioRepositorio;
import br.com.condofacil.seguranca.UsuarioAutenticado;
import br.com.condofacil.usuario.PerfilDeUsuario;
import br.com.condofacil.usuario.Usuario;
import br.com.condofacil.usuario.UsuarioRepositorio;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("teste")
@Transactional
class MudancaDeStatusIntegracaoTest {

	@Autowired
	private MockMvc simuladorDeRequisicoes;

	@Autowired
	private CondominioRepositorio condominioRepositorio;

	@Autowired
	private UsuarioRepositorio usuarioRepositorio;

	@Autowired
	private ChamadoRepositorio chamadoRepositorio;

	@Autowired
	private HistoricoDeStatusDoChamadoRepositorio historicoRepositorio;

	@Autowired
	private PasswordEncoder codificadorDeSenha;

	private Condominio condominioA;
	private Condominio condominioB;
	private Usuario sindicoA;
	private Usuario sindicoB;
	private Usuario moradorA;
	private Usuario outroMoradorA;
	private Usuario prestadorA;
	private Usuario outroPrestadorA;
	private Usuario moradorB;
	private Chamado chamadoComPrestador;
	private Chamado chamadoSemPrestador;
	private Chamado chamadoDoCondominioB;

	@BeforeEach
	void criarCenario() {
		condominioA = condominioRepositorio.save(new Condominio("Condomínio A", "Rua ABC, 100"));
		condominioB = condominioRepositorio.save(new Condominio("Condomínio B", "Rua XYZ, 200"));
		sindicoA = criarUsuario(condominioA, "Síndico A", "sindico@condominio-a.com", PerfilDeUsuario.SINDICO);
		sindicoB = criarUsuario(condominioB, "Síndico B", "sindico@condominio-b.com", PerfilDeUsuario.SINDICO);
		moradorA = criarUsuario(condominioA, "Morador A", "morador@condominio-a.com", PerfilDeUsuario.MORADOR);
		outroMoradorA = criarUsuario(condominioA, "Outro Morador", "outro@condominio-a.com", PerfilDeUsuario.MORADOR);
		prestadorA = criarUsuario(condominioA, "Prestador A", "prestador@condominio-a.com", PerfilDeUsuario.PRESTADOR);
		outroPrestadorA = criarUsuario(condominioA, "Outro Prestador", "outroprestador@condominio-a.com",
				PerfilDeUsuario.PRESTADOR);
		moradorB = criarUsuario(condominioB, "Morador B", "morador@condominio-b.com", PerfilDeUsuario.MORADOR);

		chamadoComPrestador = criarChamado(moradorA, "Com prestador");
		chamadoComPrestador.setPrestador(prestadorA);
		chamadoRepositorio.save(chamadoComPrestador);
		chamadoSemPrestador = criarChamado(moradorA, "Sem prestador");
		chamadoDoCondominioB = criarChamado(moradorB, "Chamado do B");
	}

	private Usuario criarUsuario(Condominio condominio, String nome, String email, PerfilDeUsuario perfil) {
		return usuarioRepositorio
				.save(new Usuario(condominio, nome, email, codificadorDeSenha.encode("senha-segura-123"), perfil));
	}

	private Chamado criarChamado(Usuario morador, String titulo) {
		Chamado chamado = new Chamado(morador.getCondominio(), morador, titulo, "Descrição de " + titulo);
		chamado.setCategoria(CategoriaDoChamado.HIDRAULICA);
		chamado.setLocalDoProblema("Local de " + titulo);
		return chamadoRepositorio.save(chamado);
	}

	private ResultActions mudarComo(Usuario usuario, Long idDoChamado, String status) throws Exception {
		return simuladorDeRequisicoes.perform(put("/api/chamados/" + idDoChamado + "/status")
				.with(user(UsuarioAutenticado.deUsuario(usuario))).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"status\": \"" + status + "\"}"));
	}

	private ResultActions consultarComo(Usuario usuario, String endereco) throws Exception {
		return simuladorDeRequisicoes.perform(get(endereco).with(user(UsuarioAutenticado.deUsuario(usuario))));
	}

	private StatusDoChamado statusGravado(Chamado chamado) {
		return chamadoRepositorio.findById(chamado.getId()).orElseThrow().getStatus();
	}

	// transicoes validas
	@Test
	void deveIniciarOAtendimentoComoSindicoERegistrarOAutorNoHistorico() throws Exception {
		mudarComo(sindicoA, chamadoComPrestador.getId(), "EM_ANDAMENTO").andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));

		assertEquals(StatusDoChamado.EM_ANDAMENTO, statusGravado(chamadoComPrestador));
		var historico = historicoRepositorio.findAllByChamadoIdOrderByAlteradoEmAscIdAsc(chamadoComPrestador.getId());
		assertEquals(1, historico.size());
		assertEquals(StatusDoChamado.ABERTO, historico.get(0).getStatusAnterior());
		assertEquals(StatusDoChamado.EM_ANDAMENTO, historico.get(0).getStatusNovo());
		assertEquals(sindicoA.getId(), historico.get(0).getAlteradoPor().getId());
	}

	@Test
	void devePermitirAoPrestadorDoChamadoIniciarEConcluir() throws Exception {
		mudarComo(prestadorA, chamadoComPrestador.getId(), "EM_ANDAMENTO").andExpect(status().isOk());
		mudarComo(prestadorA, chamadoComPrestador.getId(), "CONCLUIDO").andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CONCLUIDO"));

		assertEquals(StatusDoChamado.CONCLUIDO, statusGravado(chamadoComPrestador));
	}

	@Test
	void devePermitirAoMoradorCancelarOProprioChamadoAberto() throws Exception {
		mudarComo(moradorA, chamadoSemPrestador.getId(), "CANCELADO").andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("CANCELADO"));

		assertEquals(StatusDoChamado.CANCELADO, statusGravado(chamadoSemPrestador));
	}

	@Test
	void devePermitirAoSindicoConcluirReabrirECancelar() throws Exception {
		Long id = chamadoComPrestador.getId();
		mudarComo(sindicoA, id, "EM_ANDAMENTO").andExpect(status().isOk());
		mudarComo(sindicoA, id, "CONCLUIDO").andExpect(status().isOk());
		mudarComo(sindicoA, id, "EM_ANDAMENTO").andExpect(status().isOk());
		mudarComo(sindicoA, id, "CANCELADO").andExpect(status().isOk());

		assertEquals(StatusDoChamado.CANCELADO, statusGravado(chamadoComPrestador));
		assertEquals(4, historicoRepositorio.findAllByChamadoIdOrderByAlteradoEmAscIdAsc(id).size());
	}

	// transições

	@Test
	void deveRecusarMudancaParaOMesmoStatus() throws Exception {
		mudarComo(sindicoA, chamadoComPrestador.getId(), "ABERTO").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros.status").value("O chamado já está no status \"Aberto\"."));
	}

	@Test
	void deveRecusarPularEtapaEReabrirChamadoCancelado() throws Exception {
		mudarComo(sindicoA, chamadoComPrestador.getId(), "CONCLUIDO").andExpect(status().isBadRequest()).andExpect(
				jsonPath("$.erros.status").value("Não é possível mudar o chamado de \"Aberto\" para \"Concluído\"."));

		mudarComo(sindicoA, chamadoComPrestador.getId(), "CANCELADO").andExpect(status().isOk());
		mudarComo(sindicoA, chamadoComPrestador.getId(), "EM_ANDAMENTO").andExpect(status().isBadRequest());
		mudarComo(sindicoA, chamadoComPrestador.getId(), "ABERTO").andExpect(status().isBadRequest());

		assertEquals(StatusDoChamado.CANCELADO, statusGravado(chamadoComPrestador));
	}

	@Test
	void deveRecusarIniciarOAtendimentoSemPrestador() throws Exception {
		mudarComo(sindicoA, chamadoSemPrestador.getId(), "EM_ANDAMENTO").andExpect(status().isBadRequest()).andExpect(
				jsonPath("$.erros.status").value("Atribua um prestador ao chamado antes de iniciar o atendimento."));

		assertEquals(StatusDoChamado.ABERTO, statusGravado(chamadoSemPrestador));
	}

	@Test
	void deveRecusarStatusFaltandoOuInexistente() throws Exception {
		simuladorDeRequisicoes
				.perform(put("/api/chamados/" + chamadoComPrestador.getId() + "/status")
						.with(user(UsuarioAutenticado.deUsuario(sindicoA))).with(csrf())
						.contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros.status").value("Escolha o novo status."));

		mudarComo(sindicoA, chamadoComPrestador.getId(), "INVENTADO").andExpect(status().isBadRequest());
	}

	// sem permissão

	@Test
	void deveNegarAoMoradorIniciarOAtendimentoOuConcluir() throws Exception {
		mudarComo(moradorA, chamadoComPrestador.getId(), "EM_ANDAMENTO").andExpect(status().isForbidden());
		mudarComo(sindicoA, chamadoComPrestador.getId(), "EM_ANDAMENTO").andExpect(status().isOk());

		mudarComo(moradorA, chamadoComPrestador.getId(), "CANCELADO").andExpect(status().isForbidden());
		mudarComo(moradorA, chamadoComPrestador.getId(), "CONCLUIDO").andExpect(status().isForbidden());

		assertEquals(StatusDoChamado.EM_ANDAMENTO, statusGravado(chamadoComPrestador));
	}

	@Test
	void deveNegarAoPrestadorCancelarOuReabrir() throws Exception {
		mudarComo(prestadorA, chamadoComPrestador.getId(), "CANCELADO").andExpect(status().isForbidden());
		mudarComo(sindicoA, chamadoComPrestador.getId(), "EM_ANDAMENTO").andExpect(status().isOk());
		mudarComo(sindicoA, chamadoComPrestador.getId(), "CONCLUIDO").andExpect(status().isOk());
		mudarComo(prestadorA, chamadoComPrestador.getId(), "EM_ANDAMENTO").andExpect(status().isForbidden());
	}

	@Test
	void deveNegarAOutroMoradorEAOutroPrestadorDoMesmoCondominio() throws Exception {
		mudarComo(outroMoradorA, chamadoSemPrestador.getId(), "CANCELADO").andExpect(status().isForbidden());
		mudarComo(outroPrestadorA, chamadoComPrestador.getId(), "EM_ANDAMENTO").andExpect(status().isForbidden());

		mudarComo(prestadorA, chamadoSemPrestador.getId(), "EM_ANDAMENTO").andExpect(status().isForbidden());

		assertEquals(StatusDoChamado.ABERTO, statusGravado(chamadoSemPrestador));
		assertEquals(StatusDoChamado.ABERTO, statusGravado(chamadoComPrestador));
	}

	@Test
	void deveResponder401SemLogin() throws Exception {
		simuladorDeRequisicoes
				.perform(put("/api/chamados/" + chamadoComPrestador.getId() + "/status").with(csrf())
						.contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"CANCELADO\"}"))
				.andExpect(status().isUnauthorized());
	}

	// isolamento
	@Test
	void deveResponderNaoEncontradoParaChamadoDeOutroCondominioEParaIdInexistente() throws Exception {
		mudarComo(sindicoA, chamadoDoCondominioB.getId(), "CANCELADO").andExpect(status().isNotFound());
		mudarComo(sindicoB, chamadoComPrestador.getId(), "CANCELADO").andExpect(status().isNotFound());
		mudarComo(sindicoA, 999999L, "CANCELADO").andExpect(status().isNotFound());

		assertEquals(StatusDoChamado.ABERTO, statusGravado(chamadoDoCondominioB));
		assertEquals(StatusDoChamado.ABERTO, statusGravado(chamadoComPrestador));
	}

	// botões permitidos

	@Test
	void deveListarOsStatusPermitidosDeCadaPerfil() throws Exception {
		String endereco = "/api/chamados/" + chamadoComPrestador.getId() + "/status-permitidos";

		consultarComo(sindicoA, endereco).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0]").value("EM_ANDAMENTO")).andExpect(jsonPath("$[1]").value("CANCELADO"));
		consultarComo(prestadorA, endereco).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0]").value("EM_ANDAMENTO"));
		consultarComo(moradorA, endereco).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0]").value("CANCELADO"));
	}

	@Test
	void deveListarVazioQuandoOPerfilNaoTemAcaoNoStatusAtual() throws Exception {
		mudarComo(sindicoA, chamadoComPrestador.getId(), "EM_ANDAMENTO").andExpect(status().isOk());
		String endereco = "/api/chamados/" + chamadoComPrestador.getId() + "/status-permitidos";

		consultarComo(moradorA, endereco).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void deveProtegerOsStatusPermitidosPorAcessoEPorCondominio() throws Exception {
		String endereco = "/api/chamados/" + chamadoComPrestador.getId() + "/status-permitidos";

		consultarComo(outroMoradorA, endereco).andExpect(status().isForbidden());
		consultarComo(outroPrestadorA, endereco).andExpect(status().isForbidden());
		consultarComo(sindicoB, endereco).andExpect(status().isNotFound());
		simuladorDeRequisicoes.perform(get(endereco)).andExpect(status().isUnauthorized());
	}

	// histórico

	@Test
	void deveMostrarOHistoricoComAutorPerfilEDataNaOrdemCronologica() throws Exception {
		Long id = chamadoComPrestador.getId();
		mudarComo(prestadorA, id, "EM_ANDAMENTO").andExpect(status().isOk());
		mudarComo(sindicoA, id, "CONCLUIDO").andExpect(status().isOk());

		consultarComo(moradorA, "/api/chamados/" + id + "/historico-de-status").andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2)).andExpect(jsonPath("$[0].statusAnterior").value("ABERTO"))
				.andExpect(jsonPath("$[0].statusNovo").value("EM_ANDAMENTO"))
				.andExpect(jsonPath("$[0].nomeDoAutor").value("Prestador A"))
				.andExpect(jsonPath("$[0].perfilDoAutor").value("PRESTADOR"))
				.andExpect(jsonPath("$[0].alteradoEm").exists())
				.andExpect(jsonPath("$[1].statusNovo").value("CONCLUIDO"))
				.andExpect(jsonPath("$[1].nomeDoAutor").value("Síndico A"))
				.andExpect(jsonPath("$[1].perfilDoAutor").value("SINDICO"));
	}

	@Test
	void deveDevolverHistoricoVazioQuandoOStatusNuncaMudou() throws Exception {
		consultarComo(sindicoA, "/api/chamados/" + chamadoComPrestador.getId() + "/historico-de-status")
				.andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void deveProtegerOHistoricoPorAcessoEPorCondominio() throws Exception {
		String endereco = "/api/chamados/" + chamadoComPrestador.getId() + "/historico-de-status";

		consultarComo(outroMoradorA, endereco).andExpect(status().isForbidden());
		consultarComo(outroPrestadorA, endereco).andExpect(status().isForbidden());
		consultarComo(sindicoB, endereco).andExpect(status().isNotFound());
		simuladorDeRequisicoes.perform(get(endereco)).andExpect(status().isUnauthorized());
	}

	// acesso do prestador
	// prestador
	@Test
	void deveListarParaOPrestadorSomenteOsChamadosAtribuidosAEle() throws Exception {
		consultarComo(prestadorA, "/api/chamados/meus").andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(chamadoComPrestador.getId()))
				.andExpect(jsonPath("$[0].nomeDoPrestador").value("Prestador A"));
		consultarComo(outroPrestadorA, "/api/chamados/meus").andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void deveMostrarODetalheAoPrestadorResponsavelENegarAosDemais() throws Exception {
		consultarComo(prestadorA, "/api/chamados/" + chamadoComPrestador.getId()).andExpect(status().isOk())
				.andExpect(jsonPath("$.titulo").value("Com prestador"));
		consultarComo(outroPrestadorA, "/api/chamados/" + chamadoComPrestador.getId())
				.andExpect(status().isForbidden());
		consultarComo(prestadorA, "/api/chamados/" + chamadoSemPrestador.getId()).andExpect(status().isForbidden());
		consultarComo(prestadorA, "/api/chamados/" + chamadoDoCondominioB.getId()).andExpect(status().isNotFound());
	}

	@Test
	void devePermanecerNegadoAoPrestadorListarOsChamadosDoCondominioEAbrirChamado() throws Exception {
		consultarComo(prestadorA, "/api/chamados").andExpect(status().isForbidden());
		simuladorDeRequisicoes.perform(post("/api/chamados").with(user(UsuarioAutenticado.deUsuario(prestadorA)))
				.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(
						"{\"titulo\":\"x\",\"descricao\":\"y\",\"categoria\":\"HIDRAULICA\",\"localDoProblema\":\"z\"}"))
				.andExpect(status().isForbidden());
	}
}
