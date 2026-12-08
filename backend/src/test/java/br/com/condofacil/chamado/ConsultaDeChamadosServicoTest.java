package br.com.condofacil.chamado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import br.com.condofacil.condominio.Condominio;
import br.com.condofacil.erro.RecursoNaoEncontradoExcecao;
import br.com.condofacil.usuario.PerfilDeUsuario;
import br.com.condofacil.usuario.Usuario;


@ExtendWith(MockitoExtension.class)
class ConsultaDeChamadosServicoTest {

    private static final Long ID_DO_CONDOMINIO = 1L;
    private static final Long ID_DO_MORADOR = 10L;
    private static final Long ID_DE_OUTRO_MORADOR = 11L;
    private static final Long ID_DO_CHAMADO = 100L;

    @Mock
    private ChamadoRepositorio chamadoRepositorio;

    @InjectMocks
    private ConsultaDeChamadosServico servico;

    
    private Usuario criarMorador(Long id, String nome) {
        Usuario morador = new Usuario(
                new Condominio("Condomínio A", "Rua ABC, 100"), nome, nome + "@condominio-a.com", "hash",
                PerfilDeUsuario.MORADOR);
        ReflectionTestUtils.setField(morador, "id", id);
        return morador;
    }

    private Chamado criarChamado(Usuario morador, String titulo) {
        return new Chamado(morador.getCondominio(), morador, titulo, "Descrição de " + titulo);
    }

    @Test
    void deveListarOsChamadosDoMoradorNaOrdemDoRepositorio() {
        Usuario morador = criarMorador(ID_DO_MORADOR, "morador");
        when(chamadoRepositorio.findAllByCondominioIdAndMoradorIdOrderByCriadoEmDescIdDesc(
                ID_DO_CONDOMINIO, ID_DO_MORADOR))
                .thenReturn(List.of(criarChamado(morador, "Mais novo"), criarChamado(morador, "Mais antigo")));

        List<ChamadoResposta> lista = servico.listarDoMorador(ID_DO_CONDOMINIO, ID_DO_MORADOR);

        assertEquals(2, lista.size());
        assertEquals("Mais novo", lista.get(0).titulo());
        assertEquals("Mais antigo", lista.get(1).titulo());
    }

    @Test
    void deveDevolverListaVaziaQuandoOMoradorNaoTemChamados() {
        when(chamadoRepositorio.findAllByCondominioIdAndMoradorIdOrderByCriadoEmDescIdDesc(
                ID_DO_CONDOMINIO, ID_DO_MORADOR))
                .thenReturn(List.of());

        assertEquals(0, servico.listarDoMorador(ID_DO_CONDOMINIO, ID_DO_MORADOR).size());
    }

    @Test
    void deveMostrarOChamadoAoMoradorQueOAbriu() {
        Chamado chamado = criarChamado(criarMorador(ID_DO_MORADOR, "morador"), "Vazamento");
        when(chamadoRepositorio.findByIdAndCondominioId(ID_DO_CHAMADO, ID_DO_CONDOMINIO))
                .thenReturn(Optional.of(chamado));

        ChamadoResposta resposta = servico.buscarDoMorador(ID_DO_CONDOMINIO, ID_DO_MORADOR, ID_DO_CHAMADO);

        assertEquals("Vazamento", resposta.titulo());
        assertEquals(ID_DO_MORADOR, resposta.idDoMorador());
    }

    @Test
    void deveNegarOChamadoDeOutroMoradorDoMesmoCondominio() {
        Chamado chamadoDeOutro = criarChamado(criarMorador(ID_DE_OUTRO_MORADOR, "outro"), "Vazamento");
        when(chamadoRepositorio.findByIdAndCondominioId(ID_DO_CHAMADO, ID_DO_CONDOMINIO))
                .thenReturn(Optional.of(chamadoDeOutro));

        assertThrows(AccessDeniedException.class,
                () -> servico.buscarDoMorador(ID_DO_CONDOMINIO, ID_DO_MORADOR, ID_DO_CHAMADO));
    }

    @Test
    void deveResponderNaoEncontradoQuandoOChamadoNaoExisteOuEDeOutroCondominio() {
        
        when(chamadoRepositorio.findByIdAndCondominioId(ID_DO_CHAMADO, ID_DO_CONDOMINIO))
                .thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoExcecao.class,
                () -> servico.buscarDoMorador(ID_DO_CONDOMINIO, ID_DO_MORADOR, ID_DO_CHAMADO));
    }
}
