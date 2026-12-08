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
class ConsultaDeChamadosIntegracaoTest {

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
    private Usuario moradorA1;
    private Usuario moradorA2;
    private Usuario moradorB;
    private Usuario sindicoA;
    private Usuario prestadorA;

    @BeforeEach
    void criarOsDoisCondominiosComSeusUsuarios() {
        condominioA = condominioRepositorio.save(new Condominio("Condomínio A", "Rua ABC, 100"));
        condominioB = condominioRepositorio.save(new Condominio("Condomínio B", "Rua XYZ, 200"));
        moradorA1 = criarUsuario(condominioA, "Morador A1", "morador1@condominio-a.com", PerfilDeUsuario.MORADOR);
        moradorA2 = criarUsuario(condominioA, "Morador A2", "morador2@condominio-a.com", PerfilDeUsuario.MORADOR);
        moradorB = criarUsuario(condominioB, "Morador B", "morador@condominio-b.com", PerfilDeUsuario.MORADOR);
        sindicoA = criarUsuario(condominioA, "Síndico A", "sindico@condominio-a.com", PerfilDeUsuario.SINDICO);
        prestadorA = criarUsuario(condominioA, "Prestador A", "prestador@condominio-a.com", PerfilDeUsuario.PRESTADOR);
    }

    private Usuario criarUsuario(Condominio condominio, String nome, String email, PerfilDeUsuario perfil) {
        return usuarioRepositorio.save(new Usuario(
                condominio, nome, email, codificadorDeSenha.encode("senha-segura-123"), perfil));
    }

    private Chamado criarChamado(Usuario morador, String titulo) {
        Chamado chamado = new Chamado(morador.getCondominio(), morador, titulo, "Descrição de " + titulo);
        chamado.setCategoria(CategoriaDoChamado.ELETRICA);
        chamado.setLocalDoProblema("Local de " + titulo);
        return chamadoRepositorio.save(chamado);
    }

    private ResultActions consultarComo(Usuario usuario, String endereco) throws Exception {
        return simuladorDeRequisicoes.perform(get(endereco).with(user(UsuarioAutenticado.deUsuario(usuario))));
    }

    //lista dos meus chamados

    @Test
    void deveListarSomenteOsChamadosDoMoradorLogadoDoMaisNovoParaOMaisAntigo() throws Exception {
        criarChamado(moradorA1, "Primeiro do A1");
        criarChamado(moradorA1, "Segundo do A1");
        criarChamado(moradorA2, "Chamado do A2");
        criarChamado(moradorB, "Chamado do B");

        consultarComo(moradorA1, "/api/chamados/meus")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].titulo").value("Segundo do A1"))
                .andExpect(jsonPath("$[1].titulo").value("Primeiro do A1"))
                .andExpect(jsonPath("$[0].status").value("ABERTO"))
                .andExpect(jsonPath("$[0].categoria").value("ELETRICA"))
                .andExpect(jsonPath("$[0].nomeDoMorador").value("Morador A1"));
    }

    @Test
    void deveDevolverListaVaziaQuandoOMoradorNaoTemChamados() throws Exception {
        criarChamado(moradorA2, "Chamado do A2");

        consultarComo(moradorA1, "/api/chamados/meus")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void deveNegarAListaParaSindicoEPrestador() throws Exception {
        consultarComo(sindicoA, "/api/chamados/meus")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value("Você não tem permissão para realizar esta ação."));
        consultarComo(prestadorA, "/api/chamados/meus").andExpect(status().isForbidden());
    }

    @Test
    void deveExigirLoginParaListar() throws Exception {
        simuladorDeRequisicoes.perform(get("/api/chamados/meus")).andExpect(status().isUnauthorized());
    }

    //detalhe de um chamado

    @Test
    void deveMostrarODetalheDoProprioChamado() throws Exception {
        Chamado chamado = criarChamado(moradorA1, "Luz queimada");

        consultarComo(moradorA1, "/api/chamados/" + chamado.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(chamado.getId()))
                .andExpect(jsonPath("$.titulo").value("Luz queimada"))
                .andExpect(jsonPath("$.descricao").value("Descrição de Luz queimada"))
                .andExpect(jsonPath("$.localDoProblema").value("Local de Luz queimada"))
                .andExpect(jsonPath("$.status").value("ABERTO"))
                .andExpect(jsonPath("$.nomeDoMorador").value("Morador A1"))
                .andExpect(jsonPath("$.nomeDoPrestador").doesNotExist());
    }

    @Test
    void deveNegarOChamadoDeOutroMoradorDoMesmoCondominioComErro403() throws Exception {
        Chamado chamadoDoOutro = criarChamado(moradorA2, "Chamado do A2");

        consultarComo(moradorA1, "/api/chamados/" + chamadoDoOutro.getId())
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value("Você não tem permissão para realizar esta ação."))
                .andExpect(jsonPath("$.titulo").doesNotExist());
    }

    @Test
    void deveResponder404ParaChamadoDeOutroCondominio() throws Exception {
        Chamado chamadoDeOutroCondominio = criarChamado(moradorB, "Chamado do B");

        consultarComo(moradorA1, "/api/chamados/" + chamadoDeOutroCondominio.getId())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Chamado não encontrado."));
    }

    @Test
    void deveResponder404ParaChamadoInexistente() throws Exception {
        consultarComo(moradorA1, "/api/chamados/999999999")
                .andExpect(status().isNotFound());
    }

    @Test
    void deveNegarODetalheParaPrestador() throws Exception {
        Chamado chamado = criarChamado(moradorA1, "Luz queimada");

        consultarComo(prestadorA, "/api/chamados/" + chamado.getId()).andExpect(status().isForbidden());
    }

    @Test
    void deveExigirLoginParaVerODetalhe() throws Exception {
        Chamado chamado = criarChamado(moradorA1, "Luz queimada");

        simuladorDeRequisicoes.perform(get("/api/chamados/" + chamado.getId()))
                .andExpect(status().isUnauthorized());
    }
}