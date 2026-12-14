package br.com.condofacil.chamado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
class AtribuicaoDePrestadorIntegracaoTest {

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
	private Usuario moradorA;
	private Usuario moradorB;
	private Usuario prestadorAtivoA;
	private Usuario outroPrestadorAtivoA;
	private Usuario prestadorDesativadoA;
	private Usuario prestadorB;
	private Chamado chamadoDoCondominioA;
	private Chamado chamadoDoCondominioB;

	@BeforeEach
	void criarOsDoisCondominiosComSeusUsuariosEChamados() {
		condominioA = condominioRepositorio.save(new Condominio("Condomínio A", "Rua ABC, 100"));
		condominioB = condominioRepositorio.save(new Condominio("Condomínio B", "Rua XYZ, 200"));
		sindicoA = criarUsuario(condominioA, "Síndico A", "sindico@condominio-a.com", PerfilDeUsuario.SINDICO, true);
		sindicoB = criarUsuario(condominioB, "Síndico B", "sindico@condominio-b.com", PerfilDeUsuario.SINDICO, true);
		moradorA = criarUsuario(condominioA, "Morador A", "morador@condominio-a.com", PerfilDeUsuario.MORADOR, true);
		moradorB = criarUsuario(condominioB, "Morador B", "morador@condominio-b.com", PerfilDeUsuario.MORADOR, true);
		prestadorAtivoA = criarUsuario(condominioA, "Prestador Ativo", "ativo@condominio-a.com",
				PerfilDeUsuario.PRESTADOR, true);
		outroPrestadorAtivoA = criarUsuario(condominioA, "Outro Prestador", "outro@condominio-a.com",
				PerfilDeUsuario.PRESTADOR, true);
		prestadorDesativadoA = criarUsuario(condominioA, "Prestador Desativado", "desativado@condominio-a.com",
				PerfilDeUsuario.PRESTADOR, false);
		prestadorB = criarUsuario(condominioB, "Prestador B", "prestador@condominio-b.com", PerfilDeUsuario.PRESTADOR,
				true);
		chamadoDoCondominioA = criarChamado(moradorA, "Chamado do A");
		chamadoDoCondominioB = criarChamado(moradorB, "Chamado do B");
	}

	private Usuario criarUsuario(Condominio condominio, String nome, String email, PerfilDeUsuario perfil,
			boolean ativo) {
		Usuario usuario = new Usuario(condominio, nome, email, codificadorDeSenha.encode("senha-segura-123"), perfil);
		usuario.setAtivo(ativo);
		return usuarioRepositorio.save(usuario);
	}

	private Chamado criarChamado(Usuario morador, String titulo) {
		Chamado chamado = new Chamado(morador.getCondominio(), morador, titulo, "Descrição de " + titulo);
		chamado.setCategoria(CategoriaDoChamado.HIDRAULICA);
		chamado.setLocalDoProblema("Local de " + titulo);
		return chamadoRepositorio.save(chamado);
	}

	private ResultActions atribuirComo(Usuario usuario, Long idDoChamado, String json) throws Exception {
		return simuladorDeRequisicoes.perform(
				put("/api/chamados/" + idDoChamado + "/prestador").with(user(UsuarioAutenticado.deUsuario(usuario)))
						.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private static String jsonDoPrestador(Long idDoPrestador) {
		return "{\"idDoPrestador\": " + idDoPrestador + "}";
	}

	private Long idDoPrestadorGravadoNoChamado(Chamado chamado) {
		Usuario prestador = chamadoRepositorio.findById(chamado.getId()).orElseThrow().getPrestador();
		return prestador == null ? null : prestador.getId();
	}

	// atribuição com prestador ativo

	@Test
	void deveAtribuirOPrestadorAtivoEDevolverOChamadoAtualizado() throws Exception {
		atribuirComo(sindicoA, chamadoDoCondominioA.getId(), jsonDoPrestador(prestadorAtivoA.getId()))
				.andExpect(status().isOk()).andExpect(jsonPath("$.id").value(chamadoDoCondominioA.getId()))
				.andExpect(jsonPath("$.idDoPrestador").value(prestadorAtivoA.getId()))
				.andExpect(jsonPath("$.nomeDoPrestador").value("Prestador Ativo"));

		assertEquals(prestadorAtivoA.getId(), idDoPrestadorGravadoNoChamado(chamadoDoCondominioA));
	}

	@Test
	void devePermitirTrocarOPrestadorDoChamado() throws Exception {
		atribuirComo(sindicoA, chamadoDoCondominioA.getId(), jsonDoPrestador(prestadorAtivoA.getId()))
				.andExpect(status().isOk());

		atribuirComo(sindicoA, chamadoDoCondominioA.getId(), jsonDoPrestador(outroPrestadorAtivoA.getId()))
				.andExpect(status().isOk()).andExpect(jsonPath("$.nomeDoPrestador").value("Outro Prestador"));

		assertEquals(outroPrestadorAtivoA.getId(), idDoPrestadorGravadoNoChamado(chamadoDoCondominioA));
	}

	@Test
	void deveMostrarOPrestadorNoDetalheParaOSindicoEParaOMoradorDoChamado() throws Exception {
		atribuirComo(sindicoA, chamadoDoCondominioA.getId(), jsonDoPrestador(prestadorAtivoA.getId()))
				.andExpect(status().isOk());

		for (Usuario quemConsulta : new Usuario[] { sindicoA, moradorA }) {
			simuladorDeRequisicoes
					.perform(get("/api/chamados/" + chamadoDoCondominioA.getId())
							.with(user(UsuarioAutenticado.deUsuario(quemConsulta))))
					.andExpect(status().isOk()).andExpect(jsonPath("$.nomeDoPrestador").value("Prestador Ativo"));
		}
	}

	// prestador desativado e outros prestadores inválidos

	@Test
	void deveResponder400QuandoOPrestadorEstaDesativadoENaoAlterarOChamado() throws Exception {
		atribuirComo(sindicoA, chamadoDoCondominioA.getId(), jsonDoPrestador(prestadorDesativadoA.getId()))
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.mensagem").value("Existem campos inválidos."))
				.andExpect(jsonPath("$.erros.idDoPrestador")
						.value("Este prestador está desativado e não pode receber chamados."));

		assertNull(idDoPrestadorGravadoNoChamado(chamadoDoCondominioA));
	}

	@Test
	void deveManterOPrestadorAnteriorQuandoATrocaPorUmDesativadoEhRecusada() throws Exception {
		atribuirComo(sindicoA, chamadoDoCondominioA.getId(), jsonDoPrestador(prestadorAtivoA.getId()))
				.andExpect(status().isOk());

		atribuirComo(sindicoA, chamadoDoCondominioA.getId(), jsonDoPrestador(prestadorDesativadoA.getId()))
				.andExpect(status().isBadRequest());

		assertEquals(prestadorAtivoA.getId(), idDoPrestadorGravadoNoChamado(chamadoDoCondominioA));
	}

	@Test
	void deveResponder400QuandoOUsuarioEscolhidoNaoEPrestador() throws Exception {
		atribuirComo(sindicoA, chamadoDoCondominioA.getId(), jsonDoPrestador(moradorA.getId()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros.idDoPrestador").value("O usuário escolhido não é um prestador."));
		atribuirComo(sindicoA, chamadoDoCondominioA.getId(), jsonDoPrestador(sindicoA.getId()))
				.andExpect(status().isBadRequest());

		assertNull(idDoPrestadorGravadoNoChamado(chamadoDoCondominioA));
	}

	@Test
	void deveResponder400QuandoOPrestadorEDeOutroCondominio() throws Exception {
		// A mensagem é a mesma de um prestador que não existe: não revela usuários de
		// outros condomínios
		atribuirComo(sindicoA, chamadoDoCondominioA.getId(), jsonDoPrestador(prestadorB.getId()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros.idDoPrestador").value("Prestador não encontrado."));
		atribuirComo(sindicoA, chamadoDoCondominioA.getId(), jsonDoPrestador(999999999L))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros.idDoPrestador").value("Prestador não encontrado."));

		assertNull(idDoPrestadorGravadoNoChamado(chamadoDoCondominioA));
	}

	// dados inválidos

	@Test
	void deveResponder400QuandoOPrestadorNaoEInformadoOuOFormatoEInvalido() throws Exception {
		atribuirComo(sindicoA, chamadoDoCondominioA.getId(), "{}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros.idDoPrestador").value("Escolha o prestador."));
		atribuirComo(sindicoA, chamadoDoCondominioA.getId(), "{\"idDoPrestador\": null}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erros.idDoPrestador").value("Escolha o prestador."));
		atribuirComo(sindicoA, chamadoDoCondominioA.getId(), "{\"idDoPrestador\": \"abc\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.mensagem").value("O formato dos dados enviados é inválido."));
		atribuirComo(sindicoA, chamadoDoCondominioA.getId(), "isto não é json").andExpect(status().isBadRequest());
	}

	// isolamento e permissões

	@Test
	void deveResponder404QuandoOChamadoEDeOutroCondominioENaoAlterarOChamado() throws Exception {
		// Mesmo escolhendo um prestador do próprio condomínio, o chamado de outro
		// condomínio não existe para o síndico A.
		atribuirComo(sindicoA, chamadoDoCondominioB.getId(), jsonDoPrestador(prestadorAtivoA.getId()))
				.andExpect(status().isNotFound()).andExpect(jsonPath("$.mensagem").value("Chamado não encontrado."));

		assertNull(idDoPrestadorGravadoNoChamado(chamadoDoCondominioB));
	}

	@Test
	void deveResponder404QuandoOChamadoNaoExiste() throws Exception {
		atribuirComo(sindicoA, 999999999L, jsonDoPrestador(prestadorAtivoA.getId())).andExpect(status().isNotFound());
	}

	@Test
	void deveNegarParaMoradorEPrestadorMesmoComDadosInvalidos() throws Exception {

		atribuirComo(moradorA, chamadoDoCondominioA.getId(), jsonDoPrestador(prestadorAtivoA.getId()))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.mensagem").value("Você não tem permissão para realizar esta ação."));
		atribuirComo(moradorA, chamadoDoCondominioA.getId(), "{}").andExpect(status().isForbidden());
		atribuirComo(prestadorAtivoA, chamadoDoCondominioA.getId(), jsonDoPrestador(prestadorAtivoA.getId()))
				.andExpect(status().isForbidden());

		assertNull(idDoPrestadorGravadoNoChamado(chamadoDoCondominioA));
	}

	@Test
	void deveExigirLogin() throws Exception {
		simuladorDeRequisicoes
				.perform(put("/api/chamados/" + chamadoDoCondominioA.getId() + "/prestador").with(csrf())
						.contentType(MediaType.APPLICATION_JSON).content(jsonDoPrestador(prestadorAtivoA.getId())))
				.andExpect(status().isUnauthorized());
	}
}