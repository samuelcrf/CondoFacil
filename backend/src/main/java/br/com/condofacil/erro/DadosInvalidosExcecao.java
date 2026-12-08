package br.com.condofacil.erro;

import java.util.Map;

public class DadosInvalidosExcecao extends RuntimeException {

    private static final long serialVersionUID = 1L;


    private final transient Map<String, String> errosPorCampo;

    public DadosInvalidosExcecao(Map<String, String> errosPorCampo) {
        super("Existem campos inválidos.");
        this.errosPorCampo = errosPorCampo;
    }

    public Map<String, String> getErrosPorCampo() {
        return errosPorCampo;
    }
}
