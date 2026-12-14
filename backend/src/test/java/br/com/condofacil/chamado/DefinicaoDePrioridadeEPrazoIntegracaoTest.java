package br.com.condofacil.chamado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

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
class DefinicaoDePrioridadeEPrazoIntegracaoTest {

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
    private Usuario prestadorA;
    private Chamado chamadoDoCondominioA;
    private Chamado chamadoDoCondominioB;

    @BeforeEach
    void criarOsDoisCondominiosComSeusUsuariosEChamados() {
        condominioA = condominioRepositorio.save(new Condominio("Condomínio A", "Rua ABC, 100"));
        condominioB = condominioRepositorio.save(new Condominio("Condomínio B", "Rua XYZ, 200"));
        sindicoA = criarUsuario(condominioA, "Síndico A", "sindico@condominio-a.com", PerfilDeUsuario.SINDICO);
        sindicoB = criarUsuario(condominioB, "Síndico B", "sindico@condominio-b.com", PerfilDeUsuario.SINDICO);
        moradorA = criarUsuario(condominioA, "Morador A", "morador@condominio-a.com", PerfilDeUsuario.MORADOR);
        moradorB = criarUsuario(condominioB, "Morador B", "morador@condominio-b.com", PerfilDeUsuario.MORADOR);
        prestadorA = criarUsuario(condominioA, "Prestador A", "prestador@condominio-a.com", PerfilDeUsuario.PRESTADOR);
        chamadoDoCondominioA = criarChamado(moradorA, "Chamado do A");
        chamadoDoCondominioB = criarChamado(moradorB, "Chamado do B");
    }

    private Usuario criarUsuario(Condominio condominio, String nome, String email, PerfilDeUsuario perfil) {
        return usuarioRepositorio.save(new Usuario(
                condominio, nome, email, codificadorDeSenha.encode("senha-segura-123"), perfil));
    }

    private Chamado criarChamado(Usuario morador, String titulo) {
        Chamado chamado = new Chamado(morador.getCondominio(), morador, titulo, "Descrição de " + titulo);
        chamado.setCategoria(CategoriaDoChamado.HIDRAULICA);
        chamado.setLocalDoProblema("Local de " + titulo);
        return chamadoRepositorio.save(chamado);
    }

    
    private ResultActions definirComo(Usuario usuario, Long idDoChamado, String json) throws Exception {
        return simuladorDeRequisicoes.perform(
                put("/api/chamados/" + idDoChamado + "/prioridade-e-prazo")
                        .with(user(UsuarioAutenticado.deUsuario(usuario)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json));
    }

    private static String json(String prioridade, LocalDate prazo) {
        String textoDaPrioridade = prioridade == null ? "null" : "\"" + prioridade + "\"";
        String textoDoPrazo = prazo == null ? "null" : "\"" + prazo + "\"";
        return "{\"prioridade\": " + textoDaPrioridade + ", \"prazo\": " + textoDoPrazo + "}";
    }

    // salvamento

    @Test
    void deveSalvarPrioridadeEPrazoEDevolverOChamadoAtualizado() throws Exception {
        LocalDate prazo = LocalDate.now().plusDays(7);

        definirComo(sindicoA, chamadoDoCondominioA.getId(), json("URGENTE", prazo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(chamadoDoCondominioA.getId()))
                .andExpect(jsonPath("$.prioridade").value("URGENTE"))
                .andExpect(jsonPath("$.prazo").value(prazo.toString()))
                .andExpect(jsonPath("$.titulo").value("Chamado do A"));

        // Confere que gravou mesmo no banco
        simuladorDeRequisicoes.perform(get("/api/chamados/" + chamadoDoCondominioA.getId())
                        .with(user(UsuarioAutenticado.deUsuario(sindicoA))))
                .andExpect(jsonPath("$.prioridade").value("URGENTE"))
                .andExpect(jsonPath("$.prazo").value(prazo.toString()));
    }

    @Test
    void devePermitirAlterarDeNovoSubstituindoOsValoresAnteriores() throws Exception {
        definirComo(sindicoA, chamadoDoCondominioA.getId(), json("BAIXA", LocalDate.now().plusDays(30)))
                .andExpect(status().isOk());

        definirComo(sindicoA, chamadoDoCondominioA.getId(), json("ALTA", LocalDate.now().plusDays(2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prioridade").value("ALTA"))
                .andExpect(jsonPath("$.prazo").value(LocalDate.now().plusDays(2).toString()));
    }

    @Test
    void deveSalvarSomenteAPrioridadeQuandoOPrazoNaoEInformado() throws Exception {
        definirComo(sindicoA, chamadoDoCondominioA.getId(), json("MEDIA", null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prioridade").value("MEDIA"))
                .andExpect(jsonPath("$.prazo").doesNotExist());

        assertNull(chamadoRepositorio.findById(chamadoDoCondominioA.getId()).orElseThrow().getPrazo());
    }

    @Test
    void deveAceitarPrazoDeHoje() throws Exception {
        definirComo(sindicoA, chamadoDoCondominioA.getId(), json("ALTA", LocalDate.now()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prazo").value(LocalDate.now().toString()));
    }

    //validações

    @Test
    void deveResponder400QuandoOPrazoEstaNoPassadoENaoAlterarOChamado() throws Exception {
        definirComo(sindicoA, chamadoDoCondominioA.getId(), json("ALTA", LocalDate.now().minusDays(1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Existem campos inválidos."))
                .andExpect(jsonPath("$.erros.prazo").value("O prazo não pode ser uma data que já passou."));

        Chamado chamadoDoBanco = chamadoRepositorio.findById(chamadoDoCondominioA.getId()).orElseThrow();
        assertNull(chamadoDoBanco.getPrioridade());
        assertNull(chamadoDoBanco.getPrazo());
    }

    @Test
    void devePermitirMudarSoAPrioridadeDeUmChamadoComPrazoJaVencido() throws Exception {
        LocalDate prazoVencido = LocalDate.now().minusDays(3);
        chamadoDoCondominioA.setPrazo(prazoVencido);
        chamadoRepositorio.save(chamadoDoCondominioA);

        definirComo(sindicoA, chamadoDoCondominioA.getId(), json("URGENTE", prazoVencido))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prioridade").value("URGENTE"))
                .andExpect(jsonPath("$.prazo").value(prazoVencido.toString()));
    }

    @Test
    void deveResponder400QuandoAPrioridadeNaoEInformada() throws Exception {
        definirComo(sindicoA, chamadoDoCondominioA.getId(), json(null, LocalDate.now().plusDays(3)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.prioridade").value("Escolha a prioridade."));
        definirComo(sindicoA, chamadoDoCondominioA.getId(), "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.prioridade").value("Escolha a prioridade."));
    }

    @Test
    void deveResponder400QuandoAPrioridadeNaoExisteOuADataEInvalida() throws Exception {
        definirComo(sindicoA, chamadoDoCondominioA.getId(), "{\"prioridade\": \"ENORME\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("O formato dos dados enviados é inválido."));
        definirComo(sindicoA, chamadoDoCondominioA.getId(), "{\"prioridade\": \"ALTA\", \"prazo\": \"31/12/2026\"}")
                .andExpect(status().isBadRequest());
        definirComo(sindicoA, chamadoDoCondominioA.getId(), "isto não é json")
                .andExpect(status().isBadRequest());
    }

    //isolamento e permissões

    @Test
    void deveResponder404QuandoOChamadoEDeOutroCondominioENaoAlterarOChamado() throws Exception {
        definirComo(sindicoA, chamadoDoCondominioB.getId(), json("URGENTE", LocalDate.now().plusDays(1)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value("Chamado não encontrado."));

        assertNull(chamadoRepositorio.findById(chamadoDoCondominioB.getId()).orElseThrow().getPrioridade());
    }

    @Test
    void deveResponder404QuandoOChamadoNaoExiste() throws Exception {
        definirComo(sindicoA, 999999999L, json("ALTA", null)).andExpect(status().isNotFound());
    }

    @Test
    void deveNegarParaMoradorEPrestadorMesmoComDadosInvalidos() throws Exception {
        // A permissão é conferida antes da validação: quem não é síndico recebe 403, e não 400.
        definirComo(moradorA, chamadoDoCondominioA.getId(), json("ALTA", LocalDate.now().plusDays(1)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value("Você não tem permissão para realizar esta ação."));
        definirComo(moradorA, chamadoDoCondominioA.getId(), "{}").andExpect(status().isForbidden());
        definirComo(prestadorA, chamadoDoCondominioA.getId(), json("ALTA", null)).andExpect(status().isForbidden());

        assertEquals(null, chamadoRepositorio.findById(chamadoDoCondominioA.getId()).orElseThrow().getPrioridade());
    }

    @Test
    void deveExigirLogin() throws Exception {
        simuladorDeRequisicoes.perform(
                        put("/api/chamados/" + chamadoDoCondominioA.getId() + "/prioridade-e-prazo")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json("ALTA", null)))
                .andExpect(status().isUnauthorized());
    }
}
