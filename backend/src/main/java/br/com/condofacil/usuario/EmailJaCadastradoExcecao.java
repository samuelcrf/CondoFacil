package br.com.condofacil.usuario;

public class EmailJaCadastradoExcecao extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private static final String CAMPO_DO_CADASTRO_DE_CONDOMINIO = "emailDoSindico";

    private final String nomeDoCampo;

    public EmailJaCadastradoExcecao(String email) {
        this(email, CAMPO_DO_CADASTRO_DE_CONDOMINIO);
    }

    public EmailJaCadastradoExcecao(String email, String nomeDoCampo) {
        super("Já existe um usuário com o e-mail " + email);
        this.nomeDoCampo = nomeDoCampo;
    }

    public String getNomeDoCampo() {
        return nomeDoCampo;
    }
}