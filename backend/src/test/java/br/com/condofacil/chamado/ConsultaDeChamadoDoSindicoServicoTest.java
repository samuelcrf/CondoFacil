package br.com.condofacil.chamado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.condofacil.condominio.Condominio;
import br.com.condofacil.erro.RecursoNaoEncontradoExcecao;
import br.com.condofacil.usuario.PerfilDeUsuario;
import br.com.condofacil.usuario.Usuario;


@ExtendWith(MockitoExtension.class)
class ConsultaDeChamadosDoSindicoServicoTest {

    private static final Long ID_DO_CONDOMINIO = 1L;
    private static final Long ID_DO_CHAMADO = 100L;

    @Mock
    private ChamadoRepositorio chamadoRepositorio;

    @InjectMocks
    private ConsultaDeChamadosServico servico;

    private Chamado criarChamado(String titulo) {
        Condominio condominio = new Condominio("Condomínio A", "Rua ABC, 100");
        Usuario morador = new Usuario(condominio, "Morador A", "morador@condominio-a.com", "hash", PerfilDeUsuario.MORADOR);
        return new Chamado(condominio, morador, titulo, "Descrição de " + titulo);
    }

    @Test
    void deveListarTodosOsChamadosDoCondominioQuandoNaoHaFiltro() {
        when(chamadoRepositorio.findAllByCondominioIdOrderByCriadoEmDescIdDesc(ID_DO_CONDOMINIO))
                .thenReturn(List.of(criarChamado("Mais novo"), criarChamado("Mais antigo")));

        List<ChamadoResposta> lista = servico.listarDoCondominio(ID_DO_CONDOMINIO, null);

        assertEquals(2, lista.size());
        assertEquals("Mais novo", lista.get(0).titulo());
        // Sem filtro, a consulta por status nem é usada
        verify(chamadoRepositorio, never())
                .findAllByCondominioIdAndStatusOrderByCriadoEmDescIdDesc(anyLong(), any(StatusDoChamado.class));
    }

    @Test
    void deveListarSomenteOsChamadosDoStatusFiltrado() {
        when(chamadoRepositorio.findAllByCondominioIdAndStatusOrderByCriadoEmDescIdDesc(
                ID_DO_CONDOMINIO, StatusDoChamado.EM_ANDAMENTO))
                .thenReturn(List.of(criarChamado("Em andamento")));

        List<ChamadoResposta> lista = servico.listarDoCondominio(ID_DO_CONDOMINIO, StatusDoChamado.EM_ANDAMENTO);

        assertEquals(1, lista.size());
        assertEquals("Em andamento", lista.get(0).titulo());
        verify(chamadoRepositorio, never()).findAllByCondominioIdOrderByCriadoEmDescIdDesc(anyLong());
    }

    @Test
    void deveDevolverListaVaziaQuandoNenhumChamadoTemOStatusFiltrado() {
        when(chamadoRepositorio.findAllByCondominioIdAndStatusOrderByCriadoEmDescIdDesc(
                ID_DO_CONDOMINIO, StatusDoChamado.CANCELADO))
                .thenReturn(List.of());

        assertEquals(0, servico.listarDoCondominio(ID_DO_CONDOMINIO, StatusDoChamado.CANCELADO).size());
    }

    @Test
    void deveMostrarAoSindicoQualquerChamadoDoCondominio() {
        when(chamadoRepositorio.findByIdAndCondominioId(ID_DO_CHAMADO, ID_DO_CONDOMINIO))
                .thenReturn(Optional.of(criarChamado("Vazamento")));

        ChamadoResposta resposta = servico.buscarDoCondominio(ID_DO_CONDOMINIO, ID_DO_CHAMADO);

        assertEquals("Vazamento", resposta.titulo());
        assertEquals("Morador A", resposta.nomeDoMorador());
    }

    @Test
    void deveResponderNaoEncontradoQuandoOChamadoNaoExisteOuEDeOutroCondominio() {
        when(chamadoRepositorio.findByIdAndCondominioId(ID_DO_CHAMADO, ID_DO_CONDOMINIO))
                .thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoExcecao.class,
                () -> servico.buscarDoCondominio(ID_DO_CONDOMINIO, ID_DO_CHAMADO));
    }
}
