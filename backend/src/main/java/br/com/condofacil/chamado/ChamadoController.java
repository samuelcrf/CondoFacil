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
    private final MudancaDeStatusServico mudancaDeStatusServico;
    private final ConsultaDeHistoricoDeStatusServico consultaDeHistoricoDeStatusServico;

    public ChamadoController(AberturaDeChamadoServico aberturaDeChamadoServico,
                             ConsultaDeChamadosServico consultaDeChamadosServico,
                             DefinicaoDePrioridadeEPrazoServico definicaoDePrioridadeEPrazoServico,
                             AtribuicaoDePrestadorServico atribuicaoDePrestadorServico,
                             MudancaDeStatusServico mudancaDeStatusServico,
                             ConsultaDeHistoricoDeStatusServico consultaDeHistoricoDeStatusServico) {
        this.aberturaDeChamadoServico = aberturaDeChamadoServico;
        this.consultaDeChamadosServico = consultaDeChamadosServico;
        this.definicaoDePrioridadeEPrazoServico = definicaoDePrioridadeEPrazoServico;
        this.atribuicaoDePrestadorServico = atribuicaoDePrestadorServico;
        this.mudancaDeStatusServico = mudancaDeStatusServico;
        this.consultaDeHistoricoDeStatusServico = consultaDeHistoricoDeStatusServico;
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
    @PreAuthorize("hasAnyRole('MORADOR', 'PRESTADOR')")
    public List<ChamadoResposta> listarMeus(@AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
        if (usuarioLogado.getPerfil() == PerfilDeUsuario.PRESTADOR) {
            return consultaDeChamadosServico.listarDoPrestador(
                    usuarioLogado.getIdDoCondominio(), usuarioLogado.getId());
        }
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
    @PreAuthorize("hasAnyRole('MORADOR', 'SINDICO', 'PRESTADOR')")
    public ChamadoResposta buscarPorId(@PathVariable Long idDoChamado,
                                       @AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
        return switch (usuarioLogado.getPerfil()) {
            case SINDICO -> consultaDeChamadosServico.buscarDoCondominio(
                    usuarioLogado.getIdDoCondominio(), idDoChamado);
            case PRESTADOR -> consultaDeChamadosServico.buscarDoPrestador(
                    usuarioLogado.getIdDoCondominio(), usuarioLogado.getId(), idDoChamado);
            case MORADOR -> consultaDeChamadosServico.buscarDoMorador(
                    usuarioLogado.getIdDoCondominio(), usuarioLogado.getId(), idDoChamado);
        };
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

    @PutMapping("/{idDoChamado}/status")
    @PreAuthorize("hasAnyRole('MORADOR', 'SINDICO', 'PRESTADOR')")
    public ChamadoResposta mudarStatus(@PathVariable Long idDoChamado,
                                       @Valid @RequestBody MudancaDeStatusRequisicao requisicao,
                                       @AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
        return mudancaDeStatusServico.mudar(
                usuarioLogado.getIdDoCondominio(), usuarioLogado.getId(), usuarioLogado.getPerfil(),
                idDoChamado, requisicao.status());
    }

    @GetMapping("/{idDoChamado}/status-permitidos")
    @PreAuthorize("hasAnyRole('MORADOR', 'SINDICO', 'PRESTADOR')")
    public List<StatusDoChamado> listarStatusPermitidos(@PathVariable Long idDoChamado,
                                                        @AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
        return mudancaDeStatusServico.listarStatusPermitidos(
                usuarioLogado.getIdDoCondominio(), usuarioLogado.getId(), usuarioLogado.getPerfil(), idDoChamado);
    }

    @GetMapping("/{idDoChamado}/historico-de-status")
    @PreAuthorize("hasAnyRole('MORADOR', 'SINDICO', 'PRESTADOR')")
    public List<HistoricoDeStatusResposta> listarHistoricoDeStatus(@PathVariable Long idDoChamado,
                                                                   @AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
        return consultaDeHistoricoDeStatusServico.listar(
                usuarioLogado.getIdDoCondominio(), usuarioLogado.getId(), usuarioLogado.getPerfil(), idDoChamado);
    }
}