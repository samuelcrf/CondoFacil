package br.com.condofacil.chamado;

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
@RequestMapping("/api/chamados")
public class ChamadoController {

	private final AberturaDeChamadoServico aberturaDeChamadoServico;
	private final ConsultaDeChamadosServico consultaDeChamadosServico;

	public ChamadoController(AberturaDeChamadoServico aberturaDeChamadoServico,
			ConsultaDeChamadosServico consultaDeChamadosServico) {
		this.aberturaDeChamadoServico = aberturaDeChamadoServico;
		this.consultaDeChamadosServico = consultaDeChamadosServico;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('MORADOR')")
	public ChamadoResposta abrir(@Valid @RequestBody AberturaDeChamadoRequisicao requisicao,
			@AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
		return aberturaDeChamadoServico.abrir(usuarioLogado.getIdDoCondominio(), usuarioLogado.getId(), requisicao);
	}

	@GetMapping("/meus")
	@PreAuthorize("hasRole('MORADOR')")
	public List<ChamadoResposta> listarMeus(@AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
		return consultaDeChamadosServico.listarDoMorador(usuarioLogado.getIdDoCondominio(), usuarioLogado.getId());
	}

	@GetMapping("/{idDoChamado}")
	@PreAuthorize("hasRole('MORADOR')")
	public ChamadoResposta buscarPorId(@PathVariable Long idDoChamado,
			@AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
		return consultaDeChamadosServico.buscarDoMorador(usuarioLogado.getIdDoCondominio(), usuarioLogado.getId(),
				idDoChamado);
	}
}