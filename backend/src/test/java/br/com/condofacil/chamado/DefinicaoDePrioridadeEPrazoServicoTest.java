package br.com.condofacil.chamado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.condofacil.condominio.Condominio;
import br.com.condofacil.erro.DadosInvalidosExcecao;
import br.com.condofacil.erro.RecursoNaoEncontradoExcecao;
import br.com.condofacil.usuario.PerfilDeUsuario;
import br.com.condofacil.usuario.Usuario;


@ExtendWith(MockitoExtension.class)
class DefinicaoDePrioridadeEPrazoServicoTest {

    private static final Long ID_DO_CONDOMINIO = 1L;
    private static final Long ID_DO_CHAMADO = 100L;

    @Mock
    private ChamadoRepositorio chamadoRepositorio;

    @InjectMocks
    private DefinicaoDePrioridadeEPrazoServico servico;

    private Chamado criarChamado() {
        Condominio condominio = new Condominio("Condomínio A", "Rua ABC, 100");
        Usuario morador = new Usuario(condominio, "Morador A", "morador@condominio-a.com", "hash", PerfilDeUsuario.MORADOR);
        return new Chamado(condominio, morador, "Vazamento", "Cano estourado");
    }

    private void prepararRepositorioCom(Chamado chamado) {
        when(chamadoRepositorio.findByIdAndCondominioId(ID_DO_CHAMADO, ID_DO_CONDOMINIO))
                .thenReturn(Optional.of(chamado));
        when(chamadoRepositorio.saveAndFlush(chamado)).thenReturn(chamado);
    }

    @Test
    void deveSalvarAPrioridadeEOPrazoNoChamado() {
        Chamado chamado = criarChamado();
        prepararRepositorioCom(chamado);
        LocalDate prazo = LocalDate.now().plusDays(5);

        ChamadoResposta resposta = servico.definir(ID_DO_CONDOMINIO, ID_DO_CHAMADO,
                new DefinicaoDePrioridadeEPrazoRequisicao(PrioridadeDoChamado.URGENTE, prazo));

        assertEquals(PrioridadeDoChamado.URGENTE, chamado.getPrioridade());
        assertEquals(prazo, chamado.getPrazo());
        assertEquals(PrioridadeDoChamado.URGENTE, resposta.prioridade());
        assertEquals(prazo, resposta.prazo());
    }

    @Test
    void deveAceitarPrazoDeHoje() {
        Chamado chamado = criarChamado();
        prepararRepositorioCom(chamado);

        servico.definir(ID_DO_CONDOMINIO, ID_DO_CHAMADO,
                new DefinicaoDePrioridadeEPrazoRequisicao(PrioridadeDoChamado.ALTA, LocalDate.now()));

        assertEquals(LocalDate.now(), chamado.getPrazo());
    }

    @Test
    void deveAceitarChamadoSemPrazoERemoverOPrazoAnterior() {
        Chamado chamado = criarChamado();
        chamado.setPrazo(LocalDate.now().plusDays(3));
        prepararRepositorioCom(chamado);

        servico.definir(ID_DO_CONDOMINIO, ID_DO_CHAMADO,
                new DefinicaoDePrioridadeEPrazoRequisicao(PrioridadeDoChamado.BAIXA, null));

        assertEquals(PrioridadeDoChamado.BAIXA, chamado.getPrioridade());
        assertNull(chamado.getPrazo());
    }

    @Test
    void deveRecusarPrazoNoPassadoSemAlterarOChamado() {
        Chamado chamado = criarChamado();
        when(chamadoRepositorio.findByIdAndCondominioId(ID_DO_CHAMADO, ID_DO_CONDOMINIO))
                .thenReturn(Optional.of(chamado));

        DadosInvalidosExcecao excecao = assertThrows(DadosInvalidosExcecao.class,
                () -> servico.definir(ID_DO_CONDOMINIO, ID_DO_CHAMADO,
                        new DefinicaoDePrioridadeEPrazoRequisicao(
                                PrioridadeDoChamado.ALTA, LocalDate.now().minusDays(1))));

        assertEquals("O prazo não pode ser uma data que já passou.", excecao.getErrosPorCampo().get("prazo"));
        assertNull(chamado.getPrioridade());
        assertNull(chamado.getPrazo());
        verify(chamadoRepositorio, never()).saveAndFlush(any(Chamado.class));
    }

    @Test
    void deveAceitarPrazoJaVencidoQuandoEIgualAoPrazoQueOChamadoJaTinha() {

        Chamado chamado = criarChamado();
        LocalDate prazoVencido = LocalDate.now().minusDays(2);
        chamado.setPrazo(prazoVencido);
        prepararRepositorioCom(chamado);

        servico.definir(ID_DO_CONDOMINIO, ID_DO_CHAMADO,
                new DefinicaoDePrioridadeEPrazoRequisicao(PrioridadeDoChamado.URGENTE, prazoVencido));

        assertEquals(PrioridadeDoChamado.URGENTE, chamado.getPrioridade());
        assertEquals(prazoVencido, chamado.getPrazo());
    }

    @Test
    void deveResponderNaoEncontradoQuandoOChamadoNaoExisteOuEDeOutroCondominio() {
        when(chamadoRepositorio.findByIdAndCondominioId(ID_DO_CHAMADO, ID_DO_CONDOMINIO))
                .thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoExcecao.class,
                () -> servico.definir(ID_DO_CONDOMINIO, ID_DO_CHAMADO,
                        new DefinicaoDePrioridadeEPrazoRequisicao(PrioridadeDoChamado.MEDIA, null)));
        verify(chamadoRepositorio, never()).saveAndFlush(any(Chamado.class));
    }
}
