package br.com.condofacil.seguranca;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import br.com.condofacil.condominio.Condominio;
import br.com.condofacil.condominio.CondominioRepositorio;
import br.com.condofacil.usuario.PerfilDeUsuario;
import br.com.condofacil.usuario.Usuario;
import br.com.condofacil.usuario.UsuarioRepositorio;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("teste")
@Transactional
class CadastroDeUsuarioIntegracaoTest {

    private static final String SENHA_DO_NOVO_USUARIO = "senha-segura-123";

    
    private static final String JSON_DE_MORADOR_VALIDO = """
            {
              "nome": "Morador A",
              "email": "Morador@Condominio-A.com",
              "senha": "senha-segura-123",
              "perfil": "MORADOR",
              "telefone": "(00) 00000-0000",
              "unidade": "Bloco A, apto 101"
            }
            """;

    @Autowired
    private MockMvc simuladorDeRequisicoes;

    @Autowired
    private CondominioRepositorio condominioRepositorio;

    @Autowired
    private UsuarioRepositorio usuarioRepositorio;

    @Autowired
    private PasswordEncoder codificadorDeSenha;

    private Condominio condominioA;
    private Condominio condominioB;
    private Usuario sindicoA;
    private Usuario sindicoB;
    private Usuario moradorExistenteA;
    private Usuario prestadorExistenteA;

    @BeforeEach
    void criarOsDoisCondominiosComSeusUsuarios() {
        condominioA = condominioRepositorio.save(new Condominio("Condomínio A", "Rua ABC, 100"));
        condominioB = condominioRepositorio.save(new Condominio("Condomínio B", "Rua XYZ, 200"));
        sindicoA = criarUsuario(condominioA, "Síndico A", "sindico@condominio-a.com", PerfilDeUsuario.SINDICO);
        sindicoB = criarUsuario(condominioB, "Síndico B", "sindico@condominio-b.com", PerfilDeUsuario.SINDICO);
        moradorExistenteA = criarUsuario(condominioA, "Morador Antigo", "antigo@condominio-a.com", PerfilDeUsuario.MORADOR);
        prestadorExistenteA = criarUsuario(condominioA, "Prestador Antigo", "prestador@condominio-a.com", PerfilDeUsuario.PRESTADOR);
    }

    private Usuario criarUsuario(Condominio condominio, String nome, String email, PerfilDeUsuario perfil) {
        return usuarioRepositorio.save(new Usuario(
                condominio, nome, email, codificadorDeSenha.encode(SENHA_DO_NOVO_USUARIO), perfil));
    }

    private RequestPostProcessor logadoComo(Usuario usuario) {
        return user(UsuarioAutenticado.deUsuario(usuario));
    }

    // Envia o POST /api/usuarios como o usuário informado
    private ResultActions cadastrarComo(Usuario quemCadastra, String json) throws Exception {
        return simuladorDeRequisicoes.perform(post("/api/usuarios")
                .with(csrf())
                .with(logadoComo(quemCadastra))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    //cadastro com sucesso

    @Test
    void deveCadastrarMoradorNoCondominioDoSindicoSemDevolverASenha() throws Exception {
        cadastrarComo(sindicoA, JSON_DE_MORADOR_VALIDO)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("morador@condominio-a.com"))
                .andExpect(jsonPath("$.perfil").value("MORADOR"))
                .andExpect(jsonPath("$.unidade").value("Bloco A, apto 101"))
                .andExpect(jsonPath("$.ativo").value(true))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.senhaCriptografada").doesNotExist());

        Usuario gravado = usuarioRepositorio.findByEmailIgnoreCase("morador@condominio-a.com").orElseThrow();
        assertEquals(condominioA.getId(), gravado.getCondominio().getId());
        
        assertNotEquals(SENHA_DO_NOVO_USUARIO, gravado.getSenhaCriptografada());
        assertTrue(codificadorDeSenha.matches(SENHA_DO_NOVO_USUARIO, gravado.getSenhaCriptografada()));
    }

    @Test
    void deveCadastrarPrestadorComEspecialidade() throws Exception {
        cadastrarComo(sindicoA, """
                {
                  "nome": "Prestador B",
                  "email": "prestador-b@condominio-a.com",
                  "senha": "senha-segura-123",
                  "perfil": "PRESTADOR",
                  "especialidade": "Hidráulica"
                }
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.perfil").value("PRESTADOR"))
                .andExpect(jsonPath("$.especialidade").value("Hidráulica"))
                .andExpect(jsonPath("$.unidade").doesNotExist());
    }

    @Test
    void deveCadastrarNoCondominioDoSindicoLogadoEMaisEmNenhumOutro() throws Exception {
        cadastrarComo(sindicoB, JSON_DE_MORADOR_VALIDO).andExpect(status().isCreated());

        Usuario gravado = usuarioRepositorio.findByEmailIgnoreCase("morador@condominio-a.com").orElseThrow();
        assertEquals(condominioB.getId(), gravado.getCondominio().getId());
    }

    @Test
    void deveAparecerNaListaDoSindicoDepoisDeCadastrado() throws Exception {
        cadastrarComo(sindicoA, JSON_DE_MORADOR_VALIDO).andExpect(status().isCreated());

        // Antes: síndico + morador antigo + prestador antigo = 3. Agora: 4.
        simuladorDeRequisicoes.perform(get("/api/usuarios").with(logadoComo(sindicoA)))
                .andExpect(jsonPath("$", hasSize(4)));
        // O outro condomínio continua com 1 (só o síndico B).
        simuladorDeRequisicoes.perform(get("/api/usuarios").with(logadoComo(sindicoB)))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void deveDeixarOMoradorCadastradoEntrarNoSistemaComASenhaDefinida() throws Exception {
        cadastrarComo(sindicoA, JSON_DE_MORADOR_VALIDO).andExpect(status().isCreated());

        simuladorDeRequisicoes.perform(post("/api/autenticacao/login")
                        .with(csrf())
                        .param("email", "MORADOR@condominio-a.com")
                        .param("senha", SENHA_DO_NOVO_USUARIO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("MORADOR"))
                .andExpect(jsonPath("$.idDoCondominio").value(condominioA.getId()));
    }

    //e-mail repetido

    @Test
    void deveRecusarEmailJaCadastradoNoMesmoCondominioIgnorandoMaiusculas() throws Exception {
        cadastrarComo(sindicoA, JSON_DE_MORADOR_VALIDO.replace("Morador@Condominio-A.com", "ANTIGO@Condominio-A.com"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erros.email").value("Este e-mail já está em uso."));
    }

    @Test
    void deveRecusarEmailJaUsadoEmOutroCondominio() throws Exception {
        // O e-mail é o login: precisa ser único no sistema inteiro.
        cadastrarComo(sindicoA, JSON_DE_MORADOR_VALIDO.replace("Morador@Condominio-A.com", "sindico@condominio-b.com"))
                .andExpect(status().isConflict());
    }

    //quem pode cadastrar

    @Test
    void deveNegarOCadastroParaMoradorComErro403() throws Exception {
        cadastrarComo(moradorExistenteA, JSON_DE_MORADOR_VALIDO)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value("Você não tem permissão para realizar esta ação."));
    }

    @Test
    void deveNegarOCadastroParaPrestadorMesmoComDadosInvalidos() throws Exception {
        //quem não pode cadastrar recebe 403, e nao 400.
        cadastrarComo(prestadorExistenteA, "{}").andExpect(status().isForbidden());
    }

    @Test
    void deveExigirLoginParaCadastrar() throws Exception {
        simuladorDeRequisicoes.perform(post("/api/usuarios")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_DE_MORADOR_VALIDO))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveExigirOTokenCsrfParaCadastrar() throws Exception {
        simuladorDeRequisicoes.perform(post("/api/usuarios")
                        .with(logadoComo(sindicoA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_DE_MORADOR_VALIDO))
                .andExpect(status().isForbidden());
    }

    //dados inválidos

    @Test
    void deveResponder400ComOErroDeCadaCampoInvalido() throws Exception {
        cadastrarComo(sindicoA, """
                {
                  "nome": "",
                  "email": "isto-nao-e-email",
                  "senha": "curta",
                  "perfil": "MORADOR",
                  "unidade": "Bloco A, apto 101"
                }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.nome").exists())
                .andExpect(jsonPath("$.erros.email").exists())
                .andExpect(jsonPath("$.erros.senha").value("A senha deve ter de 8 a 72 caracteres."));
    }

    @Test
    void deveExigirUnidadeParaMorador() throws Exception {
        cadastrarComo(sindicoA, """
                { "nome": "Morador A", "email": "novo@condominio-a.com", "senha": "senha-segura-123", "perfil": "MORADOR" }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.unidade").value("Informe a unidade do morador."));
    }

    @Test
    void deveExigirEspecialidadeParaPrestador() throws Exception {
        cadastrarComo(sindicoA, """
                { "nome": "Prestador A", "email": "novo@condominio-a.com", "senha": "senha-segura-123", "perfil": "PRESTADOR" }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.especialidade").value("Informe a especialidade do prestador."));
    }

    @Test
    void deveRecusarCadastrarOutroSindico() throws Exception {
        cadastrarComo(sindicoA, """
                { "nome": "Síndico C", "email": "sindico-c@condominio-a.com", "senha": "senha-segura-123", "perfil": "SINDICO" }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.perfil").value("Só é possível cadastrar moradores e prestadores."));
    }

    @Test
    void deveRecusarPerfilInexistente() throws Exception {
        cadastrarComo(sindicoA, JSON_DE_MORADOR_VALIDO.replace("MORADOR", "ADMINISTRADOR"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveExigirOPerfil() throws Exception {
        cadastrarComo(sindicoA, """
                { "nome": "Morador A", "email": "novo@condominio-a.com", "senha": "senha-segura-123" }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.perfil").value("Informe o perfil."));
    }
}