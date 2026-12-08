package br.com.condofacil.usuario;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.condofacil.condominio.Condominio;
import br.com.condofacil.condominio.CondominioRepositorio;
import br.com.condofacil.erro.DadosInvalidosExcecao;
import br.com.condofacil.erro.RecursoNaoEncontradoExcecao;

@Service
public class CadastroDeUsuarioServico {

    private final CondominioRepositorio condominioRepositorio;
    private final UsuarioRepositorio usuarioRepositorio;
    private final PasswordEncoder codificadorDeSenha;

    public CadastroDeUsuarioServico(CondominioRepositorio condominioRepositorio,
                                    UsuarioRepositorio usuarioRepositorio,
                                    PasswordEncoder codificadorDeSenha) {
        this.condominioRepositorio = condominioRepositorio;
        this.usuarioRepositorio = usuarioRepositorio;
        this.codificadorDeSenha = codificadorDeSenha;
    }


    @Transactional
    public UsuarioResumoResposta cadastrar(Long idDoCondominio, CadastroDeUsuarioRequisicao requisicao) {
        validarRegrasDoPerfil(requisicao);

        String emailNormalizado = requisicao.email().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepositorio.existsByEmailIgnoreCase(emailNormalizado)) {
            throw new EmailJaCadastradoExcecao(emailNormalizado, "email");
        }

        Condominio condominio = condominioRepositorio.findById(idDoCondominio)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Condomínio não encontrado."));

        Usuario novoUsuario = new Usuario(
                condominio,
                requisicao.nome().trim(),
                emailNormalizado,
                codificadorDeSenha.encode(requisicao.senha()),
                requisicao.perfil());
        novoUsuario.setTelefone(textoOuNulo(requisicao.telefone()));
        // A unidade só existe para morador e a especialidade só para prestador.
        if (requisicao.perfil() == PerfilDeUsuario.MORADOR) {
            novoUsuario.setUnidade(textoOuNulo(requisicao.unidade()));
        } else {
            novoUsuario.setEspecialidade(textoOuNulo(requisicao.especialidade()));
        }

        try {
            novoUsuario = usuarioRepositorio.saveAndFlush(novoUsuario);
        } catch (DataIntegrityViolationException excecao) {
            // Segunda proteção: se dois cadastros com o mesmo e-mail chegarem no mesmo instante,
            // o banco recusa o repetido e transformamos o erro na mensagem amigável.
            throw new EmailJaCadastradoExcecao(emailNormalizado, "email");
        }
        return UsuarioResumoResposta.deUsuario(novoUsuario);
    }

    /** Confere as regras que dependem do perfil escolhido. */
    private void validarRegrasDoPerfil(CadastroDeUsuarioRequisicao requisicao) {
        Map<String, String> erros = new LinkedHashMap<>();

        if (requisicao.perfil() == PerfilDeUsuario.SINDICO) {
            erros.put("perfil", "Só é possível cadastrar moradores e prestadores.");
        } else if (requisicao.perfil() == PerfilDeUsuario.MORADOR && textoOuNulo(requisicao.unidade()) == null) {
            erros.put("unidade", "Informe a unidade do morador.");
        } else if (requisicao.perfil() == PerfilDeUsuario.PRESTADOR
                && textoOuNulo(requisicao.especialidade()) == null) {
            erros.put("especialidade", "Informe a especialidade do prestador.");
        }

        if (!erros.isEmpty()) {
            throw new DadosInvalidosExcecao(erros);
        }
    }

    private String textoOuNulo(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}