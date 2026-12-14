package br.com.condofacil.chamado;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import br.com.condofacil.condominio.Condominio;
import br.com.condofacil.erro.DadosInvalidosExcecao;
import br.com.condofacil.erro.RecursoNaoEncontradoExcecao;
import br.com.condofacil.usuario.PerfilDeUsuario;
import br.com.condofacil.usuario.Usuario;
import br.com.condofacil.usuario.UsuarioRepositorio;

@ExtendWith(MockitoExtension.class)
class AtribuicaoDePrestadorServicoTest {

    private static final Long ID_DO_CONDOMINIO = 1L;
    private static final Long ID_DO_CHAMADO = 100L;
    private static final Long ID_DO_PRESTADOR = 50L;

    @Mock
    private ChamadoRepositorio chamadoRepositorio;

    @Mock
    private UsuarioRepositorio usuarioRepositorio;

    @InjectMocks
    private AtribuicaoDePrestadorServico servico;

    private final Condominio condominio = new Condominio("Condomínio A", "Rua ABC, 100");

    private Chamado criarChamado() {
        Usuario morador = new Usuario(condominio, "Morador A", "morador@condominio-a.com", "hash", PerfilDeUsuario.MORADOR);
        return new Chamado(condominio, morador, "Vazamento", "Cano estourado");
    }

    private Usuario criarUsuario(PerfilDeUsuario perfil, boolean ativo) {
        Usuario usuario = new Usuario(condominio, "Usuário " + perfil, "usuario@condominio-a.com", "hash", perfil);
        usuario.setAtivo(ativo);
        ReflectionTestUtils.setField(usuario, "id", ID_DO_PRESTADOR);
        return usuario;
    }

    private void prepararChamadoNoRepositorio(Chamado chamado) {
        when(chamadoRepositorio.findByIdAndCondominioId(ID_DO_CHAMADO, ID_DO_CONDOMINIO))
                .thenReturn(Optional.of(chamado));
    }

    private AtribuicaoDePrestadorRequisicao requisicaoDoPrestador() {
        return new AtribuicaoDePrestadorRequisicao(ID_DO_PRESTADOR);
    }

    @Test
    void deveAtribuirOPrestadorAtivoAoChamado() {
        Chamado chamado = criarChamado();
        Usuario prestador = criarUsuario(PerfilDeUsuario.PRESTADOR, true);
        prepararChamadoNoRepositorio(chamado);
        when(usuarioRepositorio.findByIdAndCondominioId(ID_DO_PRESTADOR, ID_DO_CONDOMINIO))
                .thenReturn(Optional.of(prestador));
        when(chamadoRepositorio.saveAndFlush(chamado)).thenReturn(chamado);

        ChamadoResposta resposta = servico.atribuir(ID_DO_CONDOMINIO, ID_DO_CHAMADO, requisicaoDoPrestador());

        assertSame(prestador, chamado.getPrestador());
        assertEquals(ID_DO_PRESTADOR, resposta.idDoPrestador());
        assertEquals("Usuário PRESTADOR", resposta.nomeDoPrestador());
    }

    @Test
    void deveRecusarPrestadorDesativadoSemAlterarOChamado() {
        Chamado chamado = criarChamado();
        prepararChamadoNoRepositorio(chamado);
        when(usuarioRepositorio.findByIdAndCondominioId(ID_DO_PRESTADOR, ID_DO_CONDOMINIO))
                .thenReturn(Optional.of(criarUsuario(PerfilDeUsuario.PRESTADOR, false)));

        DadosInvalidosExcecao excecao = assertThrows(DadosInvalidosExcecao.class,
                () -> servico.atribuir(ID_DO_CONDOMINIO, ID_DO_CHAMADO, requisicaoDoPrestador()));

        assertEquals("Este prestador está desativado e não pode receber chamados.",
                excecao.getErrosPorCampo().get("idDoPrestador"));
        assertNull(chamado.getPrestador());
        verify(chamadoRepositorio, never()).saveAndFlush(any(Chamado.class));
    }

    @Test
    void deveRecusarUsuarioQueNaoEPrestador() {
        Chamado chamado = criarChamado();
        prepararChamadoNoRepositorio(chamado);
        when(usuarioRepositorio.findByIdAndCondominioId(ID_DO_PRESTADOR, ID_DO_CONDOMINIO))
                .thenReturn(Optional.of(criarUsuario(PerfilDeUsuario.MORADOR, true)));

        DadosInvalidosExcecao excecao = assertThrows(DadosInvalidosExcecao.class,
                () -> servico.atribuir(ID_DO_CONDOMINIO, ID_DO_CHAMADO, requisicaoDoPrestador()));

        assertEquals("O usuário escolhido não é um prestador.", excecao.getErrosPorCampo().get("idDoPrestador"));
        assertNull(chamado.getPrestador());
        verify(chamadoRepositorio, never()).saveAndFlush(any(Chamado.class));
    }

    @Test
    void deveRecusarPrestadorQueNaoExisteNoCondominio() {
        Chamado chamado = criarChamado();
        prepararChamadoNoRepositorio(chamado);
        when(usuarioRepositorio.findByIdAndCondominioId(ID_DO_PRESTADOR, ID_DO_CONDOMINIO))
                .thenReturn(Optional.empty());

        DadosInvalidosExcecao excecao = assertThrows(DadosInvalidosExcecao.class,
                () -> servico.atribuir(ID_DO_CONDOMINIO, ID_DO_CHAMADO, requisicaoDoPrestador()));

        assertEquals("Prestador não encontrado.", excecao.getErrosPorCampo().get("idDoPrestador"));
        verify(chamadoRepositorio, never()).saveAndFlush(any(Chamado.class));
    }

    @Test
    void deveResponderNaoEncontradoQuandoOChamadoNaoExisteOuEDeOutroCondominio() {
        when(chamadoRepositorio.findByIdAndCondominioId(ID_DO_CHAMADO, ID_DO_CONDOMINIO))
                .thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoExcecao.class,
                () -> servico.atribuir(ID_DO_CONDOMINIO, ID_DO_CHAMADO, requisicaoDoPrestador()));
        verify(chamadoRepositorio, never()).saveAndFlush(any(Chamado.class));
    }
}