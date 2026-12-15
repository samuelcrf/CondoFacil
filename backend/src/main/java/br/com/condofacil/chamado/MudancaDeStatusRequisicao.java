package br.com.condofacil.chamado;

import jakarta.validation.constraints.NotNull;

public record MudancaDeStatusRequisicao(
        @NotNull(message = "Escolha o novo status.")
        StatusDoChamado status
) {
}
