package br.com.condofacil.chamado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import br.com.condofacil.usuario.PerfilDeUsuario;

class RegrasDeTransicaoDeStatusTest {

    
    private record Transicao(PerfilDeUsuario perfil, StatusDoChamado de, StatusDoChamado para) {
    }


    private static final List<Transicao> PERMITIDAS = List.of(
            // Síndico
            new Transicao(PerfilDeUsuario.SINDICO, StatusDoChamado.ABERTO, StatusDoChamado.EM_ANDAMENTO),
            new Transicao(PerfilDeUsuario.SINDICO, StatusDoChamado.ABERTO, StatusDoChamado.CANCELADO),
            new Transicao(PerfilDeUsuario.SINDICO, StatusDoChamado.EM_ANDAMENTO, StatusDoChamado.CONCLUIDO),
            new Transicao(PerfilDeUsuario.SINDICO, StatusDoChamado.EM_ANDAMENTO, StatusDoChamado.CANCELADO),
            new Transicao(PerfilDeUsuario.SINDICO, StatusDoChamado.CONCLUIDO, StatusDoChamado.EM_ANDAMENTO),
            // Prestador
            new Transicao(PerfilDeUsuario.PRESTADOR, StatusDoChamado.ABERTO, StatusDoChamado.EM_ANDAMENTO),
            new Transicao(PerfilDeUsuario.PRESTADOR, StatusDoChamado.EM_ANDAMENTO, StatusDoChamado.CONCLUIDO),
            // Morador
            new Transicao(PerfilDeUsuario.MORADOR, StatusDoChamado.ABERTO, StatusDoChamado.CANCELADO));

    @Test
    void devePermitirExatamenteAsMudancasDaTabelaERecusarTodasAsOutras() {
        for (PerfilDeUsuario perfil : PerfilDeUsuario.values()) {
            for (StatusDoChamado de : StatusDoChamado.values()) {
                for (StatusDoChamado para : StatusDoChamado.values()) {
                    boolean esperado = PERMITIDAS.contains(new Transicao(perfil, de, para));
                    assertEquals(esperado, RegrasDeTransicaoDeStatus.perfilPodeMudar(perfil, de, para),
                            perfil + ": " + de + " -> " + para);
                }
            }
        }
    }

    @Test
    void deveListarOsStatusPermitidosDeCadaPerfilNaOrdemDosBotoes() {
        assertEquals(List.of(StatusDoChamado.EM_ANDAMENTO, StatusDoChamado.CANCELADO),
                RegrasDeTransicaoDeStatus.statusPermitidos(PerfilDeUsuario.SINDICO, StatusDoChamado.ABERTO));
        assertEquals(List.of(StatusDoChamado.EM_ANDAMENTO),
                RegrasDeTransicaoDeStatus.statusPermitidos(PerfilDeUsuario.PRESTADOR, StatusDoChamado.ABERTO));
        assertEquals(List.of(StatusDoChamado.CANCELADO),
                RegrasDeTransicaoDeStatus.statusPermitidos(PerfilDeUsuario.MORADOR, StatusDoChamado.ABERTO));
    }

    @Test
    void deveDevolverListaVaziaQuandoOPerfilNaoTemSaidaNaqueleStatus() {
        
        for (PerfilDeUsuario perfil : PerfilDeUsuario.values()) {
            assertTrue(RegrasDeTransicaoDeStatus.statusPermitidos(perfil, StatusDoChamado.CANCELADO).isEmpty());
        }
        assertTrue(RegrasDeTransicaoDeStatus.statusPermitidos(PerfilDeUsuario.PRESTADOR, StatusDoChamado.CONCLUIDO).isEmpty());
        assertTrue(RegrasDeTransicaoDeStatus.statusPermitidos(PerfilDeUsuario.MORADOR, StatusDoChamado.EM_ANDAMENTO).isEmpty());
    }

    @Test
    void deveIdentificarMudancasQueNenhumPerfilPodeFazer() {
        
        assertFalse(RegrasDeTransicaoDeStatus.algumPerfilPodeMudar(StatusDoChamado.CANCELADO, StatusDoChamado.ABERTO));
        assertFalse(RegrasDeTransicaoDeStatus.algumPerfilPodeMudar(StatusDoChamado.CANCELADO, StatusDoChamado.EM_ANDAMENTO));
        assertFalse(RegrasDeTransicaoDeStatus.algumPerfilPodeMudar(StatusDoChamado.CONCLUIDO, StatusDoChamado.ABERTO));
        assertFalse(RegrasDeTransicaoDeStatus.algumPerfilPodeMudar(StatusDoChamado.EM_ANDAMENTO, StatusDoChamado.ABERTO));
        assertFalse(RegrasDeTransicaoDeStatus.algumPerfilPodeMudar(StatusDoChamado.ABERTO, StatusDoChamado.CONCLUIDO));
        // Mudanças que algum perfil pode fazer
        assertTrue(RegrasDeTransicaoDeStatus.algumPerfilPodeMudar(StatusDoChamado.ABERTO, StatusDoChamado.CANCELADO));
        assertTrue(RegrasDeTransicaoDeStatus.algumPerfilPodeMudar(StatusDoChamado.CONCLUIDO, StatusDoChamado.EM_ANDAMENTO));
    }

    @Test
    void deveTerUmRotuloParaCadaStatus() {
        for (StatusDoChamado status : StatusDoChamado.values()) {
            assertFalse(RegrasDeTransicaoDeStatus.rotuloDoStatus(status).isBlank());
        }
        assertEquals("Em andamento", RegrasDeTransicaoDeStatus.rotuloDoStatus(StatusDoChamado.EM_ANDAMENTO));
    }
}
