package br.com.condofacil.chamado;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.condofacil.seguranca.UsuarioAutenticado;
import br.com.condofacil.usuario.PerfilDeUsuario;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/chamados")
public class ChamadoController {

    private final AberturaDeChamadoServico aberturaDeChamadoServico;
    private final ConsultaDeChamadosServico consultaDeChamadosServico;
    private final DefinicaoDePrioridadeEPrazoServico definicaoDePrioridadeEPrazoServico;
    private final AtribuicaoDePrestadorServico atribuicaoDePrestadorServico;

    public ChamadoController(AberturaDeChamadoServico aberturaDeChamadoServico,
                             ConsultaDeChamadosServico consultaDeChamadosServico,
                             DefinicaoDePrioridadeEPrazoServico definicaoDePrioridadeEPrazoServico,
                             AtribuicaoDePrestadorServico atribuicaoDePrestadorServico) {
        this.aberturaDeChamadoServico = aberturaDeChamadoServico;
        this.consultaDeChamadosServico = consultaDeChamadosServico;
        this.definicaoDePrioridadeEPrazoServico = definicaoDePrioridadeEPrazoServico;
        this.atribuicaoDePrestadorServico = atribuicaoDePrestadorServico;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('MORADOR')")
    public ChamadoResposta abrir(@Valid @RequestBody AberturaDeChamadoRequisicao requisicao,
                                 @AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
        return aberturaDeChamadoServico.abrir(
                usuarioLogado.getIdDoCondominio(), usuarioLogado.getId(), requisicao);
    }

   
    @GetMapping("/meus")
    @PreAuthorize("hasRole('MORADOR')")
    public List<ChamadoResposta> listarMeus(@AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
        return consultaDeChamadosServico.listarDoMorador(
                usuarioLogado.getIdDoCondominio(), usuarioLogado.getId());
    }


    @GetMapping
    @PreAuthorize("hasRole('SINDICO')")
    public List<ChamadoResposta> listarDoCondominio(@RequestParam(required = false) StatusDoChamado status,
                                                    @AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
        return consultaDeChamadosServico.listarDoCondominio(usuarioLogado.getIdDoCondominio(), status);
    }

  
    @GetMapping("/{idDoChamado}")
    @PreAuthorize("hasAnyRole('MORADOR', 'SINDICO')")
    public ChamadoResposta buscarPorId(@PathVariable Long idDoChamado,
                                       @AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
        if (usuarioLogado.getPerfil() == PerfilDeUsuario.SINDICO) {
            return consultaDeChamadosServico.buscarDoCondominio(usuarioLogado.getIdDoCondominio(), idDoChamado);
        }
        return consultaDeChamadosServico.buscarDoMorador(
                usuarioLogado.getIdDoCondominio(), usuarioLogado.getId(), idDoChamado);
    }

    @PutMapping("/{idDoChamado}/prioridade-e-prazo")
    @PreAuthorize("hasRole('SINDICO')")
    public ChamadoResposta definirPrioridadeEPrazo(@PathVariable Long idDoChamado,
                                                   @Valid @RequestBody DefinicaoDePrioridadeEPrazoRequisicao requisicao,
                                                   @AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
        return definicaoDePrioridadeEPrazoServico.definir(
                usuarioLogado.getIdDoCondominio(), idDoChamado, requisicao);
    }

    @PutMapping("/{idDoChamado}/prestador")
    @PreAuthorize("hasRole('SINDICO')")
    public ChamadoResposta atribuirPrestador(@PathVariable Long idDoChamado,
                                             @Valid @RequestBody AtribuicaoDePrestadorRequisicao requisicao,
                                             @AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
        return atribuicaoDePrestadorServico.atribuir(
                usuarioLogado.getIdDoCondominio(), idDoChamado, requisicao);
    }
}