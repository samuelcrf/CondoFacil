package br.com.condofacil.chamado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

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
import br.com.condofacil.seguranca.UsuarioAutenticado;
import br.com.condofacil.usuario.PerfilDeUsuario;
import br.com.condofacil.usuario.Usuario;
import br.com.condofacil.usuario.UsuarioRepositorio;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("teste")
@Transactional
class AberturaDeChamadoIntegracaoTest {

    private static final String JSON_DE_CHAMADO_VALIDO = """
            {
              "categoria": "HIDRAULICA",
              "titulo": "Vazamento na garagem",
              "descricao": "Há um cano estourado pingando no teto da vaga 12.",
              "localDoProblema": "Garagem, vaga 12"
            }
            """;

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
    private Usuario moradorA;
    private Usuario sindicoA;
    private Usuario prestadorA;

    @BeforeEach
    void criarOsDoisCondominiosComSeusUsuarios() {
        condominioA = condominioRepositorio.save(new Condominio("Condomínio A", "Rua ABC, 100"));
        condominioB = condominioRepositorio.save(new Condominio("Condomínio B", "Rua XYZ, 200"));
        moradorA = criarUsuario(condominioA, "Morador A", "morador@condominio-a.com", PerfilDeUsuario.MORADOR);
        moradorA.setUnidade("Bloco A, apto 101");
        usuarioRepositorio.save(moradorA);
        sindicoA = criarUsuario(condominioA, "Síndico A", "sindico@condominio-a.com", PerfilDeUsuario.SINDICO);
        prestadorA = criarUsuario(condominioA, "Prestador A", "prestador@condominio-a.com", PerfilDeUsuario.PRESTADOR);
    }

    private Usuario criarUsuario(Condominio condominio, String nome, String email, PerfilDeUsuario perfil) {
        return usuarioRepositorio.save(new Usuario(
                condominio, nome, email, codificadorDeSenha.encode("senha-segura-123"), perfil));
    }

    private RequestPostProcessor logadoComo(Usuario usuario) {
        return user(UsuarioAutenticado.deUsuario(usuario));
    }


    private ResultActions abrirChamadoComo(Usuario usuario, String json) throws Exception {
        return simuladorDeRequisicoes.perform(post("/api/chamados")
                .with(csrf())
                .with(logadoComo(usuario))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    //abertura com sucesso

    @Test
    void deveAbrirChamadoComStatusAbertoEDadosDoMorador() throws Exception {
        abrirChamadoComo(moradorA, JSON_DE_CHAMADO_VALIDO)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.status").value("ABERTO"))
                .andExpect(jsonPath("$.categoria").value("HIDRAULICA"))
                .andExpect(jsonPath("$.titulo").value("Vazamento na garagem"))
                .andExpect(jsonPath("$.localDoProblema").value("Garagem, vaga 12"))
                .andExpect(jsonPath("$.nomeDoMorador").value("Morador A"))
                .andExpect(jsonPath("$.unidadeDoMorador").value("Bloco A, apto 101"))
                .andExpect(jsonPath("$.prioridade").doesNotExist())
                .andExpect(jsonPath("$.prazo").doesNotExist())
                .andExpect(jsonPath("$.nomeDoPrestador").doesNotExist())
                .andExpect(jsonPath("$.criadoEm").exists());

        List<Chamado> chamadosDoMorador = chamadoRepositorio.findAllByMoradorId(moradorA.getId());
        assertEquals(1, chamadosDoMorador.size());
        Chamado gravado = chamadosDoMorador.get(0);
        assertEquals(condominioA.getId(), gravado.getCondominio().getId());
        assertEquals(StatusDoChamado.ABERTO, gravado.getStatus());
        assertEquals(CategoriaDoChamado.HIDRAULICA, gravado.getCategoria());
        assertNull(gravado.getPrestador());
    }

    @Test
    void deveIgnorarCondominioMoradorEStatusEnviadosNoCorpoDoPedido() throws Exception {

        abrirChamadoComo(moradorA, """
                {
                  "categoria": "ELETRICA",
                  "titulo": "Luz queimada",
                  "descricao": "A lâmpada do corredor queimou.",
                  "localDoProblema": "Corredor do 1º andar",
                  "condominioId": %d,
                  "moradorId": %d,
                  "status": "CONCLUIDO"
                }
                """.formatted(condominioB.getId(), sindicoA.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ABERTO"))
                .andExpect(jsonPath("$.nomeDoMorador").value("Morador A"));

        Chamado gravado = chamadoRepositorio.findAllByMoradorId(moradorA.getId()).get(0);
        assertEquals(condominioA.getId(), gravado.getCondominio().getId());
        assertEquals(0, chamadoRepositorio.findAllByCondominioId(condominioB.getId()).size());
    }

    @Test
    void deveGravarOsTextosSemEspacosNasPontas() throws Exception {
        abrirChamadoComo(moradorA, """
                { "categoria": "OUTROS", "titulo": "  Portão  ", "descricao": "  Não fecha.  ", "localDoProblema": "  Entrada  " }
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titulo").value("Portão"))
                .andExpect(jsonPath("$.descricao").value("Não fecha."))
                .andExpect(jsonPath("$.localDoProblema").value("Entrada"));
    }

    //quem pode abrir

    @Test
    void deveNegarAberturaParaSindicoComErro403() throws Exception {
        abrirChamadoComo(sindicoA, JSON_DE_CHAMADO_VALIDO)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value("Você não tem permissão para realizar esta ação."));
        assertEquals(0, chamadoRepositorio.findAllByCondominioId(condominioA.getId()).size());
    }

    @Test
    void deveNegarAberturaParaPrestadorMesmoComDadosInvalidos() throws Exception {
        
        abrirChamadoComo(prestadorA, "{}").andExpect(status().isForbidden());
    }

    @Test
    void deveExigirLoginParaAbrirChamado() throws Exception {
        simuladorDeRequisicoes.perform(post("/api/chamados")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_DE_CHAMADO_VALIDO))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveExigirOTokenCsrfParaAbrirChamado() throws Exception {
        simuladorDeRequisicoes.perform(post("/api/chamados")
                        .with(logadoComo(moradorA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON_DE_CHAMADO_VALIDO))
                .andExpect(status().isForbidden());
    }

    //campos vazios e inválidos

    @Test
    void deveResponder400ComOErroDeCadaCampoVazio() throws Exception {
        abrirChamadoComo(moradorA, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.categoria").value("Escolha a categoria."))
                .andExpect(jsonPath("$.erros.titulo").value("Informe o título."))
                .andExpect(jsonPath("$.erros.descricao").value("Descreva o problema."))
                .andExpect(jsonPath("$.erros.localDoProblema").value("Informe o local do problema."));
        assertEquals(0, chamadoRepositorio.findAllByMoradorId(moradorA.getId()).size());
    }

    @Test
    void deveTratarCamposSoComEspacosComoVazios() throws Exception {
        abrirChamadoComo(moradorA, """
                { "categoria": "OUTROS", "titulo": "   ", "descricao": "   ", "localDoProblema": "   " }
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.titulo").exists())
                .andExpect(jsonPath("$.erros.descricao").exists())
                .andExpect(jsonPath("$.erros.localDoProblema").exists());
    }

    @Test
    void deveRecusarCategoriaInexistente() throws Exception {
        abrirChamadoComo(moradorA, JSON_DE_CHAMADO_VALIDO.replace("HIDRAULICA", "JARDINAGEM"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRecusarDescricaoMuitoLonga() throws Exception {
        String descricaoLonga = "a".repeat(2001);
        abrirChamadoComo(moradorA, """
                { "categoria": "OUTROS", "titulo": "Título", "descricao": "%s", "localDoProblema": "Local" }
                """.formatted(descricaoLonga))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.descricao").value("A descrição pode ter no máximo 2000 caracteres."));
    }
}