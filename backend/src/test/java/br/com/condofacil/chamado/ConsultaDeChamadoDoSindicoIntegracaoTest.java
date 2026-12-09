package br.com.condofacil.chamado;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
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
class ConsultaDeChamadosDoSindicoIntegracaoTest {

	@Autowired
	private MockMvc simuladorDeRequisicoes;

	@Autowired
	private CondominioRepositorio condominioRepositorio;

	@Autowired
	private UsuarioRepositorio usuarioRepositorio;

	@Autowired
	private ChamadoRepositorio chamadoRepositorio;

	@Autowired
	private PasswordEncoder codificadorDeSenha;

	private Condominio condominioA;
	private Condominio condominioB;
	private Usuario sindicoA;
	private Usuario sindicoB;
	private Usuario moradorA1;
	private Usuario moradorA2;
	private Usuario moradorB;
	private Usuario prestadorA;

	@BeforeEach
	void criarOsDoisCondominiosComSeusUsuarios() {
		condominioA = condominioRepositorio.save(new Condominio("Condomínio A", "Rua ABC, 100"));
		condominioB = condominioRepositorio.save(new Condominio("Condomínio B", "Rua XYZ, 200"));
		sindicoA = criarUsuario(condominioA, "Síndico A", "sindico@condominio-a.com", PerfilDeUsuario.SINDICO);
		sindicoB = criarUsuario(condominioB, "Síndico B", "sindico@condominio-b.com", PerfilDeUsuario.SINDICO);
		moradorA1 = criarUsuario(condominioA, "Morador A1", "morador1@condominio-a.com", PerfilDeUsuario.MORADOR);
		moradorA1.setUnidade("Bloco A, apto 101");
		usuarioRepositorio.save(moradorA1);
		moradorA2 = criarUsuario(condominioA, "Morador A2", "morador2@condominio-a.com", PerfilDeUsuario.MORADOR);
		moradorB = criarUsuario(condominioB, "Morador B", "morador@condominio-b.com", PerfilDeUsuario.MORADOR);
		prestadorA = criarUsuario(condominioA, "Prestador A", "prestador@condominio-a.com", PerfilDeUsuario.PRESTADOR);
	}

	private Usuario criarUsuario(Condominio condominio, String nome, String email, PerfilDeUsuario perfil) {
		return usuarioRepositorio
				.save(new Usuario(condominio, nome, email, codificadorDeSenha.encode("senha-segura-123"), perfil));
	}

	private Chamado criarChamado(Usuario morador, String titulo, StatusDoChamado status) {
		Chamado chamado = new Chamado(morador.getCondominio(), morador, titulo, "Descrição de " + titulo);
		chamado.setCategoria(CategoriaDoChamado.HIDRAULICA);
		chamado.setLocalDoProblema("Local de " + titulo);
		chamado.setStatus(status);
		return chamadoRepositorio.save(chamado);
	}

	private ResultActions consultarComo(Usuario usuario, String endereco) throws Exception {
		return simuladorDeRequisicoes.perform(get(endereco).with(user(UsuarioAutenticado.deUsuario(usuario))));
	}

	// lista do condomínio

	@Test
	void deveListarTodosOsChamadosDoCondominioDeTodosOsMoradoresDoMaisNovoParaOMaisAntigo() throws Exception {
		criarChamado(moradorA1, "Primeiro do A1", StatusDoChamado.ABERTO);
		criarChamado(moradorA2, "Segundo do A2", StatusDoChamado.EM_ANDAMENTO);
		criarChamado(moradorA1, "Terceiro do A1", StatusDoChamado.CONCLUIDO);
		criarChamado(moradorB, "Chamado do outro condomínio", StatusDoChamado.ABERTO);

		consultarComo(sindicoA, "/api/chamados").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(3)))
				.andExpect(jsonPath("$[0].titulo").value("Terceiro do A1"))
				.andExpect(jsonPath("$[1].titulo").value("Segundo do A2"))
				.andExpect(jsonPath("$[2].titulo").value("Primeiro do A1"))
				.andExpect(jsonPath("$[0].nomeDoMorador").value("Morador A1"))
				.andExpect(jsonPath("$[0].unidadeDoMorador").value("Bloco A, apto 101"))
				.andExpect(jsonPath("$[1].nomeDoMorador").value("Morador A2"));
	}

	@Test
	void deveMostrarAoOutroSindicoSomenteOsChamadosDoSeuCondominio() throws Exception {
		criarChamado(moradorA1, "Chamado do A", StatusDoChamado.ABERTO);
		criarChamado(moradorB, "Chamado do B", StatusDoChamado.ABERTO);

		consultarComo(sindicoB, "/api/chamados").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].titulo").value("Chamado do B"));
	}

	@Test
	void deveDevolverListaVaziaQuandoOCondominioNaoTemChamados() throws Exception {
		criarChamado(moradorB, "Chamado do B", StatusDoChamado.ABERTO);

		consultarComo(sindicoA, "/api/chamados").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
	}

	// filtro por status

	@Test
	void deveFiltrarOsChamadosPeloStatusInformado() throws Exception {
		criarChamado(moradorA1, "Aberto 1", StatusDoChamado.ABERTO);
		criarChamado(moradorA2, "Aberto 2", StatusDoChamado.ABERTO);
		criarChamado(moradorA1, "Em andamento", StatusDoChamado.EM_ANDAMENTO);
		criarChamado(moradorA1, "Concluído", StatusDoChamado.CONCLUIDO);

		criarChamado(moradorB, "Aberto do outro condomínio", StatusDoChamado.ABERTO);

		consultarComo(sindicoA, "/api/chamados?status=ABERTO").andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2))).andExpect(jsonPath("$[0].titulo").value("Aberto 2"))
				.andExpect(jsonPath("$[1].titulo").value("Aberto 1"))
				.andExpect(jsonPath("$[0].status").value("ABERTO"));

		consultarComo(sindicoA, "/api/chamados?status=EM_ANDAMENTO").andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].titulo").value("Em andamento"));

		consultarComo(sindicoA, "/api/chamados?status=CONCLUIDO").andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].titulo").value("Concluído"));
	}

	@Test
	void deveDevolverListaVaziaQuandoNenhumChamadoTemOStatusFiltrado() throws Exception {
		criarChamado(moradorA1, "Aberto", StatusDoChamado.ABERTO);

		consultarComo(sindicoA, "/api/chamados?status=CANCELADO").andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void deveResponder400QuandoOStatusDoFiltroNaoExiste() throws Exception {
		consultarComo(sindicoA, "/api/chamados?status=INEXISTENTE").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").value("O valor informado para \"status\" é inválido."))
				.andExpect(jsonPath("$.erros.status").value("Valor inválido."));
	}

	// quem pode listar

	@Test
	void deveNegarAListaDoCondominioParaMoradorEPrestadorMesmoComFiltroInvalido() throws Exception {

		consultarComo(moradorA1, "/api/chamados").andExpect(status().isForbidden())
				.andExpect(jsonPath("$.mensagem").value("Você não tem permissão para realizar esta ação."));
		consultarComo(moradorA1, "/api/chamados?status=INEXISTENTE").andExpect(status().isForbidden());
		consultarComo(prestadorA, "/api/chamados").andExpect(status().isForbidden());
	}

	@Test
	void deveExigirLoginParaListarOsChamadosDoCondominio() throws Exception {
		simuladorDeRequisicoes.perform(get("/api/chamados")).andExpect(status().isUnauthorized());
	}

	// detalhe visto pelo síndico

	@Test
	void deveMostrarAoSindicoOChamadoDeQualquerMoradorDoCondominio() throws Exception {
		Chamado chamado = criarChamado(moradorA1, "Vazamento", StatusDoChamado.ABERTO);

		consultarComo(sindicoA, "/api/chamados/" + chamado.getId()).andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(chamado.getId())).andExpect(jsonPath("$.titulo").value("Vazamento"))
				.andExpect(jsonPath("$.descricao").value("Descrição de Vazamento"))
				.andExpect(jsonPath("$.nomeDoMorador").value("Morador A1"))
				.andExpect(jsonPath("$.unidadeDoMorador").value("Bloco A, apto 101"));
	}

	@Test
	void deveResponder404QuandoOSindicoPedeChamadoDeOutroCondominio() throws Exception {
		Chamado chamadoDeOutroCondominio = criarChamado(moradorB, "Chamado do B", StatusDoChamado.ABERTO);

		consultarComo(sindicoA, "/api/chamados/" + chamadoDeOutroCondominio.getId()).andExpect(status().isNotFound())
				.andExpect(jsonPath("$.mensagem").value("Chamado não encontrado."));
	}

	@Test
	void deveResponder404QuandoOSindicoPedeChamadoInexistente() throws Exception {
		consultarComo(sindicoA, "/api/chamados/999999999").andExpect(status().isNotFound());
	}

	@Test
	void deveResponder400QuandoONumeroDoChamadoNaoEUmNumero() throws Exception {
		consultarComo(sindicoA, "/api/chamados/abc").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros.idDoChamado").value("Valor inválido."));
	}

	@Test
	void deveManterONegarODetalheDoChamadoDeOutroMoradorParaOMorador() throws Exception {

		Chamado chamadoDoOutro = criarChamado(moradorA2, "Chamado do A2", StatusDoChamado.ABERTO);

		consultarComo(moradorA1, "/api/chamados/" + chamadoDoOutro.getId()).andExpect(status().isForbidden());
	}
}
