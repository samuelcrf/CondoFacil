package br.com.condofacil.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.condofacil.condominio.Condominio;
import br.com.condofacil.condominio.CondominioRepositorio;
import br.com.condofacil.erro.DadosInvalidosExcecao;

@ExtendWith(MockitoExtension.class)
class CadastroDeUsuarioServicoTest {

	private static final Long ID_DO_CONDOMINIO = 1L;

	@Mock
	private CondominioRepositorio condominioRepositorio;

	@Mock
	private UsuarioRepositorio usuarioRepositorio;

	@Mock
	private PasswordEncoder codificadorDeSenha;

	@InjectMocks
	private CadastroDeUsuarioServico servico;

	private CadastroDeUsuarioRequisicao requisicaoDeMorador() {
		return new CadastroDeUsuarioRequisicao("  Morador A ", "  Morador@Condominio-A.com ", "senha-segura-123",
				PerfilDeUsuario.MORADOR, " (00) 00000-0000 ", " Bloco A, apto 101 ", "texto que deve ser ignorado");
	}

	private ArgumentCaptor<Usuario> prepararCadastroComSucesso() {
		when(usuarioRepositorio.existsByEmailIgnoreCase("morador@condominio-a.com")).thenReturn(false);
		when(condominioRepositorio.findById(ID_DO_CONDOMINIO))
				.thenReturn(Optional.of(new Condominio("Condomínio A", "Rua ABC, 100")));
		when(codificadorDeSenha.encode("senha-segura-123")).thenReturn("hash-da-senha");
		ArgumentCaptor<Usuario> usuarioGravado = ArgumentCaptor.forClass(Usuario.class);
		when(usuarioRepositorio.saveAndFlush(usuarioGravado.capture())).thenAnswer(chamada -> chamada.getArgument(0));
		return usuarioGravado;
	}

	@Test
	void deveCadastrarMoradorNormalizandoEmailEGuardandoASenhaCriptografada() {
		ArgumentCaptor<Usuario> usuarioGravado = prepararCadastroComSucesso();

		UsuarioResumoResposta resposta = servico.cadastrar(ID_DO_CONDOMINIO, requisicaoDeMorador());

		Usuario usuario = usuarioGravado.getValue();
		assertEquals("morador@condominio-a.com", usuario.getEmail());
		assertEquals("Morador A", usuario.getNome());
		assertEquals("hash-da-senha", usuario.getSenhaCriptografada());
		assertNotEquals("senha-segura-123", usuario.getSenhaCriptografada());
		assertEquals(PerfilDeUsuario.MORADOR, usuario.getPerfil());
		assertEquals("Condomínio A", usuario.getCondominio().getNome());
		assertEquals("Bloco A, apto 101", usuario.getUnidade());
		assertEquals("(00) 00000-0000", usuario.getTelefone());
		// Morador não tem especialidade: o texto enviado é descartado.
		assertNull(usuario.getEspecialidade());
		assertEquals("morador@condominio-a.com", resposta.email());
	}

	@Test
	void deveCadastrarPrestadorComEspecialidadeESemUnidade() {
		when(usuarioRepositorio.existsByEmailIgnoreCase("prestador@condominio-a.com")).thenReturn(false);
		when(condominioRepositorio.findById(ID_DO_CONDOMINIO))
				.thenReturn(Optional.of(new Condominio("Condomínio A", "Rua ABC, 100")));
		when(codificadorDeSenha.encode("senha-segura-123")).thenReturn("hash-da-senha");
		ArgumentCaptor<Usuario> usuarioGravado = ArgumentCaptor.forClass(Usuario.class);
		when(usuarioRepositorio.saveAndFlush(usuarioGravado.capture())).thenAnswer(chamada -> chamada.getArgument(0));

		servico.cadastrar(ID_DO_CONDOMINIO, new CadastroDeUsuarioRequisicao("Prestador A", "prestador@condominio-a.com",
				"senha-segura-123", PerfilDeUsuario.PRESTADOR, null, "texto que deve ser ignorado", " Hidráulica "));

		Usuario usuario = usuarioGravado.getValue();
		assertEquals("Hidráulica", usuario.getEspecialidade());
		assertNull(usuario.getUnidade());
		assertNull(usuario.getTelefone());
	}

	@Test
	void deveRecusarEmailJaCadastradoSemGravarNada() {
		when(usuarioRepositorio.existsByEmailIgnoreCase("morador@condominio-a.com")).thenReturn(true);

		EmailJaCadastradoExcecao erro = assertThrows(EmailJaCadastradoExcecao.class,
				() -> servico.cadastrar(ID_DO_CONDOMINIO, requisicaoDeMorador()));

		assertEquals("email", erro.getNomeDoCampo());
		verify(usuarioRepositorio, never()).saveAndFlush(any(Usuario.class));
	}

	@Test
	void deveTransformarAFalhaDoBancoEmEmailJaCadastrado() {
		when(usuarioRepositorio.existsByEmailIgnoreCase("morador@condominio-a.com")).thenReturn(false);
		when(condominioRepositorio.findById(ID_DO_CONDOMINIO))
				.thenReturn(Optional.of(new Condominio("Condomínio A", "Rua ABC, 100")));
		when(codificadorDeSenha.encode("senha-segura-123")).thenReturn("hash-da-senha");
		when(usuarioRepositorio.saveAndFlush(any(Usuario.class)))
				.thenThrow(new DataIntegrityViolationException("uk_usuario_email"));

		assertThrows(EmailJaCadastradoExcecao.class, () -> servico.cadastrar(ID_DO_CONDOMINIO, requisicaoDeMorador()));
	}

	@Test
	void deveExigirUnidadeParaMorador() {
		CadastroDeUsuarioRequisicao semUnidade = new CadastroDeUsuarioRequisicao("Morador A",
				"morador@condominio-a.com", "senha-segura-123", PerfilDeUsuario.MORADOR, null, "   ", null);

		DadosInvalidosExcecao erro = assertThrows(DadosInvalidosExcecao.class,
				() -> servico.cadastrar(ID_DO_CONDOMINIO, semUnidade));

		assertEquals("Informe a unidade do morador.", erro.getErrosPorCampo().get("unidade"));
	}

	@Test
	void deveExigirEspecialidadeParaPrestador() {
		CadastroDeUsuarioRequisicao semEspecialidade = new CadastroDeUsuarioRequisicao("Prestador A",
				"prestador@condominio-a.com", "senha-segura-123", PerfilDeUsuario.PRESTADOR, null, null, null);

		DadosInvalidosExcecao erro = assertThrows(DadosInvalidosExcecao.class,
				() -> servico.cadastrar(ID_DO_CONDOMINIO, semEspecialidade));

		assertEquals("Informe a especialidade do prestador.", erro.getErrosPorCampo().get("especialidade"));
	}

	@Test
	void deveRecusarCadastrarOutroSindico() {
		CadastroDeUsuarioRequisicao novoSindico = new CadastroDeUsuarioRequisicao("Síndico B",
				"sindico-b@condominio-a.com", "senha-segura-123", PerfilDeUsuario.SINDICO, null, null, null);

		DadosInvalidosExcecao erro = assertThrows(DadosInvalidosExcecao.class,
				() -> servico.cadastrar(ID_DO_CONDOMINIO, novoSindico));

		assertEquals("Só é possível cadastrar moradores e prestadores.", erro.getErrosPorCampo().get("perfil"));
		verify(usuarioRepositorio, never()).saveAndFlush(any(Usuario.class));
	}
}
