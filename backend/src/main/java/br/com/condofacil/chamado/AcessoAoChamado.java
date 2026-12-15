package br.com.condofacil.chamado;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import br.com.condofacil.erro.RecursoNaoEncontradoExcecao;
import br.com.condofacil.usuario.PerfilDeUsuario;

@Component
public class AcessoAoChamado {

    private final ChamadoRepositorio chamadoRepositorio;

    public AcessoAoChamado(ChamadoRepositorio chamadoRepositorio) {
        this.chamadoRepositorio = chamadoRepositorio;
    }

    public Chamado buscarVisivelPara(Long idDoCondominio, Long idDoUsuario, PerfilDeUsuario perfil, Long idDoChamado) {
        Chamado chamado = chamadoRepositorio.findByIdAndCondominioId(idDoChamado, idDoCondominio)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Chamado não encontrado."));

        boolean podeVer = switch (perfil) {
            case SINDICO -> true;
            case MORADOR -> chamado.getMorador().getId().equals(idDoUsuario);
            case PRESTADOR -> chamado.getPrestador() != null && chamado.getPrestador().getId().equals(idDoUsuario);
        };
        if (!podeVer) {
            throw new AccessDeniedException("Este usuário não tem acesso ao chamado.");
        }
        return chamado;
    }
}
