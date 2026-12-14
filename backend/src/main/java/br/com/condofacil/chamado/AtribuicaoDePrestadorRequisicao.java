package br.com.condofacil.chamado;

import jakarta.validation.constraints.NotNull;

public record AtribuicaoDePrestadorRequisicao(@NotNull(message = "Escolha o prestador.") Long idDoPrestador) {
}
