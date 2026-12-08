package br.com.condofacil.usuario;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.condofacil.seguranca.UsuarioAutenticado;
import jakarta.validation.Valid;


@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final ConsultaDeUsuariosServico consultaDeUsuariosServico;
    private final CadastroDeUsuarioServico cadastroDeUsuarioServico;

    public UsuarioController(ConsultaDeUsuariosServico consultaDeUsuariosServico,
                             CadastroDeUsuarioServico cadastroDeUsuarioServico) {
        this.consultaDeUsuariosServico = consultaDeUsuariosServico;
        this.cadastroDeUsuarioServico = cadastroDeUsuarioServico;
    }


    @GetMapping
    @PreAuthorize("hasRole('SINDICO')")
    public List<UsuarioResumoResposta> listar(@AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
        return consultaDeUsuariosServico.listarDoCondominio(usuarioLogado.getIdDoCondominio());
    }


    @GetMapping("/{idDoUsuario}")
    @PreAuthorize("hasRole('SINDICO')")
    public UsuarioResumoResposta buscarPorId(@PathVariable Long idDoUsuario,
                                             @AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
        return consultaDeUsuariosServico.buscarDoCondominio(idDoUsuario, usuarioLogado.getIdDoCondominio());
    }


    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('SINDICO')")
    public UsuarioResumoResposta cadastrar(@Valid @RequestBody CadastroDeUsuarioRequisicao requisicao,
                                           @AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
        return cadastroDeUsuarioServico.cadastrar(usuarioLogado.getIdDoCondominio(), requisicao);
    }
}