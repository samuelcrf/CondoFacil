package br.com.condofacil.chamado;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

	public ChamadoController(AberturaDeChamadoServico aberturaDeChamadoServico) {
		this.aberturaDeChamadoServico = aberturaDeChamadoServico;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('MORADOR')")
	public ChamadoResposta abrir(@Valid @RequestBody AberturaDeChamadoRequisicao requisicao,
			@AuthenticationPrincipal UsuarioAutenticado usuarioLogado) {
		return aberturaDeChamadoServico.abrir(usuarioLogado.getIdDoCondominio(), usuarioLogado.getId(), requisicao);
	}
}
